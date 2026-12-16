package com.metrolist.shared.youtube.playback

import com.metrolist.innertubex.extraction.PoTokenResult
import com.metrolist.innertubex.extraction.TokenProvider
import com.metrolist.innertubex.extraction.TokenProviderCapabilities
import com.metrolist.innertubex.extraction.strategy.PoTokenProviderKind
import com.metrolist.shared.youtube.logging.YtLogger
import com.zemer.cipher.potoken.PoTokenGenerator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Mints the WebView BotGuard tokens through ZemerTeam/zemer-cipher.
 *
 * The session token is bound to the visitor data and reused; the per-video
 * token is bound to the video id and becomes the stream's streaming data.
 */
class AndroidTokenProvider : TokenProvider {
    override val capabilities =
        TokenProviderCapabilities(
            providers = setOf(PoTokenProviderKind.WEB_BOTGUARD),
            usesWebView = true,
        )

    private val mutex = Mutex()
    private val generator by lazy { PoTokenGenerator() }

    suspend fun prewarm() = Unit

    override suspend fun getPoToken(
        videoId: String,
        visitorData: String,
        cookie: String?,
    ): PoTokenResult? {
        if (visitorData.isBlank()) return null
        return withContext(Dispatchers.IO) {
            mutex.withLock {
                try {
                    val token = generator.getWebClientPoToken(videoId, visitorData) ?: return@withLock null
                    PoTokenResult(
                        playerRequestToken = token.playerRequestPoToken,
                        streamingDataToken = token.streamingDataPoToken,
                        visitorData = visitorData,
                    )
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    YtLogger.w(TAG, "getPoToken failed type=${error::class.simpleName}")
                    null
                }
            }
        }
    }

    override suspend fun close() {
        withContext(NonCancellable) {
            mutex.withLock { Unit }
        }
    }

    override suspend fun invalidateAttestation() = close()

    private companion object {
        private const val TAG = "AndroidTokenProvider"
    }
}
