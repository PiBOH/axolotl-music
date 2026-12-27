package com.metrolist.android.playback

import android.content.Context
import android.os.SystemClock
import android.util.Log
import com.metrolist.android.BuildConfig
import com.metrolist.innertubex.extraction.AudioQuality
import com.metrolist.innertubex.extraction.ContentHints
import com.metrolist.innertubex.extraction.TokenProvider
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.playback.PlaybackFailureCategory
import com.metrolist.shared.state.GlobalYouTube
import com.metrolist.shared.youtube.playback.AndroidContextProvider
import com.metrolist.shared.youtube.playback.PlaybackNetworkState
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.youtube.playback.PlaybackResource
import com.metrolist.shared.youtube.playback.StreamResolver
import com.music.bitchord.data.DebugLog
import com.music.bitchord.data.MonotonicClock
import com.music.bitchord.data.TrackLog
import com.music.bitchord.data.innertube.InnerTubeXResolver
import com.music.bitchord.data.innertube.Innertube
import com.music.bitchord.data.innertube.StreamResolver as BitChordResolver
import kotlinx.coroutines.CancellationException
import org.koin.mp.KoinPlatform
import java.io.File
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import kotlin.time.Instant

/**
 * Audio stream resolution rebuilt on BitChord v1.10.1 Hotfix: its InnerTubeX
 * client catalog, NewPipe failsafe and URL probe resolve every song first.
 * Metrolist's resolver stays behind it as the last-resort fallback, while the
 * video engine stays Metrolist's own latest one. The desktop edition wraps its
 * resolver the same way in `BitChordStreamResolver`.
 */
class BitChordStreamResolver(
    private val fallback: StreamResolver,
) : StreamResolver {
    private val initLock = Any()

    @Volatile
    private var initialized = false

    @Volatile
    private var lastCookie: String? = null

    private fun ensureInitialized() {
        if (initialized) return
        synchronized(initLock) {
            if (initialized) return
            val context = AndroidContextProvider.applicationContext
            val root = File(context.filesDir, "bitchord").apply { mkdirs() }
            val store = SharedPreferencesConfigStore(context)
            val tokenProvider = runCatching { KoinPlatform.getKoinOrNull()?.getOrNull<TokenProvider>() }.getOrNull()
            MonotonicClock.nowMs = { SystemClock.elapsedRealtime() }
            if (BuildConfig.DEBUG) {
                InnerTubeXResolver.debugLogging = true
                TrackLog.echo = { level, tag, message, error ->
                    when (level) {
                        'E' -> if (error != null) Log.e(tag, message, error) else Log.e(tag, message)
                        'W' -> if (error != null) Log.w(tag, message, error) else Log.w(tag, message)
                        'I' -> Log.i(tag, message)
                        else -> Log.d(tag, message)
                    }
                }
                DebugLog.sink = DebugLog.Sink { level, tag, message, error ->
                    when (level) {
                        'E' -> if (error != null) Log.e(tag, message, error) else Log.e(tag, message)
                        'W' -> if (error != null) Log.w(tag, message, error) else Log.w(tag, message)
                        'I' -> Log.i(tag, message)
                        else -> Log.d(tag, message)
                    }
                }
            }
            InnerTubeXResolver.init(root, store, tokenProvider)
            syncSession()
            initialized = true
            Log.i(TAG, "BitChord backend initialized for Android audio streams")
        }
    }

    private fun syncSession() {
        val cookie = runCatching { GlobalYouTube.innerTube.cookie }.getOrNull()
        if (cookie != lastCookie) {
            lastCookie = cookie
            Innertube.cookie = cookie
            BitChordResolver.onSessionChanged()
        }
    }

    private suspend fun resolveWithBitChord(
        videoId: String,
        sourceSong: SongItem?,
        download: Boolean = false,
        requireM4a: Boolean = false,
    ): PlaybackResource {
        ensureInitialized()
        syncSession()
        // Downloads go through BitChord's download selector: app-private files
        // keep the best Opus (WebM), while a shared or custom destination needs
        // an MP4/AAC rung, since MediaStore and the system players do not take
        // the WebM a plain playback resolve hands back.
        val stream =
            if (download) {
                BitChordResolver.resolveForDownload(videoId, DOWNLOAD_MAX_KBPS, requireM4a)
            } else {
                null
            }
        val url = stream?.url ?: BitChordResolver.resolve(videoId)
        val headers = runCatching { BitChordResolver.mediaHeadersFor(url) }.getOrDefault(emptyMap())
        val parsed = parseUrlParams(url)
        val mime = parsed["mime"]?.let { URLDecoder.decode(it, StandardCharsets.UTF_8.name()) }
        val fallbackMime =
            stream?.downloadMimeType
                ?: if (url.contains("mime=audio%2Fwebm", ignoreCase = true)) "audio/webm" else "audio/mp4"
        return PlaybackResource(
            videoId = videoId,
            url = url,
            headers = headers,
            loudnessDb = if (download) null else runCatching { BitChordResolver.loudnessDbFor(videoId) }.getOrNull(),
            expiresAt = parsed["expire"]?.toLongOrNull()?.let { Instant.fromEpochSeconds(it) },
            itag = parsed["itag"]?.toIntOrNull(),
            mimeType = mime ?: fallbackMime,
            bitrate = stream?.kbps?.times(1000) ?: parsed["bitrate"]?.toIntOrNull(),
            durationSeconds = sourceSong?.duration?.takeIf { it > 0 }?.div(1000),
            clientName = "bitchord",
            profileId = "bitchord",
            isLive = parsed.containsKey("live") || BitChordResolver.isLiveUrl(url),
        )
    }

    override suspend fun resolve(
        videoId: String,
        hints: ContentHints,
        audioQuality: AudioQuality,
        sourceSong: SongItem?,
    ): PlaybackResource = resolvePreferringBitChord(videoId, hints, audioQuality, sourceSong, refresh = false)

    override suspend fun refresh(
        videoId: String,
        hints: ContentHints,
        audioQuality: AudioQuality,
        sourceSong: SongItem?,
    ): PlaybackResource = resolvePreferringBitChord(videoId, hints, audioQuality, sourceSong, refresh = true)

    override suspend fun resolveRemote(
        videoId: String,
        hints: ContentHints,
        audioQuality: AudioQuality,
        sourceSong: SongItem?,
        refresh: Boolean,
        excludedProfiles: Set<String>,
    ): PlaybackResource {
        // Music video streams stay Metrolist's own video engine: BitChord's
        // resolver is audio-only, and handing it a video request is what broke
        // the player's video mode.
        if (hints.wantVideo) {
            return fallback.resolveRemote(videoId, hints, audioQuality, sourceSong, refresh, excludedProfiles)
        }
        // The download manager marks its requests with allowSabr; only those
        // need the download selector and an MP4 container for exported copies.
        val download = hints.allowSabr
        val requireM4a = download && Settings.shared.downloadLocation != AudioCacheManager.LOCATION_INTERNAL
        return try {
            resolveWithBitChord(videoId, sourceSong, download = download, requireM4a = requireM4a)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            Log.w(TAG, "BitChord stream resolution failed for $videoId, using Metrolist fallback", error)
            fallback.resolveRemote(videoId, hints, audioQuality, sourceSong, refresh, excludedProfiles)
        }
    }

    private suspend fun resolvePreferringBitChord(
        videoId: String,
        hints: ContentHints,
        audioQuality: AudioQuality,
        sourceSong: SongItem?,
        refresh: Boolean,
    ): PlaybackResource =
        resolveRemote(videoId, hints, audioQuality, sourceSong, refresh, emptySet())

    override suspend fun prewarm() {
        fallback.prewarm()
    }

    override suspend fun clearPlaybackFailures(videoId: String) {
        fallback.clearPlaybackFailures(videoId)
    }

    override suspend fun invalidateNetworkScope(state: PlaybackNetworkState) {
        fallback.invalidateNetworkScope(state)
    }

    override suspend fun resetExtractionBackoff() {
        fallback.resetExtractionBackoff()
    }

    override suspend fun invalidateAttestation() {
        fallback.invalidateAttestation()
    }

    override suspend fun refreshPlayerConfigAfterStreamRejection(): Boolean = fallback.refreshPlayerConfigAfterStreamRejection()

    override suspend fun close() {
        fallback.close()
    }

    override suspend fun reportPlaybackFailure(
        videoId: String,
        clientName: String?,
        responseCode: Int?,
        profileId: String?,
        hints: ContentHints,
        category: PlaybackFailureCategory,
    ) {
        fallback.reportPlaybackFailure(videoId, clientName, responseCode, profileId, hints, category)
    }

    override suspend fun reportPlaybackSuccess(
        profileId: String?,
        hints: ContentHints,
    ) {
        fallback.reportPlaybackSuccess(profileId, hints)
    }

    private fun parseUrlParams(url: String): Map<String, String> =
        runCatching {
            URI(url).rawQuery
                ?.split("&")
                ?.mapNotNull { part ->
                    val name = part.substringBefore('=', "")
                    val value = part.substringAfter('=', "")
                    if (name.isBlank()) null else name to value
                }?.toMap()
                .orEmpty()
        }.getOrDefault(emptyMap())

    private class SharedPreferencesConfigStore(
        context: Context,
    ) : InnerTubeXResolver.ConfigStore {
        private val prefs = context.getSharedPreferences("bitchord_resolver", Context.MODE_PRIVATE)

        override fun getString(key: String): String? = prefs.getString(key, null)

        override fun getLong(key: String): Long? = if (prefs.contains(key)) prefs.getLong(key, 0L) else null

        override fun putString(key: String, value: String) {
            prefs.edit().putString(key, value).apply()
        }

        override fun putLong(key: String, value: Long) {
            prefs.edit().putLong(key, value).apply()
        }
    }

    private companion object {
        const val TAG = "BitChordBackend"
        const val DOWNLOAD_MAX_KBPS = 320
    }
}
