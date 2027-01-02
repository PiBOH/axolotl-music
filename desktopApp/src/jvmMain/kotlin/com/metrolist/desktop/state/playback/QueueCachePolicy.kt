package com.metrolist.desktop.state.playback

import com.metrolist.desktop.utils.AppLogger
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.playback.MusicQueueState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal const val QUEUE_CACHE_LOOKAHEAD = 5
internal const val QUEUE_CACHE_TAG = "QueueCache"

internal data class QueueCacheSettings(
    val audioEnabled: Boolean = false,
    val videoEnabled: Boolean = false,
    val artworkEnabled: Boolean = false,
    val canvasEnabled: Boolean = false,
) {
    val anyEnabled: Boolean
        get() = audioEnabled || videoEnabled || artworkEnabled || canvasEnabled
}

internal data class QueueCachePlayback(
    val currentSongId: String?,
    val targets: List<SongItem>,
    val playing: Boolean,
    val repeatOne: Boolean,
)

internal fun queueCacheTargets(
    state: MusicQueueState,
    limit: Int = QUEUE_CACHE_LOOKAHEAD,
): List<SongItem> {
    if (state.currentIndex !in state.entries.indices) return emptyList()
    return state.entries
        .asSequence()
        .drop(state.currentIndex + 1)
        .map { it.song }
        .filterNot { it.isLocal || it.id.startsWith("local_") || it.isUnavailable }
        .distinctBy { it.id }
        .take(limit)
        .toList()
}

internal suspend fun runQueueCachePipeline(
    targets: List<SongItem>,
    settings: QueueCacheSettings,
    cacheAudio: suspend (SongItem) -> Unit,
    cacheVideo: suspend (SongItem) -> Unit = {},
    cacheArtwork: suspend (SongItem) -> Unit = {},
    cacheCanvas: suspend (SongItem) -> Unit = {},
    onStageError: (stage: String, song: SongItem, error: Exception) -> Unit = { stage, song, error ->
        AppLogger.warning(QUEUE_CACHE_TAG, "stage=$stage songId=${song.id} failed", error)
    },
) {
    if (settings.audioEnabled) runQueueCacheStage("audio", targets, onStageError, cacheAudio)
    if (settings.videoEnabled) runQueueCacheStage("video", targets, onStageError, cacheVideo)
    if (settings.artworkEnabled) runQueueCacheStage("artwork", targets, onStageError, cacheArtwork)
    if (settings.canvasEnabled) runQueueCacheStage("canvas", targets, onStageError, cacheCanvas)
}

private suspend fun runQueueCacheStage(
    stage: String,
    targets: List<SongItem>,
    onStageError: (stage: String, song: SongItem, error: Exception) -> Unit,
    action: suspend (SongItem) -> Unit,
) {
    for (song in targets) {
        currentCoroutineContext().ensureActive()
        try {
            action(song)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            onStageError(stage, song, error)
        }
    }
}
