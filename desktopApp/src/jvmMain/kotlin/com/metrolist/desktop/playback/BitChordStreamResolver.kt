package com.metrolist.desktop.playback

import com.metrolist.innertubex.extraction.AudioQuality
import com.metrolist.innertubex.extraction.ContentHints
import com.metrolist.innertubex.extraction.TokenProvider
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.playback.PlaybackFailureCategory
import com.metrolist.shared.state.GlobalYouTube
import com.metrolist.shared.utils.Logger
import com.metrolist.shared.youtube.playback.PlaybackNetworkState
import com.metrolist.shared.youtube.playback.PlaybackResource
import com.metrolist.shared.youtube.playback.StreamResolver
import com.music.bitchord.data.innertube.InnerTubeXResolver
import com.music.bitchord.data.innertube.Innertube
import com.music.bitchord.data.innertube.StreamResolver as BitChordResolver
import kotlinx.coroutines.CancellationException
import org.koin.mp.KoinPlatform
import java.io.File
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Properties
import kotlin.time.Instant

/**
 * Audio stream resolution rebuilt on BitChord v1.10.1 Hotfix: its InnerTubeX
 * client catalog, NewPipe failsafe and URL probe resolve every song first.
 * Metrolist's resolver stays behind it as the last-resort fallback, while the
 * video engine stays Metrolist's own latest one.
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
            val root =
                File(
                    System.getenv("AXOLOTL_CONFIG_DIR")?.takeIf { it.isNotBlank() }
                        ?: (System.getProperty("user.home") + "/.axolotlmusic"),
                    "bitchord",
                )
            root.mkdirs()
            val store = PropertiesConfigStore(File(root, "resolver.properties"))
            val tokenProvider = runCatching { KoinPlatform.getKoinOrNull()?.getOrNull<TokenProvider>() }.getOrNull()
            InnerTubeXResolver.init(root, store, tokenProvider)
            syncSession()
            initialized = true
            Logger.i(TAG, "BitChord backend initialized for desktop audio streams")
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
    ): PlaybackResource {
        ensureInitialized()
        syncSession()
        val url = BitChordResolver.resolve(videoId)
        val headers = runCatching { BitChordResolver.mediaHeadersFor(url) }.getOrDefault(emptyMap())
        val parsed = parseUrlParams(url)
        val mime = parsed["mime"]?.let { URLDecoder.decode(it, StandardCharsets.UTF_8.name()) }
        return PlaybackResource(
            videoId = videoId,
            url = url,
            headers = headers,
            loudnessDb = BitChordResolver.loudnessDbFor(videoId),
            expiresAt = parsed["expire"]?.toLongOrNull()?.let { Instant.fromEpochSeconds(it) },
            itag = parsed["itag"]?.toIntOrNull(),
            mimeType = mime ?: if (url.contains("mime=audio%2Fwebm", ignoreCase = true)) "audio/webm" else "audio/mp4",
            bitrate = parsed["bitrate"]?.toIntOrNull(),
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
        if (System.getenv("AXOLOTL_FORCE_METROLIST_FALLBACK") == "1") {
            Logger.w(TAG, "AXOLOTL_FORCE_METROLIST_FALLBACK=1 for $videoId, using Metrolist fallback")
            return fallback.resolveRemote(videoId, hints, audioQuality, sourceSong, refresh, excludedProfiles)
        }
        return try {
            resolveWithBitChord(videoId, sourceSong)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            Logger.w(TAG, "BitChord stream resolution failed for $videoId, using Metrolist fallback", error)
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

    private class PropertiesConfigStore(
        private val file: File,
    ) : InnerTubeXResolver.ConfigStore {
        private val properties =
            Properties().apply {
                if (file.isFile) runCatching { file.inputStream().use(::load) }
            }

        private fun save() {
            runCatching {
                file.parentFile?.mkdirs()
                file.outputStream().use { properties.store(it, "BitChord resolver") }
            }
        }

        override fun getString(key: String): String? = properties.getProperty(key)

        override fun getLong(key: String): Long? = properties.getProperty(key)?.toLongOrNull()

        override fun putString(key: String, value: String) {
            properties.setProperty(key, value)
            save()
        }

        override fun putLong(key: String, value: Long) {
            properties.setProperty(key, value.toString())
            save()
        }
    }

    private companion object {
        const val TAG = "BitChordBackend"
    }
}
