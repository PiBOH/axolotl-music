package com.metrolist.android.playback

import com.metrolist.shared.model.SongItem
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
)

internal data class QueueCacheTrigger(
    val currentSongId: String?,
    val targets: List<SongItem>,
    val playing: Boolean,
    val settings: QueueCacheSettings,
)

internal fun queueCacheTargets(
    queue: List<SongItem>,
    currentIndex: Int,
    limit: Int = QUEUE_CACHE_LOOKAHEAD,
): List<SongItem> {
    if (currentIndex !in queue.indices) return emptyList()
    return queue
        .asSequence()
        .drop(currentIndex + 1)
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
    onStageError: (stage: String, song: SongItem, error: Exception) -> Unit = { _, _, _ -> },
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
