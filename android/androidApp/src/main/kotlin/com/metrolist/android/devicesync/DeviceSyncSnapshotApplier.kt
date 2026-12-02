/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.devicesync

import com.metrolist.android.playback.PlayerConnection
import com.metrolist.shared.devicesync.DeviceSyncApplyPolicy
import com.metrolist.shared.devicesync.DeviceSyncSnapshot
import com.metrolist.shared.devicesync.DeviceSyncTrack
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.SongItem
import kotlinx.coroutines.delay

/**
 * The phone half of the device-sync bridge: it takes what the other device is
 * playing and makes the local player play it, the way the desktop applies a
 * phone's snapshot. Coda, indice e posizione cambiano; le impostazioni del
 * player (volume, repeat, shuffle) restano quelle del telefono.
 *
 * One instance per player connection: it remembers the newest snapshot applied
 * so a late, older copy cannot rewind the queue.
 */
class DeviceSyncSnapshotApplier(
    private val connection: PlayerConnection,
) {
    private var lastAppliedUpdatedAt = 0L

    suspend fun apply(
        snapshot: DeviceSyncSnapshot,
        serverNowMs: () -> Long,
        lastLocalPushAtMs: Long,
    ) {
        val playback = snapshot.playback ?: return
        if (!DeviceSyncApplyPolicy.shouldApply(snapshot, lastAppliedUpdatedAt, lastLocalPushAtMs)) return
        lastAppliedUpdatedAt = snapshot.updatedAt

        val trackId = playback.trackId ?: return
        val remoteQueue = playback.queue.map(::toSongItem)
        val sameQueue =
            remoteQueue.isNotEmpty() &&
                connection.queueSongs.value.map { it.id } == remoteQueue.map { it.id }
        val currentTrackId = connection.currentSong.value?.id

        if (remoteQueue.isNotEmpty() && (!sameQueue || currentTrackId != trackId)) {
            val index = playback.queueIndex.coerceIn(0, remoteQueue.lastIndex)
            if (connection.playQueueFromRemote(remoteQueue, index, playback.queueTitle)) {
                // The stream is resolved asynchronously; without this beat the
                // seek below lands on the new track's start instead.
                delay(600L)
            }
        }

        val now = serverNowMs()
        // Read the track again: the queue above may have just replaced it.
        val playingTrackId = connection.currentSong.value?.id
        if (DeviceSyncApplyPolicy.shouldSeek(playback, playingTrackId, connection.currentPositionMs(), now)) {
            connection.seekToFromRemote(DeviceSyncApplyPolicy.effectivePositionMs(playback, now))
        }

        if (DeviceSyncApplyPolicy.shouldChangePlaying(
                playback,
                connection.isPlaying.value,
                connection.isPlaybackLoading.value,
            )
        ) {
            connection.setPlayingFromRemote(playback.isPlaying)
        }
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
