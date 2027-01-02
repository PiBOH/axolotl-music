/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.state.playback

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.metrolist.desktop.state.app.AppState
import com.metrolist.shared.api.artwork.CanvasContentSource
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.artworkExplicitness
import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal suspend fun resolveDesktopAnimatedCoverUrl(song: SongItem): String? {
    if (!Settings.shared.enableAnimatedCovers || !Settings.shared.isAnimatedArtworkAllowedOnNetwork()) return null
    val enabledSources = CanvasContentSource.parseEnabled(Settings.shared.canvasEnabledSources)
    if (CanvasContentSource.SPOTIFY_CANVAS !in enabledSources && CanvasContentSource.APPLE_MUSIC !in enabledSources) {
        return null
    }
    val artist = song.artists.joinToString(", ") { it.name }
    if (artist.isBlank()) return null
    val result =
        try {
            withContext(Dispatchers.IO) {
                coroutineScope {
                    val spotify =
                        async {
                            if (CanvasContentSource.SPOTIFY_CANVAS !in enabledSources) return@async null
                            AppState.directCanvasProvider.getSpotifyCanvas(
                                title = song.title,
                                artist = artist,
                                album = song.album?.name,
                                duration = song.duration?.times(1_000L),
                                primaryArtist = song.artists.firstOrNull()?.name,
                            )
                        }
                    val appleMusic =
                        async {
                            if (CanvasContentSource.APPLE_MUSIC !in enabledSources) return@async null
                            AppState.animatedArtworkService
                                .fetchAnimatedCover(
                                    song.title,
                                    artist,
                                    song.album?.name,
                                    song.artworkExplicitness,
                                )?.url
                        }
                    spotify.await() to appleMusic.await()
                }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
    return result?.let { (spotify, appleMusic) ->
        CanvasContentSource
            .parseOrder(Settings.shared.canvasContentOrder)
            .filter { it in enabledSources }
            .firstNotNullOfOrNull { source ->
                when (source) {
                    CanvasContentSource.SPOTIFY_CANVAS -> spotify
                    CanvasContentSource.APPLE_MUSIC -> appleMusic
                    else -> null
                }
            }
    }
}

internal class DesktopAnimatedArtwork(
    private val scope: CoroutineScope,
) {
    private var currentTrack: SongItem? = null
    private var _animatedCoverUrl: String? by mutableStateOf(null)
    var animatedCoverSongId: String? by mutableStateOf(null)
        private set
    val animatedCoverUrl: String?
        get() = resolvedAnimatedCoverUrl(currentTrack, _animatedCoverUrl, animatedCoverSongId)
    private var animatedCoverFetchJob: Job? = null

    init {
        scope.launch {
            snapshotFlow {
                Triple(
                    Settings.shared.enableAnimatedCovers,
                    Settings.shared.animatedCoverResolution,
                    Settings.shared.canvasContentOrder,
                ) to Settings.shared.canvasEnabledSources
            }.distinctUntilChanged().collectLatest { (options, _) ->
                val (enabled, _, _) = options
                if (enabled) {
                    currentTrack?.let(::fetchAnimatedCover)
                } else {
                    animatedCoverFetchJob?.cancel()
                    _animatedCoverUrl = null
                    animatedCoverSongId = null
                }
            }
        }
    }

    fun updateTrack(
        effectiveTrack: SongItem?,
        startArtworkFetch: Boolean = true,
    ) {
        val previousTrack = currentTrack
        val retainedCoverUrl =
            retainedAnimatedCoverUrl(
                previousSongId = previousTrack?.id,
                nextSongId = effectiveTrack?.id,
                previousAlbumId = previousTrack?.album?.id,
                nextAlbumId = effectiveTrack?.album?.id,
                animatedCoverUrl = _animatedCoverUrl,
                animatedCoversEnabled = Settings.shared.enableAnimatedCovers,
            )

        if (retainedCoverUrl == null) animatedCoverFetchJob?.cancel()

        currentTrack = effectiveTrack
        _animatedCoverUrl = retainedCoverUrl
        animatedCoverSongId = if (retainedCoverUrl != null) effectiveTrack?.id else null

        if (effectiveTrack != null && startArtworkFetch && retainedCoverUrl == null) fetchAnimatedCover(effectiveTrack)
    }

    private fun fetchAnimatedCover(song: SongItem) {
        if (!Settings.shared.enableAnimatedCovers) return
        val songId = song.id
        animatedCoverFetchJob?.cancel()
        animatedCoverFetchJob =
            scope.launch {
                val url =
                    try {
                        resolveDesktopAnimatedCoverUrl(song)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        null
                    }
                if (Settings.shared.enableAnimatedCovers && currentTrack?.id == songId) {
                    _animatedCoverUrl = url
                    animatedCoverSongId = songId
                }
            }
    }
}
