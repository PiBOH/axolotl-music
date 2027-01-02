@file:OptIn(ExperimentalCoilApi::class)

package com.metrolist.android.playback

import android.content.Context
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.decode.BlackholeDecoder
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import com.metrolist.shared.api.artwork.AnimatedArtworkService
import com.metrolist.shared.api.artwork.CanvasContentSource
import com.metrolist.shared.api.artwork.effectiveCanvasContentSources
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.artworkExplicitness
import com.metrolist.shared.settings.PlayerThumbnailStyle
import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.CancellationException
import timber.log.Timber

internal suspend fun prefetchQueueArtwork(
    imageLoader: ImageLoader,
    context: Context,
    song: SongItem,
) {
    if (song.isLocal || song.id.startsWith("local_")) return
    if (Settings.shared.maxImageCacheSize <= 0) return
    val url =
        song.thumbnail?.takeIf {
            it.isNotBlank() && (it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true))
        } ?: return
    try {
        imageLoader.execute(
            ImageRequest
                .Builder(context)
                .data(url)
                .size(544)
                .memoryCachePolicy(CachePolicy.DISABLED)
                .decoderFactory(BlackholeDecoder.Factory())
                .build(),
        )
        Timber.tag(QUEUE_CACHE_TAG).d("artwork songId=%s", song.id)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Timber.tag(QUEUE_CACHE_TAG).w(error, "artwork prefetch failed songId=%s", song.id)
    }
}

internal suspend fun prefetchQueueCanvas(
    platform: AndroidPlayerPlatformServices,
    artworkService: AnimatedArtworkService,
    song: SongItem,
) {
    if (song.isLocal || song.id.startsWith("local_")) return
    if (Settings.shared.animatedArtworkCacheSize <= 0) return
    if (!Settings.shared.isCanvasEnabled || !Settings.shared.isAnimatedArtworkAllowedOnNetwork()) return
    val (order, enabled) =
        effectiveCanvasContentSources(
            Settings.shared.canvasSource,
            Settings.shared.canvasContentOrder,
            Settings.shared.canvasEnabledSources,
        )
    val allowed = enabled - CanvasContentSource.YOUTUBE_MUSIC_VIDEO
    if (allowed.isEmpty()) return
    val artist = song.artists.joinToString(", ") { it.name }
    if (artist.isBlank()) return
    val resolution = Settings.shared.animatedCoverResolution
    val wantsTall = Settings.shared.playerThumbnailStyle == PlayerThumbnailStyle.FULLSCREEN
    val appleId = song.album?.id ?: song.id
    for (source in order) {
        if (source !in allowed) continue
        try {
            val downloaded =
                when (source) {
                    CanvasContentSource.SPOTIFY_CANVAS -> {
                        if (platform.cachedAnimatedCover(song.id, source, resolution) != null) {
                            false
                        } else {
                            val url =
                                platform.spotifyCanvas(
                                    title = song.title,
                                    artist = artist,
                                    album = song.album?.name,
                                    durationMs = song.duration?.times(1_000L),
                                    primaryArtist = song.artists.firstOrNull()?.name,
                                )
                            if (url == null) {
                                false
                            } else {
                                platform.preloadAnimatedCover(song.id, source, url, tall = false)
                                true
                            }
                        }
                    }
                    CanvasContentSource.APPLE_MUSIC -> {
                        var square = platform.cachedAnimatedCover(appleId, source, resolution)
                        var tall =
                            if (wantsTall) {
                                platform.cachedAnimatedCover(appleId, source, resolution, tall = true)
                            } else {
                                null
                            }
                        if (square == null || (wantsTall && tall == null)) {
                            val fetched =
                                artworkService.fetchAnimatedCover(
                                    song.title,
                                    artist,
                                    song.album?.name,
                                    song.artworkExplicitness,
                                )
                            if (square == null) square = fetched?.url
                            if (wantsTall && tall == null) tall = fetched?.tallUrl
                        }
                        var any = false
                        if (square != null) {
                            platform.preloadAnimatedCover(appleId, source, square, tall = false)
                            any = true
                        }
                        if (wantsTall && tall != null) {
                            platform.preloadAnimatedCover(appleId, source, tall, tall = true)
                            any = true
                        }
                        any
                    }
                    CanvasContentSource.VIVIMUSIC -> {
                        if (platform.cachedAnimatedCover(song.id, source, resolution) != null) {
                            false
                        } else {
                            val url = artworkService.viviMusicCanvas(song.title, artist, song.album?.name)
                            if (url == null) {
                                false
                            } else {
                                platform.preloadAnimatedCover(song.id, source, url, tall = false)
                                true
                            }
                        }
                    }
                    CanvasContentSource.TIDAL -> {
                        if (platform.cachedAnimatedCover(song.id, source, resolution) != null) {
                            false
                        } else {
                            val url = artworkService.tidalCanvas(song.title, artist, song.album?.name)
                            if (url == null) {
                                false
                            } else {
                                platform.preloadAnimatedCover(song.id, source, url, tall = false)
                                true
                            }
                        }
                    }
                    CanvasContentSource.CONVX -> {
                        if (platform.cachedAnimatedCover(song.id, source, resolution) != null) {
                            false
                        } else {
                            val url = artworkService.convxCanvas(song.title, artist, song.album?.name)
                            if (url == null) {
                                false
                            } else {
                                platform.preloadAnimatedCover(song.id, source, url, tall = false)
                                true
                            }
                        }
                    }
                    CanvasContentSource.YOUTUBE_MUSIC_VIDEO -> false
                }
            if (downloaded) {
                Timber.tag(QUEUE_CACHE_TAG).d("canvas songId=%s source=%s", song.id, source.name)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Timber.tag(QUEUE_CACHE_TAG).w(error, "canvas source prefetch failed songId=%s source=%s", song.id, source.name)
        }
    }
}
