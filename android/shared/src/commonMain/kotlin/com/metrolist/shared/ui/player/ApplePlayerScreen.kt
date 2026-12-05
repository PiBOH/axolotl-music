/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.height as layoutHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.metrolist.shared.ui.glass.ContinuousCornerShape
import com.metrolist.shared.ui.glass.SquirclePillShape
import com.metrolist.shared.ui.glass.IosMenuPopover
import com.metrolist.shared.ui.glass.IosMenuRow
import com.metrolist.shared.ui.glass.IosMenuSeparator
import com.metrolist.shared.ui.glass.liquidGlass
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.album
import com.metrolist.shared.generated.resources.artist
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.more
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.repeat
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.generated.resources.up_next
import com.metrolist.shared.playback.LocalPlayerSession
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.viewmodels.PlayerViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

// Measured on the reference: a 44 dp drag springs back, a 91 dp drag closes.
private val AppleDismissThreshold = 80.dp
private val AppleDismissVelocity = 1200f

/**
 * The alternate full player, in the Apple Music 17 shape: the artwork runs edge
 * to edge behind the status bar, the queue line sits over it, and the controls
 * live on the blurred field below — a one-line title with its overflow circle,
 * the artist, one lyric line, a thin scrubber with both times, a bare-glyph
 * transport row, a volume bar and an accent-tinted utility row.
 *
 * It enters with the artwork growing into place, follows a downward drag and
 * lets go past a threshold, or springs back under it, and the queue opens as a
 * list inside the player with a compact copy of the artwork row on top, which
 * is the shape the reference uses.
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
    val position by session?.currentPosition?.collectAsState() ?: remember { mutableStateOf(0L) }
    val duration by session?.duration?.collectAsState() ?: remember { mutableStateOf(0L) }
    val volume by session?.volume?.collectAsState() ?: remember { mutableStateOf(1f) }
    val song = uiState.currentSong
    val dominant = uiState.dominantColor
    var menuExpanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { AppleDismissThreshold.toPx() }
    val offset = remember { Animatable(0f) }
    val entry = remember { Animatable(0f) }
    LaunchedEffect(Unit) { entry.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 380f)) }

    BoxWithConstraints(modifier = modifier.fillMaxSize().background(Color.Black)) {
        val screenHeightPx = with(density) { maxHeight.toPx() }
        val artworkHeight = maxHeight * 0.52f
        val queueVisible = uiState.isQueueVisible
        if (song?.thumbnail != null) {
            AsyncImage(
                url = song.thumbnail,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.22f },
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            dominant.copy(alpha = 0.55f),
                            Color.Black.copy(alpha = 0.96f),
                            Color.Black,
                        ),
                    ),
                ),
        )
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val drag = offset.value.takeIf { it.isFinite() } ?: 0f
                    translationY = drag.coerceIn(0f, screenHeightPx)
                    alpha = (1f - (drag.coerceIn(0f, screenHeightPx) / screenHeightPx) * 0.6f).coerceIn(0.4f, 1f)
                },
        ) {
            Column(Modifier.fillMaxSize()) {
                if (queueVisible) {
                    AppleDragHandle()
                    CompactArtworkRow(
                        title = song?.title.orEmpty(),
                        artists = song?.artists?.joinToString(", ") { it.name }.orEmpty(),
                        thumbnail = song?.thumbnail,
                        onOpenMenu = { menuExpanded = true },
                        onDrag = { delta ->
                            scope.launch { offset.snapTo((offset.value + delta).coerceAtLeast(0f)) }
                        },
                        onDragStopped = { velocity ->
                            if (offset.value > dismissThresholdPx || velocity > AppleDismissVelocity) {
                                scope.launch {
                                    offset.animateTo(screenHeightPx, tween(200))
                                    onClose()
                                }
                            } else {
                                scope.launch {
                                    offset.animateTo(
                                        0f,
                                        spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow,
                                        ),
                                    )
                                }
                            }
                        },
                    )
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(top = 10.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(Res.string.queue),
                            color = Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = uiState.queueItems.size.toString(),
                            color = Color.White.copy(alpha = 0.62f),
                            fontSize = 15.sp,
                        )
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 8.dp),
                    ) {
                        items(uiState.queueItems, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AsyncImage(
                                    url = item.thumbnail,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(52.dp).clip(ContinuousCornerShape(8.dp)),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = item.artists,
                                        color = Color.White.copy(alpha = 0.62f),
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(artworkHeight)
                            .graphicsLayer {
                                val scale = 0.82f + 0.18f * entry.value
                                scaleX = scale
                                scaleY = scale
                                translationY = (1f - entry.value) * 120f
                            },
                    ) {
                        AsyncImage(
                            url = song?.thumbnail,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Black.copy(alpha = 0.30f),
                                        0.40f to Color.Transparent,
                                        0.66f to Color.Black.copy(alpha = 0.30f),
                                    ),
                                ),
                        )
                        // Soft hand-off into the black body: the cover melts into
                        // the sheet instead of ending on a straight edge.
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(160.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f), Color.Black),
                                    ),
                                ),
                        )
                        Box(
                            Modifier
                                .fillMaxSize()
                                .draggable(
                                    orientation = Orientation.Vertical,
                                    state =
                                        rememberDraggableState { delta ->
                                            scope.launch { offset.snapTo((offset.value + delta).coerceAtLeast(0f)) }
                                        },
                                    onDragStopped = { velocity ->
                                        if (offset.value > dismissThresholdPx || velocity > AppleDismissVelocity) {
                                            scope.launch {
                                                offset.animateTo(screenHeightPx, tween(200))
                                                onClose()
                                            }
                                        } else {
                                            scope.launch {
                                                offset.animateTo(
                                                    0f,
                                                    spring(
                                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                                        stiffness = Spring.StiffnessMediumLow,
                                                    ),
                                                )
                                            }
                                        }
                                    },
                                ),
                        )
                    }
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp)
                                .graphicsLayer {
                                    alpha = entry.value
                                    translationY = (1f - entry.value) * 26f
                                },
                    ) {
                        Spacer(Modifier.height(14.dp))
                        TitleRow(
                            title = song?.title.orEmpty(),
                            artists = song?.artists?.joinToString(", ") { it.name }.orEmpty(),
                            artistId = song?.artists?.firstOrNull()?.id,
                            menuExpanded = menuExpanded,
                            onMenuChange = { menuExpanded = it },
                            onNavigateToArtist = onNavigateToArtist,
                            onNavigateToAlbum = onNavigateToAlbum,
                            albumId = song?.albumId,
                            viewModel = viewModel,
                        )
                        Spacer(Modifier.weight(1f))
                        AppleControls(
                            viewModel = viewModel,
                            session = session,
                            position = position,
                            duration = if (duration > 0L) duration else (song?.duration ?: 0L),
                            volume = volume,
                            isPlaying = uiState.isPlaying,
                            dominant = dominant,
                            queueVisible = queueVisible,
                            queueCount = uiState.queueItems.size,
                            shuffleOn = uiState.isShuffleOn,
                            repeatMode = uiState.repeatMode,
                        )
                    }
                }
                if (queueVisible) {
                    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp)) {
                        AppleControls(
                            viewModel = viewModel,
                            session = session,
                            position = position,
                            duration = if (duration > 0L) duration else (song?.duration ?: 0L),
                            volume = volume,
                            isPlaying = uiState.isPlaying,
                            dominant = dominant,
                            queueVisible = queueVisible,
                            queueCount = uiState.queueItems.size,
                            shuffleOn = uiState.isShuffleOn,
                            repeatMode = uiState.repeatMode,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TitleRow(
    title: String,
    artists: String,
    artistId: String?,
    albumId: String?,
    menuExpanded: Boolean,
    onMenuChange: (Boolean) -> Unit,
    onNavigateToArtist: (String) -> Unit,
    onNavigateToAlbum: (String) -> Unit,
    viewModel: PlayerViewModel,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp, lineHeight = 27.sp),
        fontWeight = FontWeight.Bold,
        color = Color.White,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth(),
    )
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = artists,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp),
            color = Color.White.copy(alpha = 0.62f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier
                    .weight(1f)
                    .padding(top = 2.dp)
                    .clickable(enabled = artistId != null) { artistId?.let(onNavigateToArtist) },
        )
        Spacer(Modifier.width(12.dp))
        Box {
            IconButton(
                onClick = { onMenuChange(true) },
                modifier =
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f)),
            ) {
                Icon(
                    MetrolistIcons.Filled.MoreHoriz,
                    contentDescription = stringResource(Res.string.more),
                    tint = Color.White,
                )
            }
            IosMenuPopover(item = if (menuExpanded) Unit else null, onDismiss = { onMenuChange(false) }) {
                IosMenuRow(
                    label = stringResource(Res.string.lyrics),
                    icon = MetrolistIcons.Outlined.Lyrics,
                    onClick = {
                        onMenuChange(false)
                        viewModel.setLyricsVisible(true)
                    },
                )
                IosMenuRow(
                    label = stringResource(Res.string.queue),
                    icon = MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
                    onClick = {
                        onMenuChange(false)
                        viewModel.setQueueVisible(true)
                    },
                )
                if (albumId != null || artistId != null) IosMenuSeparator()
                albumId?.let { id ->
                    IosMenuRow(
                        label = stringResource(Res.string.album),
                        icon = null,
                        onClick = {
                            onMenuChange(false)
                            onNavigateToAlbum(id)
                        },
                    )
                }
                artistId?.let { id ->
                    IosMenuRow(
                        label = stringResource(Res.string.artist),
                        icon = null,
                        onClick = {
                            onMenuChange(false)
                            onNavigateToArtist(id)
                        },
                    )
                }
            }
        }
    }
}

@Composable
@Suppress("unused")
private fun LyricLine(text: String, onClick: () -> Unit) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val label = text.ifBlank { stringResource(Res.string.lyrics) }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp),
            color = Color.White.copy(alpha = if (text.isBlank()) 0.55f else 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            MetrolistIcons.Outlined.ChevronRight,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.45f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun AppleControls(
    viewModel: PlayerViewModel,
    session: com.metrolist.shared.playback.PlayerSession?,
    position: Long,
    duration: Long,
    volume: Float,
    isPlaying: Boolean,
    dominant: Color,
    queueVisible: Boolean,
    queueCount: Int,
    shuffleOn: Boolean,
    repeatMode: Int,
) {
    // White on black like the reference: the album colour only marks the
    // active shuffle / repeat / queue, never the progress or the volume.
    val accent = if (dominant != Color.Unspecified) lerp(dominant, Color.White, 0.32f) else Color.White
    val pauseDescription = stringResource(Res.string.pause)
    AppleScrubber(
        positionMs = position,
        durationMs = duration,
        accent = Color.White,
        onSeek = { session?.seekTo(it) },
    )
    Spacer(Modifier.height(14.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { session?.skipToPrevious() }, modifier = Modifier.size(48.dp)) {
            AppleSkipGlyph(direction = -1, tint = Color.White)
        }
        IconButton(onClick = { session?.togglePlayPause() }, modifier = Modifier.size(56.dp)) {
            if (isPlaying) {
                Canvas(
                    Modifier
                        .size(width = 26.dp, height = 28.dp)
                        .semantics { contentDescription = pauseDescription },
                ) {
                    val barWidth = size.width * 0.34f
                    val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    drawRoundRect(Color.White, size = Size(barWidth, size.height), cornerRadius = radius)
                    drawRoundRect(
                        Color.White,
                        topLeft = Offset(size.width - barWidth, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = radius,
                    )
                }
            } else {
                Icon(
                    MetrolistIcons.Filled.PlayArrow,
                    contentDescription = stringResource(Res.string.play),
                    tint = Color.White,
                    modifier = Modifier.size(36.dp),
                )
            }
        }
        IconButton(onClick = { session?.skipToNext() }, modifier = Modifier.size(48.dp)) {
            AppleSkipGlyph(direction = 1, tint = Color.White)
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            MetrolistIcons.AutoMirrored.Filled.VolumeDown,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.size(20.dp),
        )
        Box(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            AppleValueBar(
                fraction = volume.coerceIn(0f, 1f),
                accent = Color.White.copy(alpha = 0.92f),
                onChange = { session?.setVolume(it.coerceIn(0f, 1f)) },
            )
        }
        Icon(
            MetrolistIcons.AutoMirrored.Filled.VolumeUp,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.size(20.dp),
        )
    }
    Spacer(Modifier.height(8.dp))
    // Bare, evenly spaced glyphs like the reference: lyrics, shuffle, repeat,
    // queue - no grouped pill any more.
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { viewModel.setLyricsVisible(true) }, modifier = Modifier.size(44.dp)) {
            Icon(
                MetrolistIcons.Outlined.Lyrics,
                contentDescription = stringResource(Res.string.lyrics),
                tint = Color.White.copy(alpha = 0.86f),
                modifier = Modifier.size(24.dp),
            )
        }
        IconButton(onClick = { viewModel.toggleShuffle() }, modifier = Modifier.size(44.dp)) {
            Icon(
                MetrolistIcons.Rounded.Shuffle,
                contentDescription = stringResource(Res.string.shuffle),
                tint = if (shuffleOn) accent else Color.White.copy(alpha = 0.86f),
                modifier = Modifier.size(24.dp),
            )
        }
        IconButton(onClick = { viewModel.toggleRepeat() }, modifier = Modifier.size(44.dp)) {
            Icon(
                if (repeatMode == 1) MetrolistIcons.Rounded.RepeatOne else MetrolistIcons.Rounded.Repeat,
                contentDescription = stringResource(Res.string.repeat),
                tint = if (repeatMode != 0) accent else Color.White.copy(alpha = 0.86f),
                modifier = Modifier.size(24.dp),
            )
        }
        IconButton(onClick = { viewModel.setQueueVisible(!queueVisible) }, modifier = Modifier.size(44.dp)) {
            Icon(
                MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
                contentDescription = stringResource(Res.string.queue),
                tint = if (queueVisible) accent else Color.White.copy(alpha = 0.86f),
                modifier = Modifier.size(24.dp),
            )
        }
    }
    Spacer(Modifier.height(10.dp))
}

/** The collapsed artwork row the reference shows above the queue list. */
@Composable
private fun CompactArtworkRow(
    title: String,
    artists: String,
    thumbnail: String?,
    onOpenMenu: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragStopped: (Float) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .draggable(
                    orientation = Orientation.Vertical,
                    state =
                        rememberDraggableState { delta ->
                            onDrag(delta)
                        },
                    onDragStopped = { velocity -> onDragStopped(velocity) },
                ).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            url = thumbnail,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(46.dp).clip(ContinuousCornerShape(8.dp)),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = artists,
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(
            onClick = onOpenMenu,
            modifier = Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)),
        ) {
            Icon(
                MetrolistIcons.Filled.MoreHoriz,
                contentDescription = stringResource(Res.string.more),
                tint = Color.White,
            )
        }
    }
}

@Composable
@Suppress("unused")
private fun AppleUtilityButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    background: Color = Color.Transparent,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(background)) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(26.dp))
    }
}

/** The queue line over the artwork: the player's own breadcrumb, small and dim. */
@Composable
internal fun AppleQueueLine(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
        color = Color.White.copy(alpha = 0.72f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.statusBarsPadding().padding(top = 12.dp),
    )
}

/** The reference's drag handle: a short grey pill above the artwork row. */
@Composable
private fun AppleDragHandle() {
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 8.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .width(40.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.34f)),
        )
    }
}

/**
 * The transport glyph the reference uses: two chevrons with rounded tips, one
 * direction, drawn rather than taken from a font so the sweep matches.
 */
@Composable
private fun AppleSkipGlyph(direction: Int, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = 26.dp, height = 20.dp)) {
        val stroke = size.height * 0.34f
        val half = size.height * 0.5f
        val step = size.width * 0.42f
        repeat(2) { index ->
            val baseX = if (direction > 0) index * step else size.width - index * step
            val tipX = baseX + if (direction > 0) size.width * 0.34f else -size.width * 0.34f
            val path =
                Path().apply {
                    moveTo(baseX, 0f)
                    lineTo(tipX, half)
                    lineTo(baseX, size.height)
                }
            drawPath(
                path = path,
                color = tint,
                style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

/** A thin track that fills as it plays and seeks where it is dragged or tapped. */
@Composable
private fun AppleScrubber(
    positionMs: Long,
    durationMs: Long,
    accent: Color,
    onSeek: (Long) -> Unit,
) {
    val fraction = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    Column(Modifier.fillMaxWidth()) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 22.dp)
                    .pointerInput(durationMs) {
                        detectTapGestures { offset ->
                            if (durationMs > 0L) onSeek((offset.x / size.width * durationMs).toLong())
                        }
                    }.pointerInput(durationMs) {
                        detectHorizontalDragGestures { change, _ ->
                            if (durationMs > 0L) {
                                onSeek(
                                    (change.position.x / size.width * durationMs).toLong().coerceIn(0L, durationMs),
                                )
                            }
                        }
                    },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.28f)),
            )
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                appleClock(positionMs),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = Color.White.copy(alpha = 0.62f),
            )
            Text(
                appleClock(durationMs),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = Color.White.copy(alpha = 0.62f),
            )
        }
    }
}

/** A plain value track, used for the volume row. */
@Composable
private fun AppleValueBar(
    fraction: Float,
    accent: Color,
    onChange: (Float) -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 22.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        onChange((offset.x / size.width).coerceIn(0f, 1f))
                    }
                }.pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        onChange((change.position.x / size.width).coerceIn(0f, 1f))
                    }
                },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.28f)),
        )
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accent),
        )
    }
}

private fun appleClock(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}
