@file:OptIn(ExperimentalMaterial3Api::class)

package com.metrolist.shared.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.metrolist.shared.generated.resources.repeat
import com.metrolist.shared.generated.resources.shuffle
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
import com.metrolist.shared.ui.components.PopupVisibility
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.settings.AppleSliderStyle
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.icons.V17AppleGlyphs
import com.metrolist.shared.ui.navigation.NavigationBackHandler
import com.metrolist.shared.viewmodels.PlayerViewModel
import kotlin.math.abs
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
 * as a page with a compact artwork row on top, and the queue is its own screen
 * (V17Queue), drawn on BitChord's model at the measurements read off the
 * reference. All three drive the same session, so there is no second playback.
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
    onNavigateToListenTogether: () -> Unit = {},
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
    var songDetailsOpen by remember { mutableStateOf(false) }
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
                    Box(Modifier.fillMaxSize()) {
                        // The queue and the lyrics are read, not looked at: over the
                        // clear sleeve they get the same dark ground BitChord puts
                        // behind its own pages, so a white title is a title.
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = AppleV17.PageScrim)))
                        V17Queue(
                            viewModel = viewModel,
                            onClose = { viewModel.setQueueVisible(false) },
                            onNavigateToAlbum = onNavigateToAlbum,
                            onNavigateToArtist = onNavigateToArtist,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                V17Mode.Lyrics ->
                    Box(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = AppleV17.PageScrim)))
                        V17Lyrics(
                            viewModel = viewModel,
                            title = song?.title.orEmpty(),
                            artist = song?.artists?.joinToString(", ") { it.name }.orEmpty(),
                            artwork = song?.thumbnail,
                            onClose = { viewModel.setLyricsExpanded(false) },
                            onMore = { menuOpen = true },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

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
        PopupVisibility(visible = menuOpen) {
            platform.PlayerMenu(
                viewModel = viewModel,
                onDismiss = { menuOpen = false },
                onNavigateToAlbum = onNavigateToAlbum,
                onNavigateToArtist = onNavigateToArtist,
                onNavigateToListenTogether = onNavigateToListenTogether,
                onShowSongDetails = {
                    menuOpen = false
                    songDetailsOpen = true
                },
                extraActions = emptyList<PlayerMenuAction>(),
            )
        }
    }

    if (songDetailsOpen) {
        PopupVisibility(visible = songDetailsOpen) {
            platform.SongDetailsSheet(viewModel = viewModel, onDismiss = { songDetailsOpen = false })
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
    // The route the sound takes, so the mark can be the phone, a jack or a
    // radio rather than the same pair of headphones every time.
    val deviceKindFlow = session?.audioOutputKind
    val deviceKind by deviceKindFlow?.collectAsState() ?: remember { mutableStateOf<String?>(null) }
    // The session's own buffered share, not the raw Media3 position: it already
    // counts a stored song as fully buffered, so a downloaded track shows the
    // whole band instead of nothing.
    val bufferedProgress by session?.bufferedProgress?.collectAsState() ?: remember { mutableFloatStateOf(0f) }
    // The v17 player's own seek style: the measured slim line, with or without
    // the buffered run shaded behind the part already played.
    val bufferedRun =
        if (duration > 0L && Settings.shared.applePlayerSliderStyle == AppleSliderStyle.SLIM_BUFFERED) {
            bufferedProgress.coerceIn(0f, 1f)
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
            .padding(horizontal = AppleV17.Margin, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // The reference keeps the title and the artist as one compact
            // pair, and the two discs are centred on the pair, not on the title
            // line alone: a long title ellipsises in its own column and never
            // pushes the discs.
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    // An explicit line height keeps the pair compact: the ink
                    // sits on the line instead of floating in its default leading.
                    lineHeight = 26.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (artist.isNotBlank()) {
                    Spacer(Modifier.height(AppleV17.ArtistGap))
                    Text(
                        text = artist,
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 15.sp,
                        lineHeight = 17.sp,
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
            }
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
        // Convx keeps what has played and what is left at the ends and the
        // stream's own quality in a small pill between them, under the scrubber.
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime((fraction * duration).toLong()), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                Text("-" + formatTime((duration * (1f - fraction)).toLong()), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            }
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
                V17EndArrow(leading = true)
            }
            V17TransportButton(
                box = AppleV17.PlayBox,
                description = stringResource(if (isPlaying) Res.string.pause else Res.string.play),
                onClick = { session?.togglePlayPause() },
            ) {
                if (isLoading) {
                    V17Spinner()
                } else {
                    // The transport's own beat: the glyph that comes in grows
                    // into place while the one that leaves shrinks out of it,
                    // the way the reference's play button changes.
                    AnimatedContent(
                        targetState = isPlaying,
                        transitionSpec = {
                            (
                                scaleIn(
                                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
                                    initialScale = 0.62f,
                                ) + fadeIn(tween(90))
                                ).togetherWith(
                                scaleOut(
                                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
                                    targetScale = 0.62f,
                                ) + fadeOut(tween(90)),
                            )
                        },
                        label = "v17PlayGlyph",
                    ) { playing ->
                        Icon(
                            imageVector = if (playing) V17AppleGlyphs.Pause else V17AppleGlyphs.Play,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(AppleV17.PlayMark),
                        )
                    }
                }
            }
            V17TransportButton(
                box = AppleV17.SideBox,
                description = stringResource(Res.string.next),
                onClick = { session?.skipToNext() },
            ) {
                V17EndArrow(leading = false)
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
                modifier = Modifier.size(AppleV17.SpeakerGlyph),
            )
            Spacer(Modifier.width(8.dp))
            V17VolumeBar(
                value = volume,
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
                modifier = Modifier.size(AppleV17.SpeakerGlyph),
            )
        }

        Spacer(Modifier.height(AppleV17.ActionsGap))
        // BitChord's action row: the lyrics glyph, a capsule and the queue
        // glyph. The two glyphs part as the capsule grows a segment while the
        // queue is up, and the capsule carries where the sound is going at rest
        // and the playback modes once the queue is open, because that is when
        // they are what you are about to reach for.
        V17ActionRow(
            lyricsOpen = uiState.isLyricsExpanded,
            queueOpen = uiState.isQueueVisible,
            output = output,
            deviceKind = deviceKind,
            onLyrics = onLyrics,
            onQueue = onQueue,
            onDevices = onDevices,
        )
    }
}

/**
 * BitChord's lyrics panel, at its own measurements: the lines are set at 30 sp
 * extra bold on a 38 sp line, the ones already sung and the ones still to come
 * sit back from the line being read — alpha and a little blur, both growing
 * with the distance — and the row at the playhead is the only one at full
 * brightness. The list keeps that row in the middle by padding half a viewport
 * above and below it, which is how the reference centres its focus without
 * measuring a single row, and tapping any line seeks to it.
 */
@Composable
private fun V17LyricsPanel(
    lyrics: List<LyricsEntry>,
    positionMs: Long,
    isLoading: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (lyrics.isEmpty()) {
        Box(modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.TopCenter) {
            Text(
                text = "…",
                color = Color.White.copy(alpha = if (isLoading) 0.55f else 0.4f),
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        return
    }
    val listState = rememberLazyListState()
    val activeIndex = remember(lyrics, positionMs) { lyrics.indexOfLast { it.time <= positionMs } }
    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) listState.animateScrollToItem(activeIndex)
    }
    BoxWithConstraints(modifier) {
        val half = maxHeight / 2
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = half, bottom = half, start = AppleV17.LyricsMargin, end = AppleV17.LyricsMargin),
        ) {
            itemsIndexed(items = lyrics, key = { index, line -> "${index}-${line.time}" }) { index, line ->
                val step = if (activeIndex < 0) 5 else abs(index - activeIndex).coerceAtMost(5)
                val alpha by animateFloatAsState(
                    targetValue = AppleV17.LyricFalloffAlpha[step],
                    tween(400),
                    label = "v17LyricAlpha",
                )
                val lineBlur by animateDpAsState(
                    targetValue = AppleV17.LyricFalloffBlur[step],
                    tween(400),
                    label = "v17LyricBlur",
                )
                Text(
                    text = line.text.ifBlank { " " },
                    color = Color.White.copy(alpha = alpha),
                    fontSize = 30.sp,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Start,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .blur(lineBlur)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSeek(line.time) },
                            ).padding(vertical = AppleV17.LyricRowGap),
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
        // BitChord's inline line: the words sit where the title does, with only
        // a chevron after them saying the whole page is one tap away.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = text.orEmpty(),
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = V17AppleGlyphs.Chevron,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

/**
 * vivi music's Apple Music background, copied layer for layer.
 *
 * The song's sleeve is drawn twice. Under everything it lies at full bleed,
 * blurred hard, and it is only colour. Over it a clear copy fills the top
 * share of the screen and is then masked by a vertical gradient — black down
 * to 75 %, then a soft 40 %, then nothing — so the artwork dissolves into its
 * own blur instead of ending on a line. A light gradient over the whole frame
 * keeps white text legible all the way down.
 */
@Composable
private fun V17Backdrop(url: String) {
    Box(Modifier.fillMaxSize()) {
        AsyncImage(
            url = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = AppleV17.BackdropZoom
                        scaleY = AppleV17.BackdropZoom
                    }.blur(AppleV17.BackdropBlur),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(AppleV17.ClearArtworkShare)
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush =
                                Brush.verticalGradient(
                                    colorStops =
                                        arrayOf(
                                            0.00f to Color.Black,
                                            0.75f to Color.Black,
                                            0.92f to Color.Black.copy(alpha = 0.4f),
                                            1.00f to Color.Transparent,
                                        ),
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
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.26f),
                    0.55f to Color.Black.copy(alpha = 0.40f),
                    1f to Color.Black.copy(alpha = 0.66f),
                ),
            ),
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
    val session = LocalPlayerSession.current
    val positionFlow = session?.currentPosition
    val positionMs by positionFlow?.collectAsState() ?: remember { mutableLongStateOf(0L) }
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
                    modifier = Modifier.size(AppleV17.LyricsArtwork).clip(RoundedCornerShape(6.dp)),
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
        V17LyricsPanel(
            lyrics = uiState.lyrics,
            positionMs = positionMs,
            isLoading = uiState.isLyricsLoading,
            onSeek = viewModel::seekToPosition,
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
    active: Boolean = false,
    content: @Composable () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            Modifier
                .widthIn(min = AppleV17.ActionBox, max = 112.dp)
                .clip(RoundedCornerShape(AppleV17.UtilityRadius))
                // BitChord marks the open page with a filled rounded square behind
                // its glyph; the closed ones stay bare on the sleeve.
                .background(Color.White.copy(alpha = if (active) AppleV17.UtilityActive else 0f))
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
 * The output mark follows the route the sound takes, the way the reference's
 * does: the phone for this device, a headset for a headset or a pair of buds, a
 * speaker for a speaker, and the cast mark for anything else.
 */
@Composable
private fun V17OutputGlyph(
    label: String,
    kind: String?,
    thisPhone: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val name = label.lowercase()
    // The route the platform reports is the truth; the name is only read when
    // there is no platform to ask, which is the desktop's case.
    val glyph =
        when (kind) {
            "speaker" -> V17AppleGlyphs.PhoneAndroid
            "bluetooth" -> V17AppleGlyphs.Bluetooth
            "wired",
            "usb",
            -> MetrolistIcons.Filled.Headphones
            else ->
                when {
                    label == thisPhone -> V17AppleGlyphs.PhoneAndroid
                    listOf("bluetooth", "airpod", "buds", "earbud").any { it in name } -> V17AppleGlyphs.Bluetooth
                    listOf("headphone", "headset", "cuffie", "auricolari").any { it in name } ->
                        MetrolistIcons.Filled.Headphones
                    listOf("speaker", "hifi", "hi-fi", "soundbar", "cassa", " tv").any { it in name } ->
                        MetrolistIcons.AutoMirrored.Filled.VolumeUp
                    // BitChord draws the headset for the output, and so does this
                    // player: the reference's own mark for "where the sound leaves".
                    else -> MetrolistIcons.Filled.Headphones
                }
        }
    Icon(imageVector = glyph, contentDescription = null, tint = tint, modifier = modifier)
}

/**
 * Convx's skip mark, copied at its own size: two filled triangles with soft
 * corners at 39.5 x 22.5 dp, the second starting before the first ends so the
 * two overlap, and nothing else — the reference draws no bar behind them. The
 * same drawing is mirrored for the previous track, so the pair can never drift
 * apart.
 */
@Composable
private fun V17EndArrow(leading: Boolean) {
    Canvas(
        modifier =
            Modifier
                .size(AppleV17.ArrowWidth, AppleV17.ArrowHeight)
                .graphicsLayer { scaleX = if (leading) -1f else 1f },
    ) {
        // BitChord's own rounding: its skip paths are filled and stroked at 60
        // of a 960 viewport, so the corners come out at about 6% of the mark's
        // height — slight, not soft.
        val radius = size.height * 0.059f
        val overlap = size.width * 0.055f
        val triangle = (size.width + overlap) / 2f
        drawPath(arrowTriangle(0f, triangle, size.height, radius), Color.White)
        drawPath(arrowTriangle(triangle - overlap, triangle, size.height, radius), Color.White)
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

/**
 * The volume bar as BitChord draws it: a thin white run, 10 dp where it is
 * filled and 6 dp for the rest, with no knob, dragged and tapped. It is the
 * media stream, so the hardware keys move the same run.
 */
@Composable
private fun V17VolumeBar(
    value: Float,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var widthPx by remember { mutableIntStateOf(1) }
    val corner = RoundedCornerShape(AppleV17.VolumeActive / 2)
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
                .height(AppleV17.VolumeIdle)
                .clip(RoundedCornerShape(AppleV17.VolumeIdle / 2))
                .background(Color.White.copy(alpha = 0.20f)),
        )
        if (fraction > 0f) {
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .height(AppleV17.VolumeActive)
                    .clip(corner)
                    .background(Color.White),
            )
        }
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
                    .background(Color.White.copy(alpha = 0.55f)),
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
    // Title and artist are one compact pair, as the reference draws them: 24 sp
    // bold over 15 sp, a few dp apart, and the pair sits as low as the inline
    // lyric slot allows.
    val ArtistGap = 1.dp
    val LyricGap = 4.dp
    val LyricLine = 22.dp
    val ScrubberGap = 3.dp
    val TimesGap = 6.dp
    val TransportGap = 8.dp
    val VolumeGap = 32.dp
    val ActionsGap = 10.dp
    // Both insets are measured from the screen edge and applied inside the
    // 32 dp margin, so they are 29.5 and 21 dp: the transport lands at 88 / 180
    // / 272 (92 dp between centres) and the utility glyphs at 77 / 180 / 283.
    // Reading them from the edge instead squeezed the row and cost 20 dp.
    val TransportInset = 29.5.dp
    val ActionInset = 21.dp
    val SideBox = 53.dp
    val PlayBox = 74.dp
    // Convx's transport, measured: the skip mark is 39.5 x 22.5 dp and the
    // play/pause fills a 36 dp box (two 12 dp bars 6.5 dp apart).
    val ArrowWidth = 39.5.dp
    val ArrowHeight = 22.5.dp
    // vivi's backdrop: the sleeve at full bleed, zoomed a fifth past the frame
    // so the blur has no edges, and blurred hard enough to read as colour.
    val BackdropBlur = 44.dp
    const val BackdropZoom = 1.22f
    /** How much of the screen the clear sleeve fills before it dissolves. */
    const val ClearArtworkShare = 0.65f

    /** The ground the queue and the lyrics are read on. */
    const val PageScrim = 0.86f
    val PlayMark = 36.dp

    val ScrubberHeight = 7.dp
    // BitChord's thin slider: a 6 dp idle track and a 10 dp filled run, no knob.
    val VolumeIdle = 6.dp
    val VolumeActive = 10.dp
    // BitChord's own action bar: a 44 dp target, a 26 dp glyph, white at 75 %
    // idle and 100 % active over a 20 % disc.
    val ActionBox = 44.dp
    val ActionGlyph = 26.dp
    // BitChord's capsule: 44 dp tall, 64 dp a segment, the segments joined by a
    // hairline rather than a gap so they read as one control.
    val CapsuleWidth = 64.dp
    // BitChord's own marks: its box is 24 dp, drawn at 27 dp for the lyrics and
    // 24 dp for the queue so their ink lands on the reference's 23 x 22 and
    // 21 x 19 dp; its speaker marks are 20 dp.
    val LyricsGlyph = 26.dp
    val QueueGlyph = 26.dp
    val SpeakerGlyph = 20.dp
    val UtilityIdle = 0.75f
    val UtilityRadius = 22.dp
    const val UtilityActive = 0.20f
    // BitChord's disc: 34 dp at an 18 % white fill, not the 50 dp the reference
    // measured; the pair still ends 10 dp from the edge.
    val CircleButton = 34.dp
    val DiscFill = 0.18f
    val DiscOverhang = 12.dp
    // BitChord's lyrics page leads with the sleeve at 40 dp beside the song.
    val LyricsArtwork = 40.dp
    // BitChord's lyrics panel: a 30 sp line on a 38 sp box, a 10 dp row gap and
    // the falloff its phone layout carries for the five rows either side.
    val LyricsMargin = 32.dp
    val LyricRowGap = 10.dp
    val LyricFalloffAlpha = floatArrayOf(1f, 0.74f, 0.6f, 0.48f, 0.4f, 0.34f)
    val LyricFalloffBlur = arrayOf(0.dp, 1.dp, 1.dp, 1.7.dp, 2.4.dp, 2.4.dp)
    val StarGlyph = 16.dp
    val DotsGlyph = 13.dp
    val DismissThreshold = 80.dp
    const val DismissVelocity = 1200f
    const val EntryScale = 0.86f
}

/**
 * BitChord's action row, at its own metrics: a 44 dp glyph at each end, a
 * capsule of 64 dp segments between them, and the pair of glyphs sliding out
 * as the capsule gains a segment. The capsule answers where the sound is going
 * at rest and how the queue is played while the queue is up, which is the one
 * swap the reference makes here.
 */
@Composable
private fun V17ActionRow(
    lyricsOpen: Boolean,
    queueOpen: Boolean,
    output: String,
    deviceKind: String?,
    onLyrics: () -> Unit,
    onQueue: () -> Unit,
    onDevices: () -> Unit,
) {
    // The capsule keeps the output: this app's queue is a page of its own, so
    // the playback modes sit with the running order they act on rather than in
    // a capsule the queue page would cover.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Sized for the wider capsule in both states, so the two glyphs hold
        // still as it swaps and only part as it grows.
        val edgeInset =
            ((maxWidth - AppleV17.ActionBox * 2 - AppleV17.CapsuleWidth * 2) / 4).coerceAtLeast(0.dp)
        val compactInset =
            ((maxWidth - AppleV17.ActionBox * 2 - AppleV17.CapsuleWidth) / 4).coerceAtLeast(0.dp)
        val closeIn = compactInset - edgeInset
        val compactness by
            animateFloatAsState(
                targetValue = if (queueOpen) 0f else 1f,
                animationSpec = tween(220),
                label = "v17ActionCompact",
            )
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = edgeInset),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset((closeIn.toPx() * compactness).roundToInt(), 0) },
            ) {
                V17ActionGlyph(
                    description = stringResource(if (lyricsOpen) Res.string.close else Res.string.lyrics),
                    active = lyricsOpen,
                    onClick = onLyrics,
                ) {
                    Icon(
                        imageVector = V17AppleGlyphs.LyricsQuote,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = if (lyricsOpen) 1f else AppleV17.UtilityIdle),
                        modifier = Modifier.size(AppleV17.LyricsGlyph),
                    )
                }
            }
            V17Capsule {
                V17CapsuleSegment(
                    description = stringResource(Res.string.v17_devices),
                    onClick = onDevices,
                ) {
                    V17OutputGlyph(
                        label = output,
                        kind = deviceKind,
                        thisPhone = stringResource(Res.string.v17_this_phone),
                        tint = Color.White.copy(alpha = AppleV17.UtilityIdle),
                        modifier = Modifier.size(AppleV17.ActionGlyph),
                    )
                }
            }
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .offset { IntOffset(-(closeIn.toPx() * compactness).roundToInt(), 0) },
            ) {
                V17ActionGlyph(
                    description = stringResource(Res.string.queue),
                    active = queueOpen,
                    onClick = onQueue,
                ) {
                    Icon(
                        imageVector = V17AppleGlyphs.Queue,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = if (queueOpen) 1f else AppleV17.UtilityIdle),
                        modifier = Modifier.size(AppleV17.QueueGlyph),
                    )
                }
            }
        }
    }
}

@Composable
private fun V17ActionGlyph(
    description: String,
    active: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(AppleV17.ActionBox)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (active) AppleV17.UtilityActive else 0f))
                .clickable(onClick = onClick)
                .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun V17Capsule(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier =
            Modifier
                .height(AppleV17.ActionBox)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f)),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun V17CapsuleDivider() {
    Box(Modifier.width(1.dp).fillMaxHeight().background(Color.White.copy(alpha = 0.20f)))
}

@Composable
private fun V17CapsuleSegment(
    description: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .width(AppleV17.CapsuleWidth)
                .fillMaxHeight()
                .clickable(onClick = onClick)
                .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
