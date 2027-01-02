package com.metrolist.android.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.metrolist.android.R
import com.metrolist.android.ui.components.AnimatedCoverVideo
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.v17_audio_mode
import com.metrolist.shared.generated.resources.v17_audio_output
import com.metrolist.shared.generated.resources.v17_output_canvas
import com.metrolist.shared.generated.resources.v17_output_canvas_wifi_only
import com.metrolist.shared.generated.resources.v17_output_unknown
import com.metrolist.shared.generated.resources.v17_playing_from
import com.metrolist.shared.generated.resources.v17_queue_empty
import com.metrolist.shared.generated.resources.v17_up_next
import com.metrolist.shared.generated.resources.v17_video_mode
import com.metrolist.shared.playback.LocalPlayerSession
import com.metrolist.shared.settings.ConvxPlayerBackgroundStyle
import com.metrolist.shared.settings.ConvxPlayerLook
import com.metrolist.shared.settings.ConvxSliderStyle
import com.metrolist.shared.ui.components.PlayerMenuAction
import com.metrolist.shared.ui.components.PopupVisibility
import com.metrolist.shared.ui.components.lyrics.LyricsOffsetEditor
import com.metrolist.android.playback.LocalPlayerConnection
import com.metrolist.shared.ui.player.LocalPlayerPlatform
import com.metrolist.shared.ui.player.LyricsViewWithPosition
import com.metrolist.shared.viewmodels.PlayerViewModel
import com.metrolist.shared.settings.Settings as AppSettings
import com.music.bitchord.data.NerdStats
import com.music.bitchord.playback.PlaybackPosition
import com.music.bitchord.ui.player.PlaybackQualityLabel
import com.music.bitchord.ui.player.V17ActionRow
import com.music.bitchord.ui.player.V17AudioOutputSheet
import com.music.bitchord.ui.player.V17DeviceCaption
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private enum class ConvxPage { COVER, LYRICS, QUEUE }

/**
 * The v17 player in Convx's shape: artwork pane, lyrics or queue, with the
 * seek bar, transport, volume bar and the existing BitChord action row below.
 */
@Composable
fun ConvxNowPlaying(
    viewModel: PlayerViewModel,
    onClose: () -> Unit,
    onNavigateToAlbum: (String) -> Unit = {},
    onNavigateToArtist: (String) -> Unit = {},
    onNavigateToListenTogether: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    BitchordPlayerBridge.install(context)
    val platform = LocalPlayerPlatform.current
    val session = LocalPlayerSession.current
    val settings = AppSettings.shared
    val uiState by viewModel.uiState.collectAsState()
    val positionState by viewModel.currentPosition.collectAsState()
    val wantsPlayback by viewModel.wantsPlaybackState.collectAsState()
    val falseFlow = remember { MutableStateFlow(false) }
    val zeroVolume = remember { MutableStateFlow(0f) }
    val loading by (session?.isPlaybackLoading ?: falseFlow).collectAsState()
    val deviceVolume by (session?.deviceVolume ?: zeroVolume).collectAsState()
    val song = uiState.currentSong ?: return
    val bitchordSong = remember(song) { song.toBitchordSong() }
    val noResourceFlow = remember { MutableStateFlow<com.metrolist.shared.youtube.playback.PlaybackResource?>(null) }
    val playbackResource by (session?.currentPlaybackResource ?: noResourceFlow).collectAsState()
    LaunchedEffect(song.id) {
        NerdStats.onTrackTransition(song.id)
        snapshotFlow { playbackResource }.collect { resource ->
            val active = resource?.takeIf { it.videoId == song.id } ?: return@collect
            NerdStats.publish(
                NerdStats.Snapshot(
                    mimeType = active.mimeType,
                    bitrateKbps = active.bitrate?.let { it / 1000 }?.takeIf { it > 0 },
                    sampleRateHz = active.sampleRate,
                    sourceName = active.clientName,
                    mediaId = song.id,
                ),
                NerdStats.currentGeneration,
            )
        }
    }
    val playing = uiState.isPlaying || wantsPlayback
    // Delay pause transitions so a transient state change does not flash the play glyph.
    var glyphPlaying by remember { mutableStateOf(playing) }
    LaunchedEffect(playing) {
        if (!playing) delay(120L)
        glyphPlaying = playing
    }
    val artUrl = song.displayThumbnail ?: song.thumbnail
    val artistNames = song.artists.joinToString(", ") { it.name }.ifBlank { "Unknown artist" }
    val queueItems = uiState.queueItems
    val queueKeys = uiState.queueEntryKeys
    val currentIndex = uiState.currentQueueIndex

    LaunchedEffect(song.id) { viewModel.loadLyrics(song) }
    val playbackPosition = remember { PlaybackPosition() }
    playbackPosition.report(positionState, isPlaying = uiState.isPlaying)
    LaunchedEffect(song.id) { playbackPosition.seeks++ }

    val canvasEnabled = settings.isCanvasEnabled
    val resolvedCanvasKey =
        remember(uiState.currentSong) {
            uiState.currentSong?.let {
                listOf(
                    it.spotifyAnimatedCoverUrl,
                    it.appleMusicAnimatedCoverUrl,
                    it.appleMusicTallAnimatedCoverUrl,
                    it.viviMusicAnimatedCoverUrl,
                    it.tidalAnimatedCoverUrl,
                    it.convxAnimatedCoverUrl,
                    it.musicVideoCanvas?.url,
                )
            }
        }
    var clip by remember(song.id) { mutableStateOf<PlayerViewModel.CanvasClip?>(null) }
    DisposableEffect(viewModel) {
        viewModel.setCanvasVisible(true, withMusicVideo = false)
        onDispose { viewModel.setCanvasVisible(false) }
    }
    LaunchedEffect(
        song.id,
        canvasEnabled,
        resolvedCanvasKey,
        settings.canvasSource,
        settings.canvasContentOrder,
        settings.canvasEnabledSources,
    ) {
        if (!canvasEnabled) {
            clip = null
            return@LaunchedEffect
        }
        val current = viewModel.currentCanvasClip()
        if (current != null) {
            clip = current
        } else {
            viewModel.refreshCanvasForCurrentSong()
            clip = viewModel.currentCanvasClip()
        }
    }

    var page by remember { mutableStateOf(ConvxPage.COVER) }
    var scrubPosition by remember { mutableStateOf<Long?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var lyricsMenuOpen by remember { mutableStateOf(false) }
    var lyricsOffsetOpen by remember { mutableStateOf(false) }
    var detailsOpen by remember { mutableStateOf(false) }
    var outputOpen by remember { mutableStateOf(false) }
    var controlsShown by remember { mutableStateOf(true) }
    var lastInteraction by remember { mutableLongStateOf(0L) }
    val playerHaze = remember { HazeState() }

    BackHandler(enabled = page != ConvxPage.COVER && !lyricsOffsetOpen) { page = ConvxPage.COVER }
    BackHandler(enabled = outputOpen) { outputOpen = false }
    LaunchedEffect(page, lastInteraction, lyricsMenuOpen, lyricsOffsetOpen, isLandscape) {
        if (!isLandscape && page == ConvxPage.LYRICS && !lyricsMenuOpen && !lyricsOffsetOpen) {
            controlsShown = true
            delay(3000)
            controlsShown = false
        } else {
            controlsShown = true
        }
    }

    val style = settings.v17PlayerBackgroundStyle
    val hero = settings.v17PlayerLook == ConvxPlayerLook.HERO
    val ink =
        when (style) {
            ConvxPlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.onSurface
            ConvxPlayerBackgroundStyle.STATIC, ConvxPlayerBackgroundStyle.CUSTOM_GRADIENT ->
                flatInkColor(style, settings.v17StaticColor, settings.v17GradientPreset)
            else -> Color.White
        }
    val artworkSurface = convxArtworkSurface(style, ink)
    val secondaryInk =
        if (style == ConvxPlayerBackgroundStyle.DEFAULT) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            ink.copy(alpha = 0.62f)
        }
    val timeInk = if (style == ConvxPlayerBackgroundStyle.DEFAULT) MaterialTheme.colorScheme.onSurfaceVariant else ink.copy(alpha = 0.65f)
    val fallbackDuration = remember { MutableStateFlow(0L) }
    val sessionDuration by (session?.duration ?: fallbackDuration).collectAsState()
    val durationMs = (song.duration ?: 0L).takeIf { it > 0L } ?: sessionDuration
    val shownPosition = scrubPosition ?: positionState
    val nextIndex = currentIndex + 1
    val nextItem = queueItems.getOrNull(nextIndex)
    val nextKey = queueKeys.getOrNull(nextIndex)
    val actions: @Composable (Boolean) -> Unit = { showDeviceCaption ->
        V17ActionRow(
            lyricsOpen = page == ConvxPage.LYRICS,
            queueOpen = page == ConvxPage.QUEUE,
            shuffleEnabled = uiState.isShuffleOn,
            repeatMode = uiState.repeatMode,
            autoplayEnabled = settings.autoLoadMore,
            onToggleLyrics = { page = if (page == ConvxPage.LYRICS) ConvxPage.COVER else ConvxPage.LYRICS },
            onToggleQueue = { page = if (page == ConvxPage.QUEUE) ConvxPage.COVER else ConvxPage.QUEUE },
            onToggleShuffle = { viewModel.toggleShuffle() },
            onCycleRepeat = { viewModel.toggleRepeat() },
            onToggleAutoplay = { AppSettings.shared.autoLoadMore = !AppSettings.shared.autoLoadMore },
            onOpenOutput = { outputOpen = true },
            onListenTogether = onNavigateToListenTogether,
            onOpenListenTogetherMembers = onNavigateToListenTogether,
            deviceCaption = if (showDeviceCaption) {
                {
                    V17DeviceCaption(
                        accountName = null,
                        onOpenOutput = { outputOpen = true },
                        onOpenMembers = onNavigateToListenTogether,
                    )
                }
            } else {
                null
            },
        )
    }

    Box(modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().hazeSource(playerHaze)) {
        ConvxBackdrop(
            style = style,
            artworkUrl = artUrl,
            hero = hero,
            staticColor = settings.v17StaticColor,
            gradientPreset = settings.v17GradientPreset,
            gradientAngle = settings.v17GradientAngle,
            animated = playing,
            modifier = Modifier.fillMaxSize(),
        )
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wideLayout = maxWidth > maxHeight
            val boxWidth = maxWidth
            val scale =
                if (wideLayout) {
                    ((maxHeight - 72.dp).value / 385f).coerceIn(0.62f, 1f)
                } else {
                    min(maxWidth.value / 393f, maxHeight.value / 852f).coerceIn(0.45f, 1.35f)
                }
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density * scale, baseDensity.fontScale)) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.type == PointerEventType.Press) {
                                        lastInteraction = System.currentTimeMillis()
                                    }
                                }
                            }
                        },
                ) {
                    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                        if (wideLayout) {
                            // Wide layout from Convx PlayerV2Frame: square artwork or the queue in the left pane,
                            // the whole control stack in a fitted right column, actions remain under the volume bar.
                            val controlsWidth = (boxWidth * 0.49f).coerceAtMost(417.dp)
                            if (!hero) {
                                ConvxTopControl(
                                    videoAvailable = settings.v17ShowVideoSwitch && uiState.isVideoAvailable,
                                    videoActive = uiState.isVideoModeActive,
                                    ink = ink,
                                    onSelectMode = { video -> if (video != uiState.isVideoModeActive) viewModel.toggleVideoMode() },
                                    onClose = onClose,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Box(Modifier.fillMaxWidth().weight(1f)) {
                                if (hero) {
                                    ConvxTopControl(
                                        videoAvailable = settings.v17ShowVideoSwitch && uiState.isVideoAvailable,
                                        videoActive = uiState.isVideoModeActive,
                                        ink = ink,
                                        onSelectMode = { video -> if (video != uiState.isVideoModeActive) viewModel.toggleVideoMode() },
                                        onClose = onClose,
                                        modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(end = 21.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(13.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        contentAlignment = Alignment.CenterEnd,
                                    ) {
                                        if (page == ConvxPage.QUEUE) {
                                            ConvxQueueList(
                                                items = queueItems,
                                                keys = queueKeys,
                                                currentIndex = currentIndex,
                                                isPlaying = playing,
                                                queueTitle = uiState.queueTitle,
                                                ink = ink,
                                                secondaryInk = secondaryInk,
                                                surface = artworkSurface,
                                                locked = settings.isQueueLocked,
                                                onToggleLock = { settings.isQueueLocked = !settings.isQueueLocked },
                                                onPlay = { viewModel.playQueueEntry(it) },
                                                onRemove = { viewModel.removeQueueEntry(it) },
                                                onMove = { from, to ->
                                                    if (from in queueKeys.indices && to in queueKeys.indices && from != to) {
                                                        val reordered = queueKeys.toMutableList()
                                                        val moved = reordered.removeAt(from)
                                                        reordered.add(to, moved)
                                                        viewModel.reorderQueueEntries(reordered)
                                                    }
                                                },
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            ConvxCoverArt(
                                                artUrl = artUrl,
                                                songId = song.id,
                                                hero = hero,
                                                isPlaying = playing,
                                                settings = settings,
                                                ink = ink,
                                                clip = clip,
                                                videoMode = uiState.isVideoModeActive,
                                                prevUrl = queueItems.getOrNull(currentIndex - 1)?.thumbnail,
                                                nextUrl = nextItem?.thumbnail,
                                                onSwipePrevious = { session?.skipToPrevious() },
                                                onSwipeNext = { session?.skipToNext() },
                                                modifier =
                                                    if (hero) {
                                                        Modifier.fillMaxSize()
                                                    } else {
                                                        Modifier.fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true)
                                                    },
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.width(controlsWidth).fillMaxHeight(),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        ConvxMetaRow(
                                            songId = song.id,
                                            title = song.title,
                                            artist = artistNames,
                                            isLiked = uiState.isLiked,
                                            ink = ink,
                                            secondaryInk = secondaryInk,
                                            onTitleClick = song.albumId?.let { albumId -> { onNavigateToAlbum(albumId) } },
                                            onArtistClick = song.artists.firstOrNull()?.id?.let { artistId -> { onNavigateToArtist(artistId) } },
                                            onToggleLike = { viewModel.toggleLike() },
                                            onOpenMenu = { menuOpen = true },
                                            modifier =
                                                Modifier.fillMaxWidth()
                                                    .padding(horizontal = 12.dp)
                                                    .padding(top = 6.dp, bottom = 8.dp),
                                        )
                                        if (page == ConvxPage.LYRICS) {
                                            Box(Modifier.fillMaxWidth().weight(1f)) {
                                                CompositionLocalProvider(LocalDensity provides baseDensity) {
                                                    LyricsViewWithPosition(
                                                        viewModel = viewModel,
                                                        lyrics = uiState.lyrics,
                                                        songwriters = uiState.lyricsSongwriters,
                                                        agents = uiState.lyricsAgents,
                                                        provider = uiState.lyricsProvider,
                                                        timingOffsetMs = uiState.lyricsOffsetMs,
                                                        onSeek = viewModel::seekToPosition,
                                                        isLoading = uiState.isLyricsLoading,
                                                        textColor = ink,
                                                        isCasting = false,
                                                        modifier = Modifier.fillMaxSize().padding(top = 4.dp),
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            actions(true)
                                        } else {
                                            Column(Modifier.fillMaxWidth()) {
                                                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                                                    ConvxSeekSection(
                                                        position = shownPosition,
                                                        duration = durationMs,
                                                        style = settings.v17SliderStyle,
                                                        activeColor = ink,
                                                        timeColor = timeInk,
                                                        animated = playing,
                                                        enabled = true,
                                                        onScrub = { scrubPosition = it },
                                                        onScrubEnd = {
                                                            val target = scrubPosition
                                                            scrubPosition = null
                                                            if (target != null) {
                                                                viewModel.seekToPosition(target)
                                                                playbackPosition.report(target, isPlaying = uiState.isPlaying)
                                                                playbackPosition.seeks++
                                                            }
                                                        },
                                                        badge = {
                                                            PlaybackQualityLabel(
                                                                song = bitchordSong,
                                                                isLoading = loading,
                                                                modifier = Modifier.padding(horizontal = 8.dp),
                                                            )
                                                        },
                                                    )
                                                    AnimatedVisibility(
                                                        visible = settings.v17ShowUpNext && nextItem != null,
                                                        enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                                                        exit = fadeOut(tween(150)) + shrinkVertically(tween(180)),
                                                    ) {
                                                        nextItem?.let { item ->
                                                            ConvxUpNext(
                                                                item = item,
                                                                ink = ink,
                                                                secondaryInk = secondaryInk,
                                                                surface = artworkSurface,
                                                                onClick = { nextKey?.let(viewModel::playQueueEntry) },
                                                            )
                                                        }
                                                    }
                                                    Spacer(Modifier.height(30.dp))
                                                    ConvxTransport(
                                                        isPlaying = glyphPlaying,
                                                        isLoading = loading,
                                                        canSkipPrevious = currentIndex > 0,
                                                        canSkipNext = uiState.canSkipNext,
                                                        ink = ink,
                                                        onPrevious = { session?.skipToPrevious() },
                                                        onPlayPause = { session?.togglePlayPause() },
                                                        onNext = { session?.skipToNext() },
                                                        modifier = Modifier.fillMaxWidth(),
                                                    )
                                                    if (settings.v17HideVolumeBar) {
                                                        Spacer(Modifier.height(19.dp))
                                                    } else {
                                                        Spacer(Modifier.height(23.dp))
                                                        ConvxVolumeBar(
                                                            volume = deviceVolume,
                                                            hidden = false,
                                                            ink = ink,
                                                            onVolume = { session?.setDeviceVolume(it) },
                                                            modifier = Modifier.fillMaxWidth(),
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.height(8.dp))
                                                actions(page != ConvxPage.QUEUE)
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                        Box(Modifier.fillMaxWidth().weight(1f)) {
                            AnimatedContent(
                                targetState = page,
                                transitionSpec = {
                                    val forward = targetState.ordinal > initialState.ordinal
                                    (
                                        fadeIn(tween(240)) +
                                            scaleIn(
                                                animationSpec = tween(300, easing = FastOutSlowInEasing),
                                                initialScale = 0.96f,
                                            )
                                        ) togetherWith
                                        (
                                            fadeOut(tween(180)) +
                                                scaleOut(tween(220), targetScale = 0.97f)
                                            )
                                },
                                label = "convxPage",
                            ) { current ->
                                when (current) {
                                    ConvxPage.COVER -> {
                                        Column(Modifier.fillMaxSize()) {
                                            ConvxTopControl(
                                                videoAvailable = settings.v17ShowVideoSwitch && uiState.isVideoAvailable,
                                                videoActive = uiState.isVideoModeActive,
                                                ink = ink,
                                                onSelectMode = { video -> if (video != uiState.isVideoModeActive) viewModel.toggleVideoMode() },
                                                onClose = onClose,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                            Box(
                                                modifier =
                                                    if (hero) {
                                                        Modifier.fillMaxWidth().weight(1f)
                                                    } else {
                                                        Modifier.fillMaxWidth().weight(1f)
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                ConvxCoverArt(
                                                    artUrl = artUrl,
                                                    songId = song.id,
                                                    hero = hero,
                                                    isPlaying = playing,
                                                    settings = settings,
                                                    ink = ink,
                                                    clip = clip,
                                                    videoMode = uiState.isVideoModeActive,
                                                    prevUrl = queueItems.getOrNull(currentIndex - 1)?.thumbnail,
                                                    nextUrl = nextItem?.thumbnail,
                                                    onSwipePrevious = { session?.skipToPrevious() },
                                                    onSwipeNext = { session?.skipToNext() },
                                                    modifier =
                                                        if (hero) {
                                                            Modifier.fillMaxSize()
                                                        } else {
                                                            Modifier.fillMaxWidth().padding(horizontal = 32.dp).aspectRatio(1f)
                                                        },
                                                )
                                            }
                                            ConvxMetaRow(
                                                songId = song.id,
                                                title = song.title,
                                                artist = artistNames,
                                                isLiked = uiState.isLiked,
                                                ink = ink,
                                                secondaryInk = secondaryInk,
                                                onTitleClick = song.albumId?.let { albumId -> { onNavigateToAlbum(albumId) } },
                                                onArtistClick = song.artists.firstOrNull()?.id?.let { artistId -> { onNavigateToArtist(artistId) } },
                                                onToggleLike = { viewModel.toggleLike() },
                                                onOpenMenu = { menuOpen = true },
                                                modifier =
                                                    Modifier.fillMaxWidth()
                                                        .padding(horizontal = 32.dp)
                                                        .padding(top = 10.dp, bottom = 4.dp),
                                            )
                                        }
                                    }
                                    ConvxPage.LYRICS -> {
                                        Column(Modifier.fillMaxSize()) {
                                            AnimatedVisibility(
                                                visible = controlsShown,
                                                enter = fadeIn(tween(200)),
                                                exit = fadeOut(tween(160)),
                                            ) {
                                                ConvxAuxHeader(
                                                    artUrl = artUrl,
                                                    songId = song.id,
                                                    title = song.title,
                                                    artist = artistNames,
                                                    isLiked = uiState.isLiked,
                                                    ink = ink,
                                                    secondaryInk = secondaryInk,
                                                    settings = settings,
                                                    onThumbClick = { page = ConvxPage.COVER },
                                                    onToggleLike = { viewModel.toggleLike() },
                                                    onOpenMenu = { lyricsMenuOpen = true },
                                                )
                                            }
                                            LyricsViewWithPosition(
                                                viewModel = viewModel,
                                                lyrics = uiState.lyrics,
                                                songwriters = uiState.lyricsSongwriters,
                                                agents = uiState.lyricsAgents,
                                                provider = uiState.lyricsProvider,
                                                timingOffsetMs = uiState.lyricsOffsetMs,
                                                onSeek = viewModel::seekToPosition,
                                                isLoading = uiState.isLyricsLoading,
                                                textColor = ink,
                                                isCasting = false,
                                                modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 4.dp),
                                            )
                                        }
                                    }
                                    ConvxPage.QUEUE -> {
                                        Column(Modifier.fillMaxSize()) {
                                            ConvxAuxHeader(
                                                artUrl = artUrl,
                                                songId = song.id,
                                                title = song.title,
                                                artist = artistNames,
                                                isLiked = uiState.isLiked,
                                                ink = ink,
                                                secondaryInk = secondaryInk,
                                                settings = settings,
                                                onThumbClick = { page = ConvxPage.COVER },
                                                onToggleLike = { viewModel.toggleLike() },
                                                onOpenMenu = { menuOpen = true },
                                            )
                                            ConvxQueueList(
                                                items = queueItems,
                                                keys = queueKeys,
                                                currentIndex = currentIndex,
                                                isPlaying = playing,
                                                queueTitle = uiState.queueTitle,
                                                ink = ink,
                                                secondaryInk = secondaryInk,
                                                surface = artworkSurface,
                                                locked = settings.isQueueLocked,
                                                onToggleLock = { settings.isQueueLocked = !settings.isQueueLocked },
                                                onPlay = { viewModel.playQueueEntry(it) },
                                                onRemove = { viewModel.removeQueueEntry(it) },
                                                onMove = { from, to ->
                                                    if (from in queueKeys.indices && to in queueKeys.indices && from != to) {
                                                        val reordered = queueKeys.toMutableList()
                                                        val moved = reordered.removeAt(from)
                                                        reordered.add(to, moved)
                                                        viewModel.reorderQueueEntries(reordered)
                                                    }
                                                },
                                                modifier = Modifier.fillMaxWidth().weight(1f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        AnimatedVisibility(
                            visible = controlsShown,
                            enter = fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 4 },
                            exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { it / 4 },
                        ) {
                            Column(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                                Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp)) {
                                    ConvxSeekSection(
                                        position = shownPosition,
                                        duration = durationMs,
                                        style = settings.v17SliderStyle,
                                        activeColor = ink,
                                        timeColor = timeInk,
                                        animated = playing,
                                        enabled = true,
                                        onScrub = { scrubPosition = it },
                                        onScrubEnd = {
                                            val target = scrubPosition
                                            scrubPosition = null
                                            if (target != null) {
                                                viewModel.seekToPosition(target)
                                                playbackPosition.report(target, isPlaying = uiState.isPlaying)
                                                playbackPosition.seeks++
                                            }
                                        },
                                        badge = {
                                            PlaybackQualityLabel(
                                                song = bitchordSong,
                                                isLoading = loading,
                                                modifier = Modifier.padding(horizontal = 8.dp),
                                            )
                                        },
                                    )
                                    AnimatedVisibility(
                                        visible = settings.v17ShowUpNext && nextItem != null,
                                        enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                                        exit = fadeOut(tween(150)) + shrinkVertically(tween(180)),
                                    ) {
                                        nextItem?.let { item ->
                                            ConvxUpNext(
                                                item = item,
                                                ink = ink,
                                                secondaryInk = secondaryInk,
                                                surface = artworkSurface,
                                                onClick = { nextKey?.let(viewModel::playQueueEntry) },
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(30.dp))
                                    ConvxTransport(
                                        isPlaying = glyphPlaying,
                                        isLoading = loading,
                                        canSkipPrevious = currentIndex > 0,
                                        canSkipNext = uiState.canSkipNext,
                                        ink = ink,
                                        onPrevious = { session?.skipToPrevious() },
                                        onPlayPause = { session?.togglePlayPause() },
                                        onNext = { session?.skipToNext() },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    if (settings.v17HideVolumeBar) {
                                        Spacer(Modifier.height(19.dp))
                                    } else {
                                        Spacer(Modifier.height(23.dp))
                                        ConvxVolumeBar(
                                            volume = deviceVolume,
                                            hidden = false,
                                            ink = ink,
                                            onVolume = { session?.setDeviceVolume(it) },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                actions(page != ConvxPage.QUEUE)
                            }
                        }
                        }
                    }
                }
            }
        }
        }
        if (menuOpen) {
            PopupVisibility(visible = menuOpen) {
                platform.PlayerMenu(
                    viewModel = viewModel,
                    onDismiss = { menuOpen = false },
                    onNavigateToAlbum = { albumId ->
                        menuOpen = false
                        onNavigateToAlbum(albumId)
                    },
                    onNavigateToArtist = { artistId ->
                        menuOpen = false
                        onNavigateToArtist(artistId)
                    },
                    onNavigateToListenTogether = {
                        menuOpen = false
                        onNavigateToListenTogether()
                    },
                    onShowSongDetails = {
                        menuOpen = false
                        detailsOpen = true
                    },
                    extraActions = emptyList<PlayerMenuAction>(),
                )
            }
        }
        if (detailsOpen) {
            PopupVisibility(visible = detailsOpen) {
                platform.SongDetailsSheet(viewModel = viewModel, onDismiss = { detailsOpen = false })
            }
        }
        if (lyricsMenuOpen) {
            PopupVisibility(visible = lyricsMenuOpen) {
                platform.LyricsMenu(
                    viewModel = viewModel,
                    onDismiss = { lyricsMenuOpen = false },
                    onShowLyricsOffset = {
                        lyricsMenuOpen = false
                        lyricsOffsetOpen = true
                    },
                )
            }
        }
        if (lyricsOffsetOpen) {
            Dialog(
                onDismissRequest = { lyricsOffsetOpen = false },
                properties = DialogProperties(usePlatformDefaultWidth = false),
            ) {
                Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .background(Color(0xFF141414))
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                    ) {
                        LyricsOffsetEditor(
                            offsetMs = uiState.lyricsOffsetMs,
                            onOffsetChange = { offset -> viewModel.setLyricsOffset(song.id, offset) },
                            onDone = { lyricsOffsetOpen = false },
                            contentColor = Color.White,
                        )
                    }
                }
            }
        }
        if (outputOpen) {
            V17AudioOutputSheet(
                hazeState = playerHaze,
                accountName = null,
                onDismiss = { outputOpen = false },
                onToggleCanvas = { AppSettings.shared.playerCanvasEnabled = !AppSettings.shared.isCanvasEnabled },
                canvasOnCellular = !AppSettings.shared.canvasLoadOnlyWifi,
                onToggleCanvasCellular = { AppSettings.shared.canvasLoadOnlyWifi = !AppSettings.shared.canvasLoadOnlyWifi },
                canvasSettings = { dismiss -> ConvxCanvasSettingsDialog(onDismiss = dismiss) },
            )
        }
    }
}

@Composable
private fun ConvxTopControl(
    videoAvailable: Boolean,
    videoActive: Boolean,
    ink: Color,
    onSelectMode: (Boolean) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.padding(top = 16.dp, bottom = 8.dp), contentAlignment = Alignment.Center) {
        if (videoAvailable) {
            Row(
                Modifier
                    .width(148.dp)
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(ink.copy(alpha = 0.12f))
                    .padding(3.dp),
            ) {
                ConvxModeChip(
                    label = stringResource(Res.string.v17_audio_mode),
                    selected = !videoActive,
                    ink = ink,
                    onClick = { onSelectMode(false) },
                )
                ConvxModeChip(
                    label = stringResource(Res.string.v17_video_mode),
                    selected = videoActive,
                    ink = ink,
                    onClick = { onSelectMode(true) },
                )
            }
        } else {
            Box(
                Modifier
                    .size(width = 54.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(ink.copy(alpha = 0.30f))
                    .clickable(onClick = onClose),
            )
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.ConvxModeChip(
    label: String,
    selected: Boolean,
    ink: Color,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(Modifier.matchParentSize().background(Color.White.copy(alpha = 0.92f), CircleShape))
        }
        Text(
            text = label,
            color = if (selected) Color.Black.copy(alpha = 0.82f) else ink,
            fontSize = 13.sp,
        )
    }
}

@Composable
private fun ConvxCoverArt(
    artUrl: String?,
    songId: String,
    hero: Boolean,
    isPlaying: Boolean,
    settings: AppSettings,
    ink: Color,
    clip: PlayerViewModel.CanvasClip?,
    videoMode: Boolean,
    prevUrl: String?,
    nextUrl: String?,
    onSwipePrevious: () -> Unit,
    onSwipeNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(if (hero) 0.dp else 12.dp)
    val elevation = if (settings.v17ShowThumbnailShadow && !hero) settings.v17ThumbnailShadowElevation.dp else 0.dp
    val surface =
        if (hero) {
            Color.Transparent
        } else {
            convxArtworkSurface(settings.v17PlayerBackgroundStyle, ink)
        }
    val restingScale by
        animateFloatAsState(
            targetValue = if (isPlaying || hero) 1f else 0.729f,
            animationSpec = spring(dampingRatio = if (isPlaying || hero) 0.6f else 0.95f, stiffness = 160f),
            label = "convxPausedScale",
        )
    val swipeEnabled =
        settings.swipeThumbnail &&
            !hero &&
            settings.v17PlayerBackgroundStyle != ConvxPlayerBackgroundStyle.APPLE_MUSIC
    var dragOffset by remember(songId) { mutableFloatStateOf(0f) }
    var widthPx by remember { mutableIntStateOf(0) }
    val dragScope = rememberCoroutineScope()
    var clipReady by remember(clip?.url) { mutableStateOf(false) }
    val clipReveal by animateFloatAsState(if (clipReady) 1f else 0f, tween(800), label = "convxClipReveal")

    Box(modifier.onSizeChanged { widthPx = it.width }) {
        if (swipeEnabled && widthPx > 0 && abs(dragOffset) > 2f) {
            val peekUrl = if (dragOffset > 0f) prevUrl else nextUrl
            if (peekUrl != null) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val dir = if (dragOffset > 0f) -1f else 1f
                            translationX = dir * (widthPx * 0.82f) + dragOffset * 0.55f
                            scaleX = 0.92f
                            scaleY = 0.92f
                            alpha = (abs(dragOffset) / (widthPx * 0.25f)).coerceIn(0f, 1f)
                        }
                        .shadow(4.dp, shape)
                        .clip(shape)
                        .background(surface),
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(peekUrl).size(1200).build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = restingScale
                    scaleY = restingScale
                }
                .graphicsLayer {
                    if (swipeEnabled) {
                        translationX = dragOffset
                        rotationZ = if (widthPx > 0) dragOffset / widthPx * 3.5f else 0f
                    }
                }
                .shadow(elevation, shape)
                .clip(shape)
                .background(surface)
                .then(
                    if (swipeEnabled) {
                        Modifier.pointerInput(songId, settings.swipeSensitivity, widthPx) {
                            if (widthPx <= 0) return@pointerInput
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffset = (dragOffset + dragAmount).coerceIn(-widthPx.toFloat(), widthPx.toFloat())
                                },
                                onDragEnd = {
                                    val off = dragOffset
                                    val sensitivity = (settings.swipeSensitivity / 100f).coerceIn(0.3f, 0.95f)
                                    val threshold = widthPx * (1.05f - sensitivity).coerceIn(0.18f, 0.6f)
                                    val forward = off < 0f
                                    val hasTarget = if (forward) nextUrl != null else prevUrl != null
                                    val commit = abs(off) > threshold && hasTarget
                                    val target = if (commit) (if (forward) -widthPx.toFloat() else widthPx.toFloat()) else 0f
                                    dragScope.launch {
                                        animate(
                                            initialValue = off,
                                            targetValue = target,
                                            animationSpec =
                                                if (commit) {
                                                    tween(180)
                                                } else {
                                                    spring(dampingRatio = 0.8f, stiffness = 320f)
                                                },
                                        ) { value, _ ->
                                            dragOffset = value
                                        }
                                        if (commit) {
                                            if (forward) onSwipeNext() else onSwipePrevious()
                                            dragOffset = 0f
                                        }
                                    }
                                },
                                onDragCancel = {
                                    val off = dragOffset
                                    dragScope.launch {
                                        animate(
                                            initialValue = off,
                                            targetValue = 0f,
                                            animationSpec = spring(dampingRatio = 0.8f, stiffness = 320f),
                                        ) { value, _ ->
                                            dragOffset = value
                                        }
                                    }
                                },
                            )
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            val heroFadeBrush = remember { convxHeroFadeBrush() }
            val heroVideoFrame = remember { mutableIntStateOf(0) }
            Box(
                Modifier
                    .fillMaxSize()
                    .then(
                        if (hero) {
                            Modifier
                                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                .drawWithContent {
                                    drawContent()
                                    drawRect(brush = heroFadeBrush, blendMode = BlendMode.DstIn)
                                }
                                .convxHeroFootBlur { heroVideoFrame.intValue }
                        } else {
                            Modifier
                        },
                    ),
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(artUrl).size(1200).build(),
                    contentDescription = "Cover art",
                    contentScale = if (hero || settings.cropAlbumArt) ContentScale.Crop else ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                if (videoMode) {
                    // The music video takes the artwork's own slot and framing: it fills
                    // the cover box cropped like ContentScale.Crop, and sits inside the same
                    // hero fade/foot-blur layer, so the blur boundary behaves as with artwork.
                    val playerConnection = LocalPlayerConnection.current
                    if (playerConnection != null) {
                        val isConnected by playerConnection.isConnected.collectAsState()
                        MusicVideoSurface(
                            player = if (isConnected) playerConnection.videoPlayer else null,
                            artworkUrl = artUrl,
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 0.dp,
                            fillContainer = true,
                            cropVideoToFill = true,
                            useSurfaceView = false,
                            showControls = false,
                            onFullscreenClick = null,
                            onPiPClick = null,
                        )
                    } else {
                        LocalPlayerPlatform.current.MusicVideoSurface(
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 0.dp,
                            fillContainer = true,
                            showControls = false,
                            useSurfaceView = false,
                            onFullscreenClick = null,
                            onPiPClick = null,
                        )
                    }
                } else if (clip != null) {
                    AnimatedCoverVideo(
                        url = clip.url,
                        modifier = Modifier.fillMaxSize(),
                        headers = clip.resource?.headers.orEmpty(),
                        playbackResource = clip.resource,
                        cacheKey = clip.cacheKey,
                        clips = clip.clips,
                        playing = isPlaying,
                        pictureAlpha = clipReveal,
                        onReadyChanged = { clipReady = it },
                        onError = { clipReady = false },
                        onFrame = if (hero) ({ _ -> heroVideoFrame.intValue++ }) else null,
                    )
                }
            }
        }
    }
}

@Composable
private fun ConvxMetaRow(
    songId: String,
    title: String,
    artist: String,
    isLiked: Boolean,
    ink: Color,
    secondaryInk: Color,
    onTitleClick: (() -> Unit)?,
    onArtistClick: (() -> Unit)?,
    onToggleLike: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = ink,
                fontSize = 17.sp,
                lineHeight = 22.sp,
                letterSpacing = (-0.43).sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (onTitleClick != null) Modifier.clickable(onClick = onTitleClick) else Modifier,
            )
            Text(
                text = artist,
                color = ink.copy(alpha = 0.78f),
                fontSize = 17.sp,
                lineHeight = 22.sp,
                letterSpacing = (-0.43).sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (onArtistClick != null) Modifier.clickable(onClick = onArtistClick) else Modifier,
            )
        }
        ConvxLikeButton(songId = songId, isLiked = isLiked, ink = ink, onToggle = onToggleLike)
        ConvxMoreButton(ink = ink, onOpen = onOpenMenu)
    }
}

@Composable
private fun ConvxAuxHeader(
    artUrl: String?,
    songId: String,
    title: String,
    artist: String,
    isLiked: Boolean,
    ink: Color,
    secondaryInk: Color,
    settings: AppSettings,
    onThumbClick: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(7.dp)
    val elevation = if (settings.v17ShowThumbnailShadow) (settings.v17ThumbnailShadowElevation / 2f).dp else 0.dp
    Row(
        modifier.fillMaxWidth().padding(horizontal = 30.dp).padding(top = 24.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context).data(artUrl).size(240).build(),
            contentDescription = "Cover art",
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .size(60.dp)
                    .shadow(elevation, shape)
                    .clip(shape)
                    .background(convxArtworkSurface(settings.v17PlayerBackgroundStyle, ink))
                    .clickable(onClick = onThumbClick),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = ink,
                fontSize = 17.sp,
                lineHeight = 22.sp,
                letterSpacing = (-0.43).sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = artist,
                color = ink.copy(alpha = 0.78f),
                fontSize = 17.sp,
                lineHeight = 22.sp,
                letterSpacing = (-0.43).sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ConvxLikeButton(songId = songId, isLiked = isLiked, ink = ink, onToggle = onToggleLike)
        ConvxMoreButton(ink = ink, onOpen = onOpenMenu)
    }
}

@Composable
private fun ConvxLikeButton(
    songId: String,
    isLiked: Boolean,
    ink: Color,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onToggle, modifier = modifier.size(40.dp)) {
        Icon(
            painter = painterResource(if (isLiked) R.drawable.convx_favorited else R.drawable.convx_favorite),
            contentDescription = if (isLiked) "Unlike" else "Like",
            tint = ink,
            modifier = Modifier.size(28.dp).likePop(isLiked, songId),
        )
    }
}

@Composable
private fun ConvxMoreButton(
    ink: Color,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onOpen, modifier = modifier.size(40.dp)) {
        Icon(
            painter = painterResource(R.drawable.convx_more),
            contentDescription = "More options",
            tint = ink,
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun Modifier.likePop(isLiked: Boolean, songId: String?): Modifier {
    val scale = remember { Animatable(1f) }
    val alpha = remember { Animatable(1f) }
    var previous by remember(songId) { mutableStateOf(isLiked) }
    LaunchedEffect(isLiked, songId) {
        val changed = previous != isLiked
        previous = isLiked
        if (!changed) return@LaunchedEffect
        launch {
            scale.animateTo(
                1f,
                keyframes {
                    durationMillis = 700
                    0.88f at 0
                    1.08f at 100 using LinearEasing
                    1.56f at 283 using CubicBezierEasing(0.2f, 0.8f, 0.3f, 1f)
                    1.56f at 517 using LinearEasing
                    1f at 700 using FastOutSlowInEasing
                },
            )
        }
        launch {
            alpha.animateTo(
                1f,
                keyframes {
                    durationMillis = 110
                    1f at 0
                    0.08f at 60 using LinearEasing
                    1f at 110 using LinearEasing
                },
            )
        }
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        this.alpha = alpha.value
    }
}

@Composable
private fun ConvxSeekSection(
    position: Long,
    duration: Long,
    style: ConvxSliderStyle,
    activeColor: Color,
    timeColor: Color,
    animated: Boolean,
    enabled: Boolean,
    onScrub: (Long) -> Unit,
    onScrubEnd: () -> Unit,
    badge: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val safeDuration = duration.coerceAtLeast(1L)
    val fraction = (position.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val timeStyle =
        TextStyle(
            fontSize = 10.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.35.sp,
            fontFeatureSettings = "tnum",
        )
    Column(modifier.fillMaxWidth()) {
        ConvxSlider(
            value = fraction,
            onValueChange = { f -> onScrub((f * safeDuration).toLong()) },
            onValueChangeFinished = onScrubEnd,
            enabled = enabled && duration > 0L,
            activeColor = activeColor,
            inactiveColor = activeColor.copy(alpha = 0.30f),
            style = style,
            animated = animated && duration > 0L,
            modifier = Modifier.fillMaxWidth().height(34.dp),
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = formatTime(position), color = timeColor, style = timeStyle)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                badge()
            }
            Text(text = "-" + formatTime((duration - position).coerceAtLeast(0L)), color = timeColor, style = timeStyle)
        }
    }
}

@Composable
private fun ConvxSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    enabled: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    style: ConvxSliderStyle,
    animated: Boolean,
    modifier: Modifier = Modifier,
    restHeight: Dp? = null,
    pressedHeight: Dp? = null,
) {
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(value) }
    val shown = if (dragging) dragValue else value
    var widthPx by remember { mutableIntStateOf(1) }
    val rest =
        restHeight ?: when (style) {
            ConvxSliderStyle.SLIM -> 4.dp
            ConvxSliderStyle.DEFAULT -> 7.dp
            else -> 22.dp
        }
    val pressed =
        pressedHeight ?: when (style) {
            ConvxSliderStyle.SLIM -> 8.dp
            ConvxSliderStyle.DEFAULT -> 12.dp
            else -> 22.dp
        }
    val trackHeight by
        animateDpAsState(
            targetValue = if (dragging) pressed else rest,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
            label = "convxTrackHeight",
        )
    Box(
        modifier
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(enabled, widthPx) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    dragging = true
                    dragValue = (down.position.x / widthPx.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onValueChange(dragValue)
                    down.consume()
                    drag(down.id) { change ->
                        dragValue = (change.position.x / widthPx.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onValueChange(dragValue)
                        change.consume()
                    }
                    dragging = false
                    onValueChangeFinished()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        ConvxSliderTrack(
            fraction = shown.coerceIn(0f, 1f),
            activeColor = activeColor,
            inactiveColor = inactiveColor,
            trackHeight = trackHeight,
            style = style,
            animated = animated,
            modifier = Modifier.fillMaxWidth().height(24.dp),
        )
    }
}

@Composable
private fun rememberWavePhase(): Float {
    val transition = rememberInfiniteTransition(label = "convxWavePhase")
    val phase by
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
            label = "convxWavePhaseValue",
        )
    return phase
}

@Composable
private fun ConvxSliderTrack(
    fraction: Float,
    activeColor: Color,
    inactiveColor: Color,
    trackHeight: Dp,
    style: ConvxSliderStyle,
    animated: Boolean,
    modifier: Modifier = Modifier,
) {
    val animatedStyle = style == ConvxSliderStyle.WAVY || style == ConvxSliderStyle.WAVEFORM
    val phase = if (animatedStyle && animated) rememberWavePhase() else 0f
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cy = h / 2f
        when (style) {
            ConvxSliderStyle.DEFAULT, ConvxSliderStyle.SLIM -> {
                val barH = trackHeight.toPx().coerceAtMost(h)
                val cap = barH / 2f
                val left = cap
                val right = (w - cap).coerceAtLeast(left)
                drawLine(inactiveColor, Offset(left, cy), Offset(right, cy), barH, StrokeCap.Round)
                if (fraction > 0.001f) {
                    drawLine(
                        activeColor,
                        Offset(left, cy),
                        Offset(left + (right - left) * fraction, cy),
                        barH,
                        StrokeCap.Round,
                    )
                }
            }
            ConvxSliderStyle.WAVY -> {
                val amp = 3.dp.toPx()
                val stroke = 3.dp.toPx()
                val wavelength = 28.dp.toPx()
                val path = Path()
                val step = 3f
                var x = 0f
                var first = true
                while (x <= w) {
                    val y = cy + amp * sin(((x / wavelength) * 2f * Math.PI).toFloat() + phase)
                    if (first) {
                        path.moveTo(x, y)
                        first = false
                    } else {
                        path.lineTo(x, y)
                    }
                    x += step
                }
                drawPath(path, inactiveColor, style = Stroke(width = stroke, cap = StrokeCap.Round))
                clipRect(right = w * fraction) {
                    drawPath(path, activeColor, style = Stroke(width = stroke, cap = StrokeCap.Round))
                }
            }
            ConvxSliderStyle.WAVEFORM -> {
                val barCount = 56
                val gap = 2.dp.toPx()
                val barWidth = ((w - gap * (barCount - 1)) / barCount).coerceAtLeast(1.5f)
                for (i in 0 until barCount) {
                    val seed = i * 0.37f + phase * 0.5f
                    val amp = 0.25f + 0.75f * abs(sin(seed * 5.1f) * cos(seed * 2.3f + 0.7f))
                    val barHeight = (h * amp).coerceAtLeast(3.dp.toPx())
                    val left = i * (barWidth + gap)
                    val active = left + barWidth / 2f <= w * fraction
                    drawRoundRect(
                        color = if (active) activeColor else inactiveColor,
                        topLeft = Offset(left, cy - barHeight / 2f),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ConvxTransport(
    isPlaying: Boolean,
    isLoading: Boolean,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    ink: Color,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.widthIn(max = 302.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val previousInteraction = remember { MutableInteractionSource() }
        IconButton(
            onClick = { if (canSkipPrevious) onPrevious() },
            enabled = canSkipPrevious,
            interactionSource = previousInteraction,
            modifier =
                Modifier
                    .size(61.dp)
                    .transportPressDisc(previousInteraction, ink.copy(alpha = 0.16f))
                    .graphicsLayer { alpha = if (canSkipPrevious) 1f else 0.4f },
        ) {
            Icon(
                painter = painterResource(R.drawable.convx_rewind),
                contentDescription = "Previous",
                tint = ink,
                modifier = Modifier.size(44.dp).skipGlyphPress(previousInteraction, direction = -1f),
            )
        }
        Spacer(Modifier.weight(1f))
        val playInteraction = remember { MutableInteractionSource() }
        IconButton(
            onClick = onPlayPause,
            interactionSource = playInteraction,
            modifier =
                Modifier
                    .size(72.dp)
                    .transportPressDisc(playInteraction, ink.copy(alpha = 0.16f)),
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = ink, strokeWidth = 3.dp, modifier = Modifier.size(38.dp))
            } else {
                AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = {
                        (
                            scaleIn(
                                animationSpec = spring(dampingRatio = 0.75f, stiffness = 500f),
                                initialScale = 0.2f,
                            ) + fadeIn(tween(120))
                        ) togetherWith
                            (
                                scaleOut(tween(100, easing = FastOutSlowInEasing), targetScale = 0.2f) +
                                    fadeOut(tween(90))
                            ) using SizeTransform(clip = false)
                    },
                    contentKey = { it },
                    label = "convxPlayPauseGlyph",
                    modifier = Modifier.playGlyphPress(playInteraction),
                ) { playing ->
                    Icon(
                        painter = painterResource(if (playing) R.drawable.convx_pause else R.drawable.convx_play),
                        contentDescription = if (playing) "Pause" else "Play",
                        tint = ink,
                        modifier = Modifier.size(44.dp),
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        val nextInteraction = remember { MutableInteractionSource() }
        IconButton(
            onClick = { if (canSkipNext) onNext() },
            enabled = canSkipNext,
            interactionSource = nextInteraction,
            modifier =
                Modifier
                    .size(61.dp)
                    .transportPressDisc(nextInteraction, ink.copy(alpha = 0.16f))
                    .graphicsLayer { alpha = if (canSkipNext) 1f else 0.4f },
        ) {
            Icon(
                painter = painterResource(R.drawable.convx_fforward),
                contentDescription = "Next",
                tint = ink,
                modifier = Modifier.size(44.dp).skipGlyphPress(nextInteraction, direction = 1f),
            )
        }
    }
}

/** Shows a translucent disc while pressed, then fades it after release. */
@Composable
private fun Modifier.transportPressDisc(
    interactionSource: MutableInteractionSource,
    color: Color,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val disc by
        animateFloatAsState(
            targetValue = if (pressed) 1f else 0f,
            animationSpec = if (pressed) tween(60) else spring(dampingRatio = 1f, stiffness = 260f),
            label = "convxTransportDisc",
        )
    return drawBehind {
        if (disc > 0f) {
            drawCircle(
                color = color,
                radius = size.minDimension / 2f * (0.85f + 0.15f * disc),
                alpha = disc,
            )
        }
    }
}

/** Play/pause glyph under the finger: shrinks toward 0.2x while held, then springs back. */
@Composable
private fun Modifier.playGlyphPress(interactionSource: MutableInteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            targetValue = if (pressed) 0.2f else 1f,
            animationSpec =
                if (pressed) {
                    tween(220, easing = FastOutSlowInEasing)
                } else {
                    spring(dampingRatio = 0.6f, stiffness = 420f)
                },
            label = "convxPlayGlyphPress",
        )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Skip glyph: dips slightly under the finger and nudges in the skip direction on release. */
@Composable
private fun Modifier.skipGlyphPress(interactionSource: MutableInteractionSource, direction: Float): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            targetValue = if (pressed) 0.88f else 1f,
            animationSpec = spring(dampingRatio = 1f, stiffness = 900f),
            label = "convxSkipGlyphScale",
        )
    val nudge = remember { Animatable(0f) }
    var wasPressed by remember { mutableStateOf(false) }
    LaunchedEffect(pressed) {
        if (wasPressed && !pressed) {
            nudge.animateTo(
                0f,
                keyframes {
                    durationMillis = 340
                    0f at 0
                    1f at 130 using FastOutSlowInEasing
                    0f at 340 using FastOutSlowInEasing
                },
            )
        }
        wasPressed = pressed
    }
    val nudgePx = with(LocalDensity.current) { 8.dp.toPx() }
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
        translationX = nudge.value * nudgePx * direction
    }
}

@Composable
private fun ConvxVolumeBar(
    volume: Float,
    hidden: Boolean,
    ink: Color,
    onVolume: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .graphicsLayer { alpha = if (hidden) 0f else 1f }
            .then(if (hidden) Modifier.clearAndSetSemantics {} else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ConvxQuietVolumeGlyph(level = volume, tint = ink)
        Spacer(Modifier.width(8.dp))
        ConvxSlider(
            value = volume.coerceIn(0f, 1f),
            onValueChange = { if (!hidden) onVolume(it) },
            onValueChangeFinished = {},
            enabled = !hidden,
            activeColor = ink.copy(alpha = 0.7f),
            inactiveColor = ink.copy(alpha = 0.15f),
            style = ConvxSliderStyle.DEFAULT,
            animated = false,
            restHeight = 10.dp,
            pressedHeight = 14.dp,
            modifier = Modifier.weight(1f).height(30.dp),
        )
        Spacer(Modifier.width(8.dp))
        ConvxVolumeGlyph(level = volume, tint = ink)
    }
}

/** Quiet end of the volume slider: a plain speaker, struck through while muted. */
@Composable
private fun ConvxQuietVolumeGlyph(level: Float, tint: Color) {
    val muted = level <= 0.01f
    Box(Modifier.width(20.dp).height(20.dp), contentAlignment = Alignment.CenterStart) {
        if (muted) {
            Icon(
                painter = painterResource(R.drawable.convx_volume),
                contentDescription = "Muted",
                tint = tint,
                modifier = Modifier.size(13.dp),
            )
            Canvas(Modifier.fillMaxSize()) {
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.14f, size.height * 0.18f),
                    end = Offset(size.width * 0.66f, size.height * 0.82f),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        } else {
            Icon(
                painter = painterResource(R.drawable.convx_volume),
                contentDescription = "Quiet",
                tint = tint,
                modifier = Modifier.size(12.dp),
            )
        }
    }
}

/** Loud end of the volume slider: the waves light up as the volume rises. */
@Composable
private fun ConvxVolumeGlyph(level: Float, tint: Color) {
    val clamped = level.coerceIn(0f, 1f)
    Box(Modifier.width(20.dp).height(20.dp), contentAlignment = Alignment.CenterStart) {
        Icon(
            painter = painterResource(R.drawable.convx_volume),
            contentDescription = "Volume",
            tint = tint,
            modifier = Modifier.size(15.dp),
        )
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width * 0.54f
            val cy = size.height / 2f
            for (index in 0 until 3) {
                val wave = ((clamped * 3f) - index).coerceIn(0f, 1f)
                if (wave <= 0.02f) continue
                val radius = (index + 1) * size.width * 0.135f
                drawArc(
                    color = tint.copy(alpha = wave),
                    startAngle = -55f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(cx - radius, cy - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
    }
}

@Composable
private fun ConvxUpNext(
    item: PlayerViewModel.QueueItemUiModel,
    ink: Color,
    secondaryInk: Color,
    surface: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 32.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context).data(item.thumbnail).size(120).build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(6.dp)).background(surface),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.v17_up_next).uppercase(),
                color = ink.copy(alpha = 0.6f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
            )
            Text(
                text = item.title,
                color = ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.artists,
                color = secondaryInk,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ConvxQueueList(
    items: List<PlayerViewModel.QueueItemUiModel>,
    keys: List<Long>,
    currentIndex: Int,
    isPlaying: Boolean,
    queueTitle: String?,
    ink: Color,
    secondaryInk: Color,
    surface: Color,
    locked: Boolean,
    onToggleLock: () -> Unit,
    onPlay: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onMove: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(Res.string.v17_queue_empty),
                color = secondaryInk,
                fontSize = 15.sp,
            )
        }
        return
    }
    val context = LocalContext.current
    LazyColumn(modifier, contentPadding = PaddingValues(top = 2.dp, bottom = 16.dp)) {
        item(key = "queue_header") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 30.dp).padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    if (!queueTitle.isNullOrBlank()) {
                        Text(
                            text = stringResource(Res.string.v17_playing_from, queueTitle),
                            color = ink.copy(alpha = 0.62f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(onClick = onToggleLock, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = if (locked) "Unlock queue" else "Lock queue",
                        tint = ink,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        itemsIndexed(
            items = items,
            key = { index, item -> keys.getOrNull(index) ?: "convx_queue_${item.id}_$index" },
        ) { index, item ->
            val key = keys.getOrNull(index)
            val isActive = index == currentIndex
            val activeIndexState = rememberUpdatedState(index)
            val latestKeys = rememberUpdatedState(keys)
            val latestOnMove = rememberUpdatedState(onMove)
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(if (isActive) ink.copy(alpha = 0.08f) else Color.Transparent)
                    .clickable(enabled = key != null) { key?.let(onPlay) }
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(surface),
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(item.thumbnail).size(160).build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        color = ink,
                        fontSize = 15.sp,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = item.artists,
                        color = secondaryInk,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isActive) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = if (isPlaying) "Playing" else "Paused",
                        tint = ink,
                        modifier = Modifier.size(18.dp),
                    )
                }
                item.duration?.takeIf { it > 0L }?.let {
                    Text(
                        text = formatTime(it),
                        color = secondaryInk,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                IconButton(onClick = { key?.let(onRemove) }, enabled = key != null, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove from queue",
                        tint = secondaryInk,
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (!locked && key != null && keys.size > 1) {
                    Box(
                        Modifier
                            .size(32.dp)
                            .pointerInput(key) {
                                var accumulated = 0f
                                val threshold = 52.dp.toPx()
                                detectDragGestures(
                                    onDragStart = { accumulated = 0f },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        accumulated += dragAmount.y
                                        val idx = activeIndexState.value
                                        val last = latestKeys.value.lastIndex
                                        if (accumulated > threshold && idx < last) {
                                            accumulated = 0f
                                            latestOnMove.value(idx, idx + 1)
                                        } else if (accumulated < -threshold && idx > 0) {
                                            accumulated = 0f
                                            latestOnMove.value(idx, idx - 1)
                                        }
                                    },
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragHandle,
                            contentDescription = "Reorder",
                            tint = secondaryInk,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}
