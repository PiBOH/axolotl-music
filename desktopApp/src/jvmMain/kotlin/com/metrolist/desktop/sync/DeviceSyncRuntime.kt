package com.metrolist.desktop.sync

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.shared.model.AlbumTiny
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.settings.Settings
import com.piboh.axolotl.sync.PlaybackSnapshot
import com.piboh.axolotl.sync.TrackRef
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Process-wide Device Sync controller: one identity, one socket, one relay. */
object DesktopSyncState {
    val manager: DesktopSyncManager by lazy { DesktopSyncManager() }
}

/**
 * Installed once by the app shell, so playback keeps flowing to and from the
 * paired phone wherever the user is, not only while the settings page is open.
 */
@Composable
fun DeviceSyncRuntime() {
    val manager = DesktopSyncState.manager
    LaunchedEffect(manager) {
        manager.start()
        launch {
            var lastTrackId: String? = null
            var lastPosition = 0L
            var lastSampleAt = 0L
            var lastPlaying = false
            while (isActive) {
                val song = PlayerState.currentTrack
                if (song != null) {
                    val now = System.currentTimeMillis()
                    val position = PlayerState.currentMediaPositionMs().coerceAtLeast(0L)
                    val playing = PlayerState.isPlaying
                    val sameTrack = song.id == lastTrackId
                    val jumped = sameTrack && lastPlaying &&
                        (position < lastPosition - 1_500L ||
                            position > lastPosition + (now - lastSampleAt) + 2_500L)
                    lastTrackId = song.id
                    lastPosition = position
                    lastSampleAt = now
                    lastPlaying = playing
                    manager.updatePlayback(playbackSnapshot(song, position, userSeek = jumped))
                }
                delay(700L)
            }
        }
        launch {
            manager.incomingPlayback.collect { snapshot -> applyRemotePlayback(manager, snapshot) }
        }
    }
}

private fun playbackSnapshot(song: SongItem, positionMs: Long, userSeek: Boolean): PlaybackSnapshot {
    val queue = PlayerState.queue.snapshots.value
    val items = queue.displayedItems
    return PlaybackSnapshot(
        trackId = song.id,
        trackTitle = song.title,
        positionMs = positionMs,
        positionAtMs = System.currentTimeMillis(),
        userSeek = userSeek,
        isResolving = PlayerState.isPlaybackLoading,
        isPlaying = PlayerState.isPlaying,
        volume = PlayerState.volume,
        repeatMode = PlayerState.repeatMode.name,
        isShuffle = PlayerState.shuffleEnabled,
        queue = items.map { it.toTrackRef() },
        queueIndex = PlayerState.queue.currentIndex.value,
        queueTitle = PlayerState.currentQueueTitle(),
    )
}

private fun SongItem.toTrackRef(): TrackRef = TrackRef(
    id = id,
    title = title,
    artist = artists.joinToString(", ") { it.name }.ifBlank { null },
    album = album?.name,
    thumbnail = thumbnail,
    durationMs = duration ?: 0L,
)

private fun TrackRef.toSongItem(): SongItem = SongItem(
    id = id,
    title = title.ifBlank { "Unknown title" },
    thumbnail = thumbnail,
    artists = artist?.takeIf { it.isNotBlank() }?.let { listOf(ArtistTiny(id = null, name = it)) }.orEmpty(),
    album = album?.takeIf { it.isNotBlank() }?.let { AlbumTiny(id = null, name = it) },
    duration = durationMs.takeIf { it > 0L },
)

private suspend fun applyRemotePlayback(manager: DesktopSyncManager, snapshot: PlaybackSnapshot) {
    val trackId = snapshot.trackId ?: return
    val remoteQueue = snapshot.queue.map { it.toSongItem() }
    val current = PlayerState.currentTrack
    val sameQueue = PlayerState.queue.items.value.map { it.id } == remoteQueue.map { it.id }
    var queueApplied = false
    if (remoteQueue.isNotEmpty() && (!sameQueue || current?.id != trackId || snapshot.queueIndex != PlayerState.queue.currentIndex.value)) {
        val index = snapshot.queueIndex.coerceIn(0, remoteQueue.lastIndex)
        PlayerState.playTrack(
            track = remoteQueue[index],
            list = remoteQueue,
            songsOnly = true,
            shuffleModeEnabled = false,
            startIndex = index,
            startPlayingOverride = snapshot.isPlaying && !snapshot.isResolving,
        )
        queueApplied = true
        if (snapshot.isResolving) return
        delay(600L)
    }
    if (PlayerState.currentTrack?.id != trackId) return
    val target = manager.effectivePosition(snapshot)
    val localPosition = PlayerState.currentMediaPositionMs()
    if (snapshot.userSeek || queueApplied || abs(localPosition - target) > 1_200L) {
        PlayerState.seekToPosition(target)
    }
    if (!PlayerState.isPlaybackLoading && snapshot.isPlaying != PlayerState.isPlaying) {
        PlayerState.setPlaybackPlaying(snapshot.isPlaying)
    }
    if (Settings.shared.deviceSyncVolumeOverlay) {
        snapshot.volume?.let { volume ->
            val clamped = volume.coerceIn(0f, 1f)
            if (abs(PlayerState.volume - clamped) > 0.01f) PlayerState.setVolumeLevel(clamped)
        }
    }
}
