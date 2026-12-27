package com.metrolist.shared.api.artwork

import com.metrolist.shared.network.readTextLimited
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.youtube.logging.YtLogger
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.prepareGet
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The motion-artwork catalogues this app reads besides Spotify and Apple.
 *
 * Both are public catalogues that answer by title, artist and album, and both
 * hand back a plain video URL — an mp4 or an HLS playlist — that any decoder
 * can mount. Nothing here is tied to the player: a miss is the normal answer,
 * and every failure is a null rather than an exception.
 */
internal class MotionCanvasSources(
    private val httpClient: HttpClient,
) {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            explicitNulls = false
        }

    // ---- ViviMusic Canvas -------------------------------------------------

    @Serializable
    private data class ViviManifest(
        val items: List<ViviItem> = emptyList(),
    )

    @Serializable
    private data class ViviItem(
        val song: String = "",
        val artist: String = "",
        val album: String = "",
        val url: String = "",
    )

    private var viviManifest: ViviManifest? = null
    private var viviManifestAtMs = 0L

    /**
     * The clip the ViviMusic catalogue maps to this track, or null.
     *
     * The catalogue is one JSON index of song, artist, album and URL, so it is
     * fetched once and kept for a minute: a listener skipping through a queue
     * asks for a clip per track, and the index is the same file every time.
     */
    suspend fun viviMusic(
        title: String,
        artist: String,
        album: String?,
    ): String? {
        if (title.isBlank() || artist.isBlank()) return null
        val manifest = viviManifest() ?: return null
        val wantTitle = normalizeForMatch(title)
        val wantArtist = normalizeForMatch(artist)
        val wantAlbum = normalizeForMatch(album.orEmpty())
        if (wantTitle.isEmpty() || wantArtist.isEmpty()) return null
        val candidates =
            manifest.items.filter { item ->
                val itemTitle = normalizeForMatch(item.song)
                val itemArtist = normalizeForMatch(item.artist)
                val titleOk = itemTitle.isNotEmpty() && (wantTitle.contains(itemTitle) || itemTitle.contains(wantTitle))
                val artistOk =
                    itemArtist.isNotEmpty() && (wantArtist.contains(itemArtist) || itemArtist.contains(wantArtist))
                titleOk && artistOk && item.url.isNotBlank()
            }
        // The album only picks between candidates: the same title and artist can
        // sit on a single and on an album, and the catalogue's album name often
        // carries a suffix ("Deluxe", "Remastered") the app's metadata lacks.
        // Refusing the clip over that would hide it for most of a session.
        val match =
            candidates.firstOrNull { wantAlbum.isNotEmpty() && normalizeForMatch(it.album) == wantAlbum }
                ?: candidates.firstOrNull()
        if (match == null) {
            YtLogger.d(TAG, "ViviMusic canvas: no match")
            return null
        }
        YtLogger.d(TAG, "ViviMusic canvas: matched")
        return match.url
    }

    private suspend fun viviManifest(): ViviManifest? {
        val now = Clock.System.now().toEpochMilliseconds()
        viviManifest?.let { cached ->
            if (now - viviManifestAtMs < VIVI_MANIFEST_TTL_MS) return cached
        }
        val body =
            try {
                withTimeout(10.seconds) {
                    httpClient.prepareGet(VIVI_MANIFEST_URL).readTextLimited(MAX_JSON_RESPONSE_BYTES)
                }
            } catch (_: TimeoutCancellationException) {
                YtLogger.w(TAG, "ViviMusic canvas index timed out")
                return viviManifest
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                currentCoroutineContext().ensureActive()
                YtLogger.w(TAG, "ViviMusic canvas index failed (${error::class.simpleName})")
                return viviManifest
            }
        if (!body.status.isSuccess() || body.body.isNullOrBlank()) {
            YtLogger.w(TAG, "ViviMusic canvas index skipped: status=${body.status}")
            return viviManifest
        }
        val parsed =
            try {
                json.decodeFromString<ViviManifest>(body.body)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                currentCoroutineContext().ensureActive()
                YtLogger.w(TAG, "ViviMusic canvas index unreadable (${error::class.simpleName})")
                return viviManifest
            }
        viviManifest = parsed
        viviManifestAtMs = now
        return parsed
    }

    // ---- Convx Canvas ----------------------------------------------------

    @Serializable
    private data class ConvxCanvas(
        val animated: String? = null,
        val videoUrl: String? = null,
    )

    private val convxCache = mutableMapOf<String, Pair<String, Long>>()
    private val convxMutex = Mutex()

    /**
     * The clip the Convx artwork reference service returns for this track.
     *
     * The service answers by title, artist and album and hands back a static
     * image and the animation: the animation wins, and its `videoUrl` is the
     * fallback when `animated` is empty. Misses are cached for a minute too so
     * repeat asks for the same track do not hit the endpoint again.
     */
    suspend fun convx(
        title: String,
        artist: String,
        album: String?,
    ): String? {
        if (title.isBlank() || artist.isBlank()) return null
        val cacheKey = listOf(title, artist, album.orEmpty()).joinToString("|") { it.trim().lowercase() }
        val now = Clock.System.now().toEpochMilliseconds()
        val cached = convxMutex.withLock { convxCache[cacheKey]?.takeIf { now - it.second < CONVX_CACHE_TTL_MS } }
        if (cached != null) return cached.first.ifBlank { null }
        val body =
            try {
                withTimeout(12.seconds) {
                    httpClient
                        .prepareGet(CONVX_URL) {
                            parameter("s", title)
                            parameter("a", artist)
                            if (!album.isNullOrBlank()) parameter("al", album)
                        }.readTextLimited(MAX_JSON_RESPONSE_BYTES)
                }
            } catch (_: TimeoutCancellationException) {
                YtLogger.w(TAG, "Convx canvas lookup timed out")
                return null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                currentCoroutineContext().ensureActive()
                YtLogger.w(TAG, "Convx canvas lookup failed (${error::class.simpleName})")
                return null
            }
        if (!body.status.isSuccess() || body.body.isNullOrBlank()) return null
        val parsed =
            try {
                json.decodeFromString<ConvxCanvas>(body.body)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                currentCoroutineContext().ensureActive()
                return null
            }
        val url =
            listOf(parsed.animated, parsed.videoUrl)
                .firstOrNull { !it.isNullOrBlank() && it.startsWith("https://", ignoreCase = true) }
        convxMutex.withLock {
            if (convxCache.size > MAX_CONVX_CACHE_ENTRIES) convxCache.clear()
            convxCache[cacheKey] = (url ?: "") to now
        }
        if (url != null) YtLogger.d(TAG, "Convx canvas: matched") else YtLogger.d(TAG, "Convx canvas: no match")
        return url
    }

    // ---- Tidal ------------------------------------------------------------

    private data class TidalHit(
        val url: String,
        val atMs: Long,
    )

    private val tidalCache = mutableMapOf<String, TidalHit>()

    /**
     * The motion artwork Tidal publishes for this track, or null.
     *
     * Tidal answers a search with the album each track belongs to, and that
     * album carries a `videoCover` id when a looping clip exists. The id is a
     * path, not a URL: five parts, joined into the resources host below.
     */
    suspend fun tidal(
        title: String,
        artist: String,
        album: String?,
    ): String? {
        if (title.isBlank() || artist.isBlank()) return null
        val cacheKey = listOf(title, artist, album.orEmpty()).joinToString("|") { it.trim().lowercase() }
        val now = Clock.System.now().toEpochMilliseconds()
        tidalCache[cacheKey]?.let { hit ->
            if (now - hit.atMs < TIDAL_CACHE_TTL_MS) return hit.url
            tidalCache.remove(cacheKey)
        }
        val query = listOfNotNull(album?.takeIf { it.isNotBlank() }, artist, title).joinToString(" ")
        val body =
            try {
                withTimeout(12.seconds) {
                    httpClient
                        .prepareGet(TIDAL_SEARCH_URL) {
                            header("X-Tidal-Token", TIDAL_TOKEN)
                            parameter("query", query)
                            parameter("limit", "10")
                            parameter("types", "TRACKS")
                            parameter("countryCode", tidalCountry())
                        }.readTextLimited(MAX_JSON_RESPONSE_BYTES)
                }
            } catch (_: TimeoutCancellationException) {
                YtLogger.w(TAG, "Tidal canvas search timed out")
                return null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                currentCoroutineContext().ensureActive()
                YtLogger.w(TAG, "Tidal canvas search failed (${error::class.simpleName})")
                return null
            }
        if (!body.status.isSuccess() || body.body.isNullOrBlank()) return null
        val root =
            try {
                json.parseToJsonElement(body.body)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                currentCoroutineContext().ensureActive()
                return null
            }
        val items = (root as? JsonObject)?.get("tracks")?.jsonObject?.get("items") as? JsonArray ?: return null
        val wantTitle = normalizeForMatch(title)
        val wantArtists =
            artist
                .split(ARTIST_SPLIT)
                .map(::normalizeForMatch)
                .filter { it.isNotEmpty() }
        for (item in items) {
            val track = item as? JsonObject ?: continue
            val resultTitle = track["title"]?.jsonPrimitive?.contentOrNull ?: continue
            if (normalizeForMatch(resultTitle) != wantTitle) continue
            val resultArtists =
                (track["artists"] as? JsonArray)
                    ?.mapNotNull { it.jsonObject["name"]?.jsonPrimitive?.contentOrNull }
                    .orEmpty()
                    .map(::normalizeForMatch)
            if (wantArtists.isEmpty() || !wantArtists.all { want -> resultArtists.any { it == want } }) continue
            val videoCover =
                (track["album"] as? JsonObject)?.get("videoCover")?.jsonPrimitive?.contentOrNull
                    ?: track["videoCover"]?.jsonPrimitive?.contentOrNull
            val url = videoCover?.let(::tidalVideoUrl) ?: continue
            tidalCache[cacheKey] = TidalHit(url, now)
            YtLogger.d(TAG, "Tidal canvas: matched")
            return url
        }
        YtLogger.d(TAG, "Tidal canvas: no match")
        return null
    }

    private fun tidalVideoUrl(id: String): String? {
        val parts = id.split("-")
        if (parts.size != 5 || parts.any { it.isBlank() }) return null
        return "https://resources.tidal.com/videos/${parts[0]}/${parts[1]}/${parts[2]}/${parts[3]}/${parts[4]}/1280x1280.mp4"
    }

    private fun tidalCountry(): String {
        val country = Settings.shared.lastResolvedContentCountry
        return country.takeIf { it.length == 2 }?.uppercase() ?: "US"
    }

    private companion object {
        const val TAG = "MotionCanvas"
        const val VIVI_MANIFEST_URL = "https://vivimusicanvas.mkmdevilmi.workers.dev/canvas.json"
        const val TIDAL_SEARCH_URL = "https://api.tidal.com/v1/search"
        const val CONVX_URL = "https://artwork-reference.koiiverse.cloud/"
        const val CONVX_CACHE_TTL_MS = 60_000L
        const val MAX_CONVX_CACHE_ENTRIES = 256

        /** Tidal's public embed-player token, the one its own web player sends. */
        const val TIDAL_TOKEN = "vNVdglQOjFJJGG2U"
        const val MAX_JSON_RESPONSE_BYTES = 4 * 1024 * 1024
        const val VIVI_MANIFEST_TTL_MS = 60_000L
        const val TIDAL_CACHE_TTL_MS = 24 * 60 * 60 * 1000L
        val ARTIST_SPLIT =
            Regex("(?:\\s*,\\s*|\\s*&\\s*|\\s+×\\s+|\\s+x\\s+|\\bfeat\\.?\\b|\\bft\\.?\\b|\\bfeaturing\\b|\\bwith\\b)", RegexOption.IGNORE_CASE)
    }
}

/** Lower case, letters and digits only, one space between words. */
internal fun normalizeForMatch(value: String): String =
    buildString(value.length) {
        var lastWasSpace = true
        for (char in value) {
            when {
                char.isLetterOrDigit() -> {
                    append(char.lowercaseChar())
                    lastWasSpace = false
                }
                !lastWasSpace -> {
                    append(' ')
                    lastWasSpace = true
                }
            }
        }
    }.trim()
