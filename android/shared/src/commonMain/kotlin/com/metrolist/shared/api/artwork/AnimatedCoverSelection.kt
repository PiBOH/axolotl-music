package com.metrolist.shared.api.artwork

import com.metrolist.shared.settings.AnimatedCoverResolution
import com.metrolist.shared.settings.CanvasSource
import com.metrolist.shared.settings.YouTubeCanvasMode
import com.metrolist.shared.youtube.playback.PlaybackResource
import io.ktor.http.Url
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlin.random.Random

private const val YOUTUBE_CANVAS_CLIP_LENGTH_MS = 3_000L

enum class CanvasArtworkState {
    NOT_REQUESTED,
    LOADING,
    UNAVAILABLE,
    AVAILABLE,
}

enum class CanvasContentSource {
    SPOTIFY_CANVAS,
    YOUTUBE_MUSIC_VIDEO,
    APPLE_MUSIC,
    VIVIMUSIC,
    TIDAL,
    CONVX,
    ;

    companion object {
        /**
         * The order a fresh install tries: the clip catalogues first, and the
         * music video last, because a video is the whole song's picture rather
         * than a loop and costs a stream of its own.
         */
        val defaultOrder = listOf(SPOTIFY_CANVAS, APPLE_MUSIC, VIVIMUSIC, TIDAL, CONVX, YOUTUBE_MUSIC_VIDEO)

        /**
         * The sources active on a fresh install: every provider except the
         * music-video canvas, since pressing Video already shows that picture.
         */
        val defaultEnabled = entries.filterNot { it == YOUTUBE_MUSIC_VIDEO }.toSet()

        /** The order earlier builds wrote, kept so it can be read as the new one. */
        private const val LEGACY_DEFAULT_ORDER = "YOUTUBE_MUSIC_VIDEO,SPOTIFY_CANVAS,APPLE_MUSIC"

        fun parseOrder(csv: String): List<CanvasContentSource> {
            if (csv.trim() == LEGACY_DEFAULT_ORDER) return defaultOrder
            val parsed = csv.split(",").mapNotNull { token -> entries.find { it.name == token.trim() } }
            return (parsed + defaultOrder).distinct()
        }

        fun serialize(order: List<CanvasContentSource>): String =
            order.distinct().filter { it in defaultOrder }.joinToString(",") { it.name }

        fun parseEnabled(csv: String): Set<CanvasContentSource> {
            val trimmed = csv.trim()
            if (trimmed.isEmpty()) return defaultEnabled
            if (trimmed.equals("NONE", ignoreCase = true)) return emptySet()
            return trimmed.split(",").mapNotNull { token -> entries.find { it.name == token.trim() } }.toSet()
        }

        /**
         * The enabled sources as a stored CSV: "" is [defaultEnabled], "NONE"
         * is none, and any other set is listed by name (all six when every
         * source, music-video canvas included, is on).
         */
        fun serializeEnabled(enabled: Set<CanvasContentSource>): String =
            when {
                enabled == defaultEnabled -> ""
                enabled.isEmpty() -> "NONE"
                else -> entries.filter { it in enabled }.joinToString(",") { it.name }
            }
    }
}

fun CanvasContentSource.isEnabled(
    canvasEnabled: Boolean,
    animatedCoversEnabled: Boolean,
): Boolean = if (this == CanvasContentSource.APPLE_MUSIC) animatedCoversEnabled else canvasEnabled

/** The sources a [CanvasSource] selection tries, in priority order. */
fun CanvasSource.contentSourceOrder(): List<CanvasContentSource> =
    when (this) {
        CanvasSource.AUTO -> CanvasContentSource.defaultOrder
        CanvasSource.APPLE_MUSIC -> listOf(CanvasContentSource.APPLE_MUSIC)
        CanvasSource.VIVIMUSIC -> listOf(CanvasContentSource.VIVIMUSIC)
        CanvasSource.TIDAL -> listOf(CanvasContentSource.TIDAL)
        CanvasSource.CONVX -> listOf(CanvasContentSource.CONVX)
    }

/**
 * The sources in effective priority order, with the subset that may be tried.
 *
 * Auto uses the saved manual order and per-source switches the canvas quick
 * settings edit; a single-source choice tries only that provider.
 */
fun effectiveCanvasContentSources(
    source: CanvasSource,
    orderCsv: String,
    enabledCsv: String,
): Pair<List<CanvasContentSource>, Set<CanvasContentSource>> {
    if (source != CanvasSource.AUTO) {
        val order = source.contentSourceOrder()
        return order to order.toSet()
    }
    return CanvasContentSource.parseOrder(orderCsv) to CanvasContentSource.parseEnabled(enabledCsv)
}

fun animatedCoverCacheQuality(
    resolution: AnimatedCoverResolution,
    tall: Boolean,
): String = if (tall) "$resolution:tall" else resolution.toString()

data class YouTubeCanvasClip(
    val startMs: Long,
    val endMs: Long,
)

fun youtubeCanvasPlaybackClips(
    mode: YouTubeCanvasMode,
    resource: PlaybackResource,
    randomStart: (Long) -> Long = Random::nextLong,
): List<YouTubeCanvasClip> {
    // SABR accepts pending attestation at t=0 when media arrives, but mid-video seeks often
    // return protectionStatus=2 with 0 media bytes and fail as ATTESTATION_REQUIRED.
    if (resource.hasSabrVideo) return emptyList()
    return when (mode) {
        YouTubeCanvasMode.SHORT_CLIPS -> youtubeCanvasClips(resource.durationSeconds?.times(1000L), randomStart)
        YouTubeCanvasMode.FULL_VIDEO -> emptyList()
    }
}

fun youtubeCanvasClips(
    durationMs: Long?,
    randomStart: (Long) -> Long = Random::nextLong,
): List<YouTubeCanvasClip> {
    val duration = durationMs?.takeIf { it > 0L } ?: return emptyList()
    val clipLength = YOUTUBE_CANVAS_CLIP_LENGTH_MS.coerceAtMost(duration)
    val latestStart = (duration - clipLength).coerceAtLeast(0L)
    return List(4) {
        val start = if (latestStart > 0L) randomStart(latestStart + 1L).coerceIn(0L, latestStart) else 0L
        YouTubeCanvasClip(start, start + clipLength)
    }
}

fun youtubeCanvasSeekPrerollMs(
    clips: List<YouTubeCanvasClip>,
    useActualDurationForClips: Boolean,
): Long? = clips.firstOrNull()?.let { it.endMs - it.startMs } ?: YOUTUBE_CANVAS_CLIP_LENGTH_MS.takeIf { useActualDurationForClips }

suspend fun runYouTubeCanvasPlaybackClock(
    clips: List<YouTubeCanvasClip>,
    currentPositionMs: () -> Long,
    isPlaying: () -> Boolean,
    playWhenReady: StateFlow<Boolean>,
    isEnded: () -> Boolean,
    updatePlaybackPosition: (Long) -> Unit,
    seekTo: (Long) -> Unit,
) {
    var clipIndex = 0

    fun seekToClip() {
        val start = clips[clipIndex].startMs
        updatePlaybackPosition(start)
        seekTo(start)
    }
    if (clips.isNotEmpty()) seekToClip()
    while (true) {
        playWhenReady.first { it }
        delay(100L)
        if (!playWhenReady.value) continue
        val position = currentPositionMs()
        val playing = isPlaying()
        val ended = isEnded()
        if (clips.isNotEmpty() && playWhenReady.value && (ended || (playing && position >= clips[clipIndex].endMs))) {
            clipIndex = (clipIndex + 1) % clips.size
            seekToClip()
        } else if (playing && !ended && (clips.isEmpty() || position >= clips[clipIndex].startMs)) {
            updatePlaybackPosition(position)
        }
    }
}

fun selectAnimatedCoverUrl(
    canvasUrl: String?,
    musicVideoUrl: String?,
    animatedCoverUrl: String?,
    viviMusicUrl: String? = null,
    tidalUrl: String? = null,
    convxUrl: String? = null,
    canvasState: CanvasArtworkState,
    canvasEnabled: Boolean,
    animatedCoversEnabled: Boolean,
    failedUrls: Set<String> = emptySet(),
    contentOrder: List<CanvasContentSource> = CanvasContentSource.defaultOrder,
    enabledSources: Set<CanvasContentSource> = CanvasContentSource.defaultEnabled,
    pendingSources: Set<CanvasContentSource> = emptySet(),
): String? {
    for (source in contentOrder) {
        if (source !in enabledSources || !source.isEnabled(canvasEnabled, animatedCoversEnabled)) continue
        val url =
            when (source) {
                CanvasContentSource.SPOTIFY_CANVAS -> canvasUrl.takeIf { canvasState == CanvasArtworkState.AVAILABLE }
                CanvasContentSource.YOUTUBE_MUSIC_VIDEO -> musicVideoUrl
                CanvasContentSource.APPLE_MUSIC -> animatedCoverUrl
                CanvasContentSource.VIVIMUSIC -> viviMusicUrl
                CanvasContentSource.TIDAL -> tidalUrl
                CanvasContentSource.CONVX -> convxUrl
            }
        url?.takeUnless { it in failedUrls }?.let { return it }
        if (source in pendingSources) return null
    }
    return null
}

fun isHlsArtworkUrl(url: String): Boolean = runCatching { Url(url).encodedPath.endsWith(".m3u8", ignoreCase = true) }.getOrDefault(false)

fun animatedArtworkSource(
    url: String,
    spotifyUrl: String?,
    musicVideoUrl: String?,
    viviMusicUrl: String? = null,
    tidalUrl: String? = null,
    convxUrl: String? = null,
): CanvasContentSource =
    when {
        url == spotifyUrl -> CanvasContentSource.SPOTIFY_CANVAS
        url == musicVideoUrl -> CanvasContentSource.YOUTUBE_MUSIC_VIDEO
        url == viviMusicUrl -> CanvasContentSource.VIVIMUSIC
        url == tidalUrl -> CanvasContentSource.TIDAL
        convxUrl != null && url == convxUrl -> CanvasContentSource.CONVX
        else -> CanvasContentSource.APPLE_MUSIC
    }
