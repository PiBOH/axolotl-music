package com.piboh.axolotl.desktop.data.network.lyrics

import com.music.kugou.KuGou
import com.music.lrclib.LrcLib
import com.music.paxsenix.Paxsenix
import com.music.simpmusic.SimpMusicLyrics
import com.music.unison.Unison
import com.piboh.axolotl.betterlyrics.BetterLyrics
import com.piboh.axolotl.desktop.BuildConfig
import com.music.youlyplus.YouLyPlus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The online lyrics sources, in the priority order the mobile app uses.
 *
 * Every provider answers with a raw LRC body: the caller parses it with the
 * shared [com.piboh.axolotl.desktop.utils.LrcParser] and caches the result. A
 * provider that fails or times out is skipped, so one dead service never
 * leaves a song without lyrics while another source is reachable.
 */
class LyricsProvidersClient(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    data class ProviderResult(val source: String, val text: String)

    companion object {
        /** The source PixelPlayer Desktop itself ships; the chain always starts here. */
        const val UPSTREAM_PROVIDER = "LrcLib"

        /**
         * The desktop edition's sources: PixelPlayer's own source first, then ours.
         *
         * LrcLib is the only online source PixelPlayer Desktop ships, so it is asked
         * before the extra providers this repository adds — a track PixelPlayer would
         * have found lyrics for gets the same answer here, and the rest of the list is
         * the fallback that PixelPlayer does not have.
         */
        val DEFAULT_ORDER = listOf(
            "LrcLib",
            "YouLyPlus",
            "Paxsenix",
            "BetterLyrics",
            "Kugou",
            "Unison",
            "SimpMusic"
        )

        val DEFAULT_ENABLED: List<String> = DEFAULT_ORDER

        /**
         * The chain actually walked: the upstream source first, then the enabled
         * providers in the order the profile saved them, unknown names dropped.
         * Names the profile does not carry are never added, so turning a provider
         * off keeps it off.
         */
        fun resolveOrder(enabled: List<String>): List<String> {
            val saved = enabled.ifEmpty { DEFAULT_ENABLED }
                .filter { it in DEFAULT_ORDER }
                .distinct()
            if (UPSTREAM_PROVIDER !in saved) return saved
            return listOf(UPSTREAM_PROVIDER) + saved.filter { it != UPSTREAM_PROVIDER }
        }

        fun displayName(key: String): String = when (key) {
            "BetterLyrics" -> "Better Lyrics"
            "Kugou" -> "KuGou"
            "SimpMusic" -> "SimpMusic"
            else -> key
        }
    }

    private val paxsenixReady: Boolean by lazy {
        runCatching { Paxsenix.init(BuildConfig.APP_VERSION_NAME) }.isSuccess
    }

    /**
     * Fetches the first usable body from the enabled providers.
     *
     * [durationSeconds] is what the providers compare against their catalogue
     * entries; [videoId] is only used by SimpMusic, which addresses a track by
     * its YouTube id instead of title and artist.
     */
    suspend fun fetch(
        title: String,
        artist: String,
        durationSeconds: Int,
        album: String? = null,
        videoId: String? = null,
        enabled: List<String> = DEFAULT_ENABLED
    ): ProviderResult? = withContext(ioDispatcher) {
        if (title.isBlank()) return@withContext null
        val order = resolveOrder(enabled)
        println("[lyrics] chain for \"$title\" / \"$artist\": ${order.joinToString()}")
        for (provider in order) {
            val attempt = runCatching {
                withTimeoutOrNull(15_000L) {
                    when (provider) {
                        "YouLyPlus" -> YouLyPlus.getLyrics(title, artist, durationSeconds, album, videoId).getOrThrow()
                        "Paxsenix" -> {
                            if (!paxsenixReady) error("Paxsenix is not initialized")
                            Paxsenix.getLyrics(title, artist, durationSeconds, album).getOrThrow()
                        }
                        "BetterLyrics" -> BetterLyrics.getLyrics(title, artist, durationSeconds, album).getOrThrow()
                        "LrcLib" -> LrcLib.getLyrics(title, artist, durationSeconds, album).getOrThrow()
                        "Kugou" -> KuGou.getLyrics(title, artist, durationSeconds, album).getOrThrow()
                        "Unison" -> Unison.getLyrics(title, artist, durationSeconds, album, videoId).getOrThrow()
                        "SimpMusic" -> videoId
                            ?.takeIf { it.isNotBlank() }
                            ?.let { SimpMusicLyrics.getLyrics(it, durationSeconds).getOrThrow() }
                            ?: error("SimpMusic needs a video id")
                        else -> error("Unknown provider")
                    }
                }
            }
            attempt.exceptionOrNull()?.let { error ->
                println("[lyrics] $provider failed: ${error::class.simpleName}: ${error.message}")
            }
            val body = attempt.getOrNull()
            if (body.isNullOrBlank()) {
                println("[lyrics] $provider: no lyrics${if (attempt.exceptionOrNull() == null) " (timed out or empty body)" else ""}")
                continue
            }
            println("[lyrics] $provider answered ${body.length} chars")
            return@withContext ProviderResult(provider, body)
        }
        println("[lyrics] no provider answered")
        null
    }
}
