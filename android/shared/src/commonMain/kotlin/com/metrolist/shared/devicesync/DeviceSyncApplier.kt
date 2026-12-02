/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * The receive half of the device-sync bridge, free of Android types so the
 * application itself can be tested: a snapshot arrives, the policy decides, and
 * the sink (the phone's player) is moved. Queue, index and position change; the
 * player's volume, repeat and shuffle stay the receiving device's own.
 */

package com.metrolist.shared.devicesync

import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.SongItem
import kotlinx.coroutines.delay

/** What the applier needs from a player: the applier decides, the player acts. */
interface DeviceSyncSink {
    val queueIds: List<String>
    val currentTrackId: String?
    val isPlaying: Boolean
    val isLoading: Boolean

    fun currentPositionMs(): Long

    suspend fun playQueue(
        items: List<SongItem>,
        index: Int,
        title: String?,
    ): Boolean

    fun seekTo(positionMs: Long)

    fun setPlaying(playing: Boolean)
}

/**
 * One instance per player: it remembers the newest snapshot applied, so a late
 * copy of an older one cannot rewind the queue.
 */
class DeviceSyncApplier(
    private val sink: DeviceSyncSink,
    private val settleMs: Long = 600L,
) {
    private var lastAppliedUpdatedAt = 0L

    /** True when the snapshot moved this device. */
    suspend fun apply(
        snapshot: DeviceSyncSnapshot,
        serverNowMs: () -> Long,
        lastLocalPushAtMs: Long,
    ): Boolean {
        val playback = snapshot.playback ?: return false
        if (!DeviceSyncApplyPolicy.shouldApply(snapshot, lastAppliedUpdatedAt, lastLocalPushAtMs)) return false
        val trackId = playback.trackId ?: return false
        lastAppliedUpdatedAt = snapshot.updatedAt

        val remoteQueue = playback.queue.map(::toSongItem)
        val sameQueue = remoteQueue.isNotEmpty() && sink.queueIds == remoteQueue.map { it.id }

        if (remoteQueue.isNotEmpty() && (!sameQueue || sink.currentTrackId != trackId)) {
            val index = playback.queueIndex.coerceIn(0, remoteQueue.lastIndex)
            if (sink.playQueue(remoteQueue, index, playback.queueTitle) && settleMs > 0L) {
                // The stream resolves asynchronously; without this beat the seek
                // below lands on the new track's start instead.
                delay(settleMs)
            }
        }

        val now = serverNowMs()
        if (DeviceSyncApplyPolicy.shouldSeek(playback, sink.currentTrackId, sink.currentPositionMs(), now)) {
            sink.seekTo(DeviceSyncApplyPolicy.effectivePositionMs(playback, now))
        }

        if (DeviceSyncApplyPolicy.shouldChangePlaying(playback, sink.isPlaying, sink.isLoading)) {
            sink.setPlaying(playback.isPlaying)
        }
        return true
    }

    private fun toSongItem(track: DeviceSyncTrack): SongItem =
        SongItem(
            id = track.id,
            title = track.title.ifBlank { "Unknown title" },
            thumbnail = track.thumbnail,
            artists =
                track.artist
                    ?.takeIf { it.isNotBlank() }
                    ?.let { listOf(ArtistTiny(id = null, name = it)) }
                    .orEmpty(),
            album = null,
            duration = track.durationMs.takeIf { it > 0L },
        )
}
