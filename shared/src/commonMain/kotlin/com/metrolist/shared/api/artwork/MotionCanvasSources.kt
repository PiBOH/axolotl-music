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
 * The two motion-artwork catalogues this app reads besides Spotify and Apple.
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
    internal data class ViviItem(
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
        // Vivi's strict 3-way match: song and artist must contain each other
        // after normalisation, and the album must be equal. A loose album match
        // surfaced clips for the wrong release, so the album is not a tie-breaker.
        val match = matchViviItem(manifest.items, title, artist, album.orEmpty())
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

        /** Tidal's public embed-player token, the one its own web player sends. */
        const val TIDAL_TOKEN = "vNVdglQOjFJJGG2U"
        const val MAX_JSON_RESPONSE_BYTES = 4 * 1024 * 1024
        const val VIVI_MANIFEST_TTL_MS = 60_000L
        const val TIDAL_CACHE_TTL_MS = 24 * 60 * 60 * 1000L
        val ARTIST_SPLIT =
            Regex("(?:\\s*,\\s*|\\s*&\\s*|\\s+×\\s+|\\s+x\\s+|\\bfeat\\.?\\b|\\bft\\.?\\b|\\bfeaturing\\b|\\bwith\\b)", RegexOption.IGNORE_CASE)
    }
}

internal fun matchViviItem(
    items: List<MotionCanvasSources.ViviItem>,
    title: String,
    artist: String,
    album: String,
): MotionCanvasSources.ViviItem? {
    if (title.isBlank() || artist.isBlank()) return null
    val wantTitle = normalizeForMatch(title)
    val wantArtist = normalizeForMatch(artist)
    val wantAlbum = normalizeForMatch(album)
    if (wantTitle.isEmpty() || wantArtist.isEmpty()) return null
    return items.firstOrNull { item ->
        val itemTitle = normalizeForMatch(item.song)
        val itemArtist = normalizeForMatch(item.artist)
        val titleOk = itemTitle.isNotEmpty() && (wantTitle.contains(itemTitle) || itemTitle.contains(wantTitle))
        val artistOk =
            itemArtist.isNotEmpty() && (wantArtist.contains(itemArtist) || itemArtist.contains(wantArtist))
        val albumOk = wantAlbum == normalizeForMatch(item.album)
        titleOk && artistOk && albumOk && item.url.isNotBlank()
    }
}

/**
 * Vivi's comparison key: case-folded, diacritics removed, letters and digits
 * only, one space between words. Common Latin accents are folded in shared
 * code so Android, desktop and iOS compare a title the same way.
 */
internal fun normalizeForMatch(value: String): String =
    buildString(value.length) {
        var lastWasSpace = true
        for (raw in value) {
            val char = DIACRITIC_FOLD[raw.lowercaseChar()] ?: raw.lowercaseChar()
            when {
                char in 'a'..'z' || char in '0'..'9' -> {
                    append(char)
                    lastWasSpace = false
                }
                !lastWasSpace -> {
                    append(' ')
                    lastWasSpace = true
                }
            }
        }
    }.trim()

private val DIACRITIC_FOLD: Map<Char, Char> =
    buildMap {
        val groups =
            listOf(
                "a" to "àáâãäåāăą",
                "c" to "çćĉċč",
                "d" to "ďđ",
                "e" to "èéêëēĕėęě",
                "g" to "ĝğġģ",
                "h" to "ĥħ",
                "i" to "ìíîïĩīĭįı",
                "j" to "ĵ",
                "k" to "ķ",
                "l" to "ĺļľŀł",
                "n" to "ñńņňŉ",
                "o" to "òóôõöøōŏőœ",
                "r" to "ŕŗř",
                "s" to "śŝşš",
                "t" to "ţťŧ",
                "u" to "ùúûüũūŭůűų",
                "w" to "ŵ",
                "y" to "ýÿŷ",
                "z" to "źżž",
            )
        for ((plain, accented) in groups) {
            for (char in accented) put(char, plain[0])
        }
    }
