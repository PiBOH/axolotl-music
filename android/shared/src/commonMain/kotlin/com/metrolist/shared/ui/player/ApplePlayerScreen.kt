@file:OptIn(ExperimentalMaterial3Api::class)

package com.metrolist.shared.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.more
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.v17_devices
import com.metrolist.shared.generated.resources.v17_playing_from
import com.metrolist.shared.generated.resources.v17_this_phone
import com.metrolist.shared.api.lyrics.LyricsUtils
import com.metrolist.shared.generated.resources.volume
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.playback.LocalPlayerSession
import com.metrolist.shared.ui.components.lyrics.rememberCaptionLyricsPositionState
import com.metrolist.shared.ui.components.PlayerMenuAction
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.settings.AppleSliderStyle
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.navigation.NavigationBackHandler
import com.metrolist.shared.viewmodels.PlayerViewModel
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Axolotl Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * The alternate player, drawn from the layout this project measured on a
 * reference player and then rebuilt here in our own composables.
 *
 * The sleeve is the screen: it is crisp in the upper half and, below it, the
 * same sleeve under a frosted glass whose blur grows from just above the title
 * to its maximum just above the inline lyric line, so the artwork dissolves
 * into its own colour. Every control sits in one bottom-anchored column — a
 * one-line title with the star and the overflow disc beside it, the artist,
 * the inline lyric line, a 7 dp scrubber with both times, the filled and
 * lightly rounded transport glyphs, a 7 dp volume bar with a round knob that is
 * the phone's own media stream, and the utility row: the output device in the
 * middle, the only white one, with its name under it, the lyrics and the queue
 * grey at its sides. Nothing is a card: the text and the bars share the
 * reference's 32 dp margin, and the two discs overhang it so the pair ends
 * 10 dp from the edge, the way the reference draws them.
 *
 * The three modes replace that column, they do not stack on it: the lyrics open
 * as a page with a compact artwork row on top, and the queue opens as the shared
 * QueueScreen, which already carries its own header, selection, reorder and
 * shuffle / repeat / AutoPlay bar. The queue itself is not redrawn on this
 * reference yet. All three drive the same session, so there is no second
 * playback.
 *
 * A downward drag clamps at the top, follows the finger and lets go past 80 dp
 * or a fast flick; under that it springs back.
 */
@Composable
fun ApplePlayerScreen(
    viewModel: PlayerViewModel,
    onClose: () -> Unit,
    onNavigateToAlbum: (String) -> Unit,
    onNavigateToArtist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val session = LocalPlayerSession.current
    val platform = LocalPlayerPlatform.current
    val position by session?.currentPosition?.collectAsState() ?: remember { mutableStateOf(0L) }
    val duration by session?.duration?.collectAsState() ?: remember { mutableStateOf(0L) }
    val isPlaying by session?.isPlaying?.collectAsState() ?: remember { mutableStateOf(false) }
    val isLoading by session?.isPlaybackLoading?.collectAsState() ?: remember { mutableStateOf(false) }
    val song = uiState.currentSong
    // The inline lyric line is part of this screen, so the words are fetched
    // here instead of waiting for the lyrics page to be opened.
    LaunchedEffect(song?.id) {
        song?.let { viewModel.loadLyrics(it) }
    }
    val accent = MaterialTheme.colorScheme.primary
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    NavigationBackHandler(enabled = uiState.isLyricsExpanded) { viewModel.setLyricsExpanded(false) }

    var menuOpen by remember { mutableStateOf(false) }
    var devicesOpen by remember { mutableStateOf(false) }
    var output by remember { mutableStateOf<String?>(null) }
    // The real route the phone plays through, so the bottom row is not a label
    // that says the same thing whatever is connected.
    val deviceOutputName = session?.audioOutputName
    val deviceOutput by deviceOutputName?.collectAsState() ?: remember { mutableStateOf<String?>(null) }

    val mode =
        when {
            uiState.isQueueVisible -> V17Mode.Queue
            uiState.isLyricsExpanded -> V17Mode.Lyrics
            else -> V17Mode.Player
        }

    // The entry grows the sleeve into place once, then the player is still.
    var entry by remember { mutableFloatStateOf(AppleV17.EntryScale) }
    LaunchedEffect(Unit) {
        animate(AppleV17.EntryScale, 1f, animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f)) { value, _ ->
            entry = value
        }
    }
    var drag by remember { mutableFloatStateOf(0f) }
    var heightPx by remember { mutableIntStateOf(1) }
    val dismissThresholdPx = with(density) { AppleV17.DismissThreshold.toPx() }
    val dimmed = !isPlaying || isLoading

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .onSizeChanged { heightPx = it.height }
                .background(Color.Black)
                .graphicsLayer {
                    translationY = drag
                    val progress = entry
                    scaleX = progress
                    scaleY = progress
                    alpha = ((1f - drag / heightPx * 0.5f)).coerceIn(0.4f, 1f)
                }.pointerInput(mode) {
                    if (mode != V17Mode.Player) return@pointerInput
                    val tracker = VelocityTracker()
                    detectVerticalDragGestures(
                        onDragStart = { tracker.resetTracking() },
                        onDragCancel = {
                            scope.launch {
                                animate(drag, 0f, animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f)) { v, _ ->
                                    drag = v
                                }
                            }
                        },
                        onDragEnd = {
                            val velocity = tracker.calculateVelocity().y
                            scope.launch {
                                if (drag > dismissThresholdPx || velocity > AppleV17.DismissVelocity) {
                                    animate(
                                        drag,
                                        heightPx.toFloat(),
                                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                                    ) { v, _ -> drag = v }
                                    drag = 0f
                                    onClose()
                                } else {
                                    animate(drag, 0f, animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f)) { v, _ ->
                                        drag = v
                                    }
                                }
                            }
                        },
                        onVerticalDrag = { change, delta ->
                            tracker.addPosition(change.uptimeMillis, change.position)
                            change.consume()
                            drag = (drag + delta).coerceAtLeast(0f)
                        },
                    )
                },
    ) {
        // The colour under everything is the track's own, so a missing cover
        // still reads as the song.
        Box(Modifier.fillMaxSize().background(uiState.dominantColor))
        song?.thumbnail?.let { V17Backdrop(it) }

        AnimatedContent(
            targetState = mode,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
            label = "v17Mode",
            modifier = Modifier.fillMaxSize(),
        ) { current ->
            when (current) {
                V17Mode.Queue ->
                    QueueScreen(
                        onClose = { viewModel.setQueueVisible(false) },
                        onNavigateToAlbum = onNavigateToAlbum,
                        onNavigateToArtist = onNavigateToArtist,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize(),
                    )

                V17Mode.Lyrics ->
                    V17Lyrics(
                        viewModel = viewModel,
                        title = song?.title.orEmpty(),
                        artist = song?.artists?.joinToString(", ") { it.name }.orEmpty(),
                        artwork = song?.thumbnail,
                        onClose = { viewModel.setLyricsExpanded(false) },
                        onMore = { menuOpen = true },
                        modifier = Modifier.fillMaxSize(),
                    )

                V17Mode.Player ->
                    Column(Modifier.fillMaxSize().statusBarsPadding()) {
                        val queueTitle = uiState.queueTitle
                        if (!queueTitle.isNullOrBlank()) {
                            Text(
                                text = stringResource(Res.string.v17_playing_from, queueTitle),
                                color = Color.White.copy(alpha = 0.62f),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .padding(top = 16.dp, start = AppleV17.Margin, end = AppleV17.Margin),
                                textAlign = TextAlign.Center,
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        V17Controls(
                            viewModel = viewModel,
                            title = song?.title.orEmpty(),
                            artist = song?.artists?.joinToString(", ") { it.name }.orEmpty(),
                            artistId = song?.artists?.firstOrNull()?.id,
                            songId = song?.id,
                            position = position,
                            duration = duration,
                            isPlaying = isPlaying,
                            isLoading = isLoading,
                            isLiked = uiState.isLiked,
                            accent = accent,
                            output = output ?: deviceOutput?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.v17_this_phone),
                            dimmed = dimmed,
                            onLike = viewModel::toggleLike,
                            onMore = { menuOpen = true },
                            onLyrics = { viewModel.setLyricsExpanded(!uiState.isLyricsExpanded) },
                            onDevices = { devicesOpen = true },
                            onQueue = { viewModel.setQueueVisible(!uiState.isQueueVisible) },
                            onSeek = { fraction -> session?.seekTo((fraction * duration).toLong()) },
                            onNavigateToArtist = onNavigateToArtist,
                        )
                    }
            }
        }
    }

    if (menuOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { menuOpen = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            platform.PlayerMenu(
                viewModel = viewModel,
                onDismiss = { menuOpen = false },
                onNavigateToAlbum = onNavigateToAlbum,
                onNavigateToArtist = onNavigateToArtist,
                onNavigateToListenTogether = {},
                onShowSongDetails = {},
                extraActions = emptyList<PlayerMenuAction>(),
            )
        }
    }

    if (devicesOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val devices = session?.castDevices?.collectAsState()?.value.orEmpty()
        ModalBottomSheet(
            onDismissRequest = { devicesOpen = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
                Text(
                    text = stringResource(Res.string.v17_devices),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                V17OutputRow(
                    label = stringResource(Res.string.v17_this_phone),
                    selected = output == null,
                    onClick = {
                        session?.disconnectCast()
                        output = null
                        devicesOpen = false
                    },
                )
                devices.forEach { device ->
                    V17OutputRow(
                        label = device.name,
                        selected = output == device.name,
                        onClick = {
                            session?.castTo(device)
                            output = device.name
                            devicesOpen = false
                        },
                    )
                }
            }
        }
        LaunchedEffect(Unit) { session?.startCastDiscovery() }
    }
}

/** The measured stack: every control in one bottom-anchored column. */
@Composable
private fun V17Controls(
    viewModel: PlayerViewModel,
    title: String,
    artist: String,
    artistId: String?,
    songId: String?,
    position: Long,
    duration: Long,
    isPlaying: Boolean,
    isLoading: Boolean,
    isLiked: Boolean,
    accent: Color,
    output: String,
    dimmed: Boolean,
    onLike: () -> Unit,
    onMore: () -> Unit,
    onLyrics: () -> Unit,
    onDevices: () -> Unit,
    onQueue: () -> Unit,
    onSeek: (Float) -> Unit,
    onNavigateToArtist: (String) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    val session = LocalPlayerSession.current
    val deviceVolume = session?.deviceVolume
    val volume by (deviceVolume ?: session?.volume)?.collectAsState() ?: remember { mutableFloatStateOf(1f) }
    val bufferedPosition by session?.bufferedPosition?.collectAsState() ?: remember { mutableLongStateOf(0L) }
    // The v17 player's own seek style: the measured slim line, with or without
    // the buffered run shaded behind the part already played.
    val bufferedRun =
        if (duration > 0L && Settings.shared.applePlayerSliderStyle == AppleSliderStyle.SLIM_BUFFERED) {
            (bufferedPosition.toFloat() / duration).coerceIn(0f, 1f)
        } else {
            0f
        }
    var preview by remember { mutableStateOf<Float?>(null) }
    val live = if (duration > 0L) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val fraction = preview ?: live

    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = AppleV17.Margin, vertical = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            // The two discs touch and end 10 dp from the edge, not on the
            // text margin, so the pair overhangs it as the reference draws it.
            Row(
                modifier = Modifier.offset(x = AppleV17.DiscOverhang),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                V17Circle(
                    description = stringResource(Res.string.action_like),
                    onClick = onLike,
                ) {
                    Icon(
                        imageVector = if (isLiked) MetrolistIcons.Default.Star else MetrolistIcons.Outlined.Star,
                        contentDescription = null,
                        tint = if (isLiked) accent else Color.White,
                        modifier = Modifier.size(AppleV17.StarGlyph),
                    )
                }
                V17Circle(
                    description = stringResource(Res.string.more),
                    onClick = onMore,
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Default.MoreVert,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(AppleV17.DotsGlyph),
                    )
                }
            }
        }

        if (artist.isNotBlank()) {
            Spacer(Modifier.height(AppleV17.ArtistGap))
            Text(
                text = artist,
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier =
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { artistId?.let(onNavigateToArtist) },
                    ),
            )
        }

        Spacer(Modifier.height(AppleV17.LyricGap))
        V17InlineLyrics(
            viewModel = viewModel,
            lyrics = uiState.lyrics,
            songId = songId,
            timingOffsetMs = uiState.lyricsOffsetMs,
            isPlaying = isPlaying,
            isBuffering = isLoading,
            onOpen = onLyrics,
        )

        Spacer(Modifier.height(AppleV17.ScrubberGap))
        V17Scrubber(
            fraction = fraction,
            bufferedFraction = bufferedRun,
            accent = accent,
            enabled = duration > 0L,
            onScrub = { preview = it },
            onCommit = {
                preview?.let(onSeek)
                preview = null
            },
        )
        Spacer(Modifier.height(AppleV17.TimesGap))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime((fraction * duration).toLong()), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            Text("-" + formatTime((duration * (1f - fraction)).toLong()), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }

        Spacer(Modifier.height(AppleV17.TransportGap))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = AppleV17.TransportInset),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            V17TransportButton(
                box = AppleV17.SideBox,
                description = stringResource(Res.string.previous),
                onClick = { session?.skipToPrevious() },
            ) {
                V17DoubleArrow(mirrored = true)
            }
            V17TransportButton(
                box = AppleV17.PlayBox,
                description = stringResource(if (isPlaying) Res.string.pause else Res.string.play),
                onClick = { session?.togglePlayPause() },
            ) {
                if (isLoading) {
                    V17Spinner()
                } else {
                    Icon(
                        imageVector = if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(AppleV17.PlayGlyph),
                    )
                }
            }
            V17TransportButton(
                box = AppleV17.SideBox,
                description = stringResource(Res.string.next),
                onClick = { session?.skipToNext() },
            ) {
                V17DoubleArrow(mirrored = false)
            }
        }

        Spacer(Modifier.height(AppleV17.VolumeGap))
        Row(
            modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = if (dimmed) 0.45f else 1f },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MetrolistIcons.AutoMirrored.Filled.VolumeDown,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(8.dp))
            V17VolumeBar(
                value = volume,
                accent = accent,
                onChange = { level ->
                    if (deviceVolume != null) session?.setDeviceVolume(level) else session?.setVolume(level)
                },
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = MetrolistIcons.AutoMirrored.Filled.VolumeUp,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(16.dp),
            )
        }

        Spacer(Modifier.height(AppleV17.ActionsGap))
        // The reference's utility row: the output device is the item in the
        // middle and the only white one, its name under it; the lyrics and the
        // queue are grey at its sides. No pill, no second icon, nothing below.
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = AppleV17.ActionInset),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            V17UtilityItem(
                description = stringResource(Res.string.lyrics),
                onClick = onLyrics,
            ) {
                Icon(
                    imageVector = MetrolistIcons.Default.Lyrics,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = AppleV17.UtilityIdle),
                    modifier = Modifier.size(AppleV17.ActionGlyph),
                )
            }
            V17UtilityItem(
                description = stringResource(Res.string.v17_devices),
                label = output,
                onClick = onDevices,
            ) {
                Icon(
                    imageVector = MetrolistIcons.Default.Devices,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(AppleV17.ActionGlyph),
                )
            }
            V17UtilityItem(
                description = stringResource(Res.string.queue),
                onClick = onQueue,
            ) {
                Icon(
                    imageVector = MetrolistIcons.AutoMirrored.Filled.QueueMusic,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = AppleV17.UtilityIdle),
                    modifier = Modifier.size(AppleV17.ActionGlyph),
                )
            }
        }
    }
}

/**
 * The inline lyric line: the words being sung, in the reference's single slot,
 * faded on a change and tapped to open the full lyrics page. The slot keeps its
 * height when a track has no timed words, so the column never jumps.
 */
@Composable
private fun V17InlineLyrics(
    viewModel: PlayerViewModel,
    lyrics: List<LyricsEntry>,
    songId: String?,
    timingOffsetMs: Int,
    isPlaying: Boolean,
    isBuffering: Boolean,
    onOpen: () -> Unit,
) {
    val timed = remember(lyrics) { LyricsUtils.hasPlaybackTiming(lyrics) }
    if (!timed) {
        Spacer(Modifier.height(AppleV17.LyricLine))
        return
    }
    val positionState =
        rememberCaptionLyricsPositionState(
            lyrics = lyrics,
            isPlaying = isPlaying,
            songId = songId,
            timingOffsetMs = timingOffsetMs,
            isCasting = false,
            currentPositionFlow = viewModel.currentPosition,
            positionReader = viewModel::currentPositionMs,
            enabled = LocalPlayerPositionActive.current,
            isBuffering = isBuffering,
            finalLineDurationMs = LyricsUtils.FINAL_DYNAMIC_LINE_DURATION_MS,
            playbackSpeed = viewModel.playbackSpeed.collectAsState().value,
        )
    val sung = remember(lyrics) { lyrics.filter { !it.isBackground && it.text.isNotBlank() } }
    val line by remember(lyrics, sung, positionState) {
        derivedStateOf(structuralEqualityPolicy()) {
            val index = LyricsUtils.findCurrentLineIndex(lyrics, positionState.value)
            val current = lyrics.getOrNull(index)?.takeIf { !it.isBackground && it.text.isNotBlank() }
            // Before the first line the slot shows the words that are about to start.
            current ?: if (index < 0) sung.firstOrNull() else null
        }
    }
    AnimatedContent(
        targetState = line?.text,
        transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(220)) },
        contentAlignment = Alignment.CenterStart,
        label = "v17InlineLyric",
        modifier =
            Modifier
                .fillMaxWidth()
                .height(AppleV17.LyricLine)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onOpen,
                ),
    ) { text ->
        Text(
            text = text.orEmpty(),
            color = Color.White.copy(alpha = 0.62f),
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * The measured backdrop: the sleeve crisp in the upper half, then the same
 * sleeve under a frosted glass whose blur grows from just above the title to
 * its maximum just above the inline lyric line, and stays there to the bottom.
 */
@Composable
private fun V17Backdrop(url: String) {
    Box(Modifier.fillMaxSize()) {
        // The blurred sleeve is the colour the glass sits on.
        AsyncImage(
            url = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().blur(AppleV17.WashBlur).graphicsLayer { alpha = 0.94f },
        )
        V17GlassBand(url = url, blur = AppleV17.GlassFirst, from = 0.38f, to = 0.48f)
        V17GlassBand(url = url, blur = AppleV17.GlassLast, from = 0.44f, to = 0.54f)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.40f),
                    0.42f to Color.Black.copy(alpha = 0.32f),
                    0.72f to Color.Black.copy(alpha = 0.38f),
                    1f to Color.Black.copy(alpha = 0.56f),
                ),
            ),
        )
        // The crisp sleeve, its lower edge dissolving into the glass.
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.42f)
                    .align(Alignment.TopCenter)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush =
                                Brush.verticalGradient(
                                    0f to Color.Black,
                                    0.55f to Color.Black,
                                    1f to Color.Transparent,
                                ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
        ) {
            AsyncImage(
                url = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** One slice of the frosted glass: the sleeve at [blur], held from [to] down. */
@Composable
private fun V17GlassBand(
    url: String,
    blur: Dp,
    from: Float,
    to: Float,
) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush =
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                from to Color.Transparent,
                                to to Color.Black,
                                1f to Color.Black,
                            ),
                        blendMode = BlendMode.DstIn,
                    )
                },
    ) {
        AsyncImage(
            url = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().blur(blur),
        )
    }
}

/** The lyrics page: a compact artwork row, then the lyrics themselves. */
@Composable
private fun V17Lyrics(
    viewModel: PlayerViewModel,
    title: String,
    artist: String,
    artwork: String?,
    onClose: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    Column(modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = AppleV17.Margin, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            V17Action(
                description = stringResource(Res.string.close),
                active = false,
                enabled = true,
                onClick = onClose,
            ) {
                Icon(
                    imageVector = MetrolistIcons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }
            if (artwork != null) {
                AsyncImage(
                    url = artwork,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(22.dp).clip(RoundedCornerShape(4.dp)),
                )
                Spacer(Modifier.width(10.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = artist,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            V17Circle(description = stringResource(Res.string.more), onClick = onMore) {
                Icon(
                    imageVector = MetrolistIcons.Default.MoreVert,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp),
                )
            }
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
            textColor = Color.White,
            isCasting = false,
            isBuffering = false,
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
    }
}

@Composable
private fun V17Circle(
    description: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, tween(120), label = "v17Circle")
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(AppleV17.CircleButton)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.clip(CircleShape)
                .background(Color.White.copy(alpha = AppleV17.DiscFill))
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .semanticsDescription(description),
    ) {
        content()
    }
}

/** One item of the utility row: a 48 dp disc and, for the device, its name. */
@Composable
private fun V17UtilityItem(
    description: String,
    onClick: () -> Unit,
    label: String? = null,
    content: @Composable () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            Modifier
                .widthIn(min = AppleV17.ActionBox, max = 112.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                ).semanticsDescription(description),
    ) {
        Box(modifier = Modifier.size(AppleV17.ActionBox), contentAlignment = Alignment.Center) {
            content()
        }
        if (label != null) {
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun V17TransportButton(
    box: androidx.compose.ui.unit.Dp,
    description: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.88f else 1f, tween(120), label = "v17Transport")
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(box)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.clip(CircleShape)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .semanticsDescription(description),
    ) {
        content()
    }
}

/**
 * The transport arrow: two filled triangles with rounded corners that touch at
 * their tips, at the reference's own 47 × 26 dp. The Material glyph leaves a
 * gap between its halves that the reference does not draw.
 */
@Composable
private fun V17DoubleArrow(mirrored: Boolean) {
    Canvas(
        modifier =
            Modifier
                .size(AppleV17.ArrowWidth, AppleV17.ArrowHeight)
                .graphicsLayer { scaleX = if (mirrored) -1f else 1f },
    ) {
        val triangle = size.width / 2f
        val radius = size.height * 0.14f
        drawPath(arrowTriangle(0f, triangle, size.height, radius), Color.White)
        drawPath(arrowTriangle(triangle, triangle, size.height, radius), Color.White)
    }
}

private fun arrowTriangle(
    left: Float,
    width: Float,
    height: Float,
    radius: Float,
): Path {
    val ax = left
    val ay = 0f
    val bx = left
    val by = height
    val cx = left + width
    val cy = height / 2f
    fun unit(
        dx: Float,
        dy: Float,
    ): Offset {
        val length = sqrt(dx * dx + dy * dy)
        return Offset(dx / length, dy / length)
    }

    val aToB = unit(bx - ax, by - ay)
    val aToC = unit(cx - ax, cy - ay)
    val bToA = unit(ax - bx, ay - by)
    val bToC = unit(cx - bx, cy - by)
    val cToA = unit(ax - cx, ay - cy)
    val cToB = unit(bx - cx, by - cy)
    return Path().apply {
        moveTo(ax + aToB.x * radius, ay + aToB.y * radius)
        quadraticBezierTo(ax, ay, ax + aToC.x * radius, ay + aToC.y * radius)
        lineTo(cx + cToA.x * radius, cy + cToA.y * radius)
        quadraticBezierTo(cx, cy, cx + cToB.x * radius, cy + cToB.y * radius)
        lineTo(bx + bToC.x * radius, by + bToC.y * radius)
        quadraticBezierTo(bx, by, bx + bToA.x * radius, by + bToA.y * radius)
        close()
    }
}

@Composable
private fun V17Action(
    description: String,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.88f else 1f, tween(120), label = "v17Action")
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(AppleV17.ActionBox)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = if (enabled || active) 1f else 0.4f
                }.clip(CircleShape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick,
                ).semanticsDescription(description),
    ) {
        content()
    }
}

@Composable
private fun V17OutputRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (selected) {
            Icon(
                imageVector = MetrolistIcons.Default.Devices,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** The volume bar: accent fill over an accent track, dragged and tapped. */
@Composable
private fun V17VolumeBar(
    value: Float,
    accent: Color,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var widthPx by remember { mutableIntStateOf(1) }
    val knobPx = with(LocalDensity.current) { AppleV17.VolumeKnob.toPx() }
    val corner = RoundedCornerShape(AppleV17.VolumeHeight / 2)
    val fraction = value.coerceIn(0f, 1f)
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier =
            modifier
                .height(16.dp)
                .onSizeChanged { widthPx = it.width }
                .pointerInput(widthPx) {
                    detectTapGestures { offset -> onChange((offset.x / widthPx).coerceIn(0f, 1f)) }
                }.pointerInput(widthPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset -> onChange((offset.x / widthPx).coerceIn(0f, 1f)) },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            onChange((change.position.x / widthPx).coerceIn(0f, 1f))
                        },
                    )
                },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(AppleV17.VolumeHeight)
                .clip(corner)
                .background(accent.copy(alpha = 0.38f)),
        )
        Box(
            Modifier
                .fillMaxWidth(fraction)
                .height(AppleV17.VolumeHeight)
                .clip(corner)
                .background(accent),
        )
        // The reference's own round knob, centred on the 7 dp bar and kept
        // inside its ends, so a full or an empty bar still draws a whole disc.
        val knobLeft = (widthPx * fraction - knobPx / 2f).coerceIn(0f, (widthPx - knobPx).coerceAtLeast(0f))
        Box(
            Modifier
                .offset { IntOffset(knobLeft.roundToInt(), 0) }
                .size(AppleV17.VolumeKnob)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

@Composable
private fun V17Scrubber(
    fraction: Float,
    bufferedFraction: Float,
    accent: Color,
    enabled: Boolean,
    onScrub: (Float) -> Unit,
    onCommit: () -> Unit,
) {
    var widthPx by remember { mutableIntStateOf(1) }
    val corner = RoundedCornerShape(AppleV17.ScrubberHeight / 2)
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier =
            Modifier
                .fillMaxWidth()
                .height(28.dp)
                .onSizeChanged { widthPx = it.width }
                .pointerInput(enabled, widthPx) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        onScrub((offset.x / widthPx).coerceIn(0f, 1f))
                        onCommit()
                    }
                }.pointerInput(enabled, widthPx) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset -> onScrub((offset.x / widthPx).coerceIn(0f, 1f)) },
                        onDragEnd = { onCommit() },
                        onDragCancel = { onCommit() },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            onScrub((change.position.x / widthPx).coerceIn(0f, 1f))
                        },
                    )
                },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(AppleV17.ScrubberHeight)
                .clip(corner)
                .background(accent.copy(alpha = 0.38f)),
        )
        if (bufferedFraction > fraction) {
            Box(
                Modifier
                    .fillMaxWidth(bufferedFraction.coerceIn(0f, 1f))
                    .height(AppleV17.ScrubberHeight)
                    .clip(corner)
                    .background(Color.White.copy(alpha = 0.32f)),
            )
        }
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(AppleV17.ScrubberHeight)
                .clip(corner)
                .background(accent),
        )
    }
}

@Composable
private fun V17Spinner() {
    androidx.compose.material3.CircularProgressIndicator(
        color = Color.White,
        strokeWidth = 2.dp,
        modifier = Modifier.size(34.dp),
    )
}

private fun Modifier.semanticsDescription(description: String): Modifier =
    this.semantics { contentDescription = description }

private fun formatTime(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val total = ms / 1000
    val minutes = total / 60
    val seconds = total % 60
    return "$minutes:" + seconds.toString().padStart(2, '0')
}

private enum class V17Mode { Player, Lyrics, Queue }

/** The measured tokens, in one place. */
private object AppleV17 {
    val Margin = 32.dp
    val ArtistGap = 10.dp
    val LyricGap = 33.dp
    val LyricLine = 22.dp
    val ScrubberGap = 3.dp
    val TimesGap = 6.dp
    val TransportGap = 8.dp
    val VolumeGap = 32.dp
    val ActionsGap = 10.dp
    // The transport sits 92 dp between centres, so its arrow boxes start 61 dp
    // in and the play disc, centred, lands at 180; the utility row starts at
    // 53 so its glyphs sit at 77 / 180 / 283.
    val TransportInset = 61.dp
    val ActionInset = 53.dp
    val SideBox = 53.dp
    val PlayBox = 74.dp
    val ArrowWidth = 41.dp
    val ArrowHeight = 27.dp
    // The glyph's own ink is 42 % of its box, so 74 dp draws the reference's
    // 31 x 38 dp play mark instead of the 36.5 dp an 88 dp box drew.
    val PlayGlyph = 74.dp
    val WashBlur = 18.dp
    val GlassFirst = 40.dp
    val GlassLast = 80.dp
    val ScrubberHeight = 7.dp
    val VolumeHeight = 7.dp
    val VolumeKnob = 13.dp
    val ActionBox = 48.dp
    val ActionGlyph = 24.dp
    val UtilityIdle = 0.58f
    val CircleButton = 50.dp
    val DiscFill = 0.10f
    // The discs overhang the 32 dp margin so the pair ends 10 dp from the edge.
    val DiscOverhang = 22.dp
    val StarGlyph = 19.dp
    val DotsGlyph = 16.dp
    val DismissThreshold = 80.dp
    const val DismissVelocity = 1200f
    const val EntryScale = 0.86f
}
