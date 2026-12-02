/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.devicesync

import com.metrolist.android.playback.PlayerConnection
import com.metrolist.shared.devicesync.DeviceSyncApplier
import com.metrolist.shared.devicesync.DeviceSyncPlayback
import com.metrolist.shared.devicesync.DeviceSyncSink
import com.metrolist.shared.devicesync.DeviceSyncSnapshot
import com.metrolist.shared.devicesync.DeviceSyncTrack
import com.metrolist.shared.model.SongItem

/** The phone's player as the shared applier sees it: no second playback state. */
private class PlayerConnectionSink(
    private val connection: PlayerConnection,
) : DeviceSyncSink {
    override val queueIds: List<String> get() = connection.queueSongs.value.map { it.id }
    override val currentTrackId: String? get() = connection.currentSong.value?.id
    override val isPlaying: Boolean get() = connection.isPlaying.value
    override val isLoading: Boolean get() = connection.isPlaybackLoading.value

    override fun currentPositionMs(): Long = connection.currentPositionMs()

    override suspend fun playQueue(
        items: List<SongItem>,
        index: Int,
        title: String?,
    ): Boolean = connection.playQueueFromRemote(items, index, title)

    override fun seekTo(positionMs: Long) = connection.seekToFromRemote(positionMs)

    override fun setPlaying(playing: Boolean) = connection.setPlayingFromRemote(playing)
}

/**
 * The phone half of the device-sync bridge. The rules and the application live
 * in `DeviceSyncApplier` (shared, tested); this file is the player adapter.
 */
class DeviceSyncSnapshotApplier(
    connection: PlayerConnection,
) {
    private val applier = DeviceSyncApplier(PlayerConnectionSink(connection))

    suspend fun apply(
        snapshot: DeviceSyncSnapshot,
        serverNowMs: () -> Long,
        lastLocalPushAtMs: Long,
    ): Boolean = applier.apply(snapshot, serverNowMs, lastLocalPushAtMs)
}

/**
 * The playback this phone would publish: the real queue and its index, not the
 * current track alone, so the desktop can follow the whole session.
 */
fun PlayerConnection.deviceSyncPlayback(): DeviceSyncPlayback? {
    val song = currentSong.value ?: return null
    val songs = queueSongs.value
    return DeviceSyncPlayback(
        trackId = song.id,
        trackTitle = song.title,
        positionMs = currentPositionMs(),
        positionAtMs = System.currentTimeMillis(),
        isPlaying = isPlaying.value,
        isResolving = isPlaybackLoading.value,
        queue =
            songs.map { item ->
                DeviceSyncTrack(
                    id = item.id,
                    title = item.title,
                    artist = item.artists.firstOrNull()?.name.orEmpty(),
                    thumbnail = item.thumbnail,
                    durationMs = item.duration ?: 0L,
                )
            },
        queueIndex = songs.indexOfFirst { it.id == song.id }.coerceAtLeast(0),
    )
}
