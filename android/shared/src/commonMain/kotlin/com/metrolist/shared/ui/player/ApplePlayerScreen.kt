/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.album
import com.metrolist.shared.generated.resources.artist
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.more
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.up_next
import com.metrolist.shared.playback.LocalPlayerSession
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.utils.artworkBlur
import com.metrolist.shared.viewmodels.PlayerViewModel
import org.jetbrains.compose.resources.stringResource

private val ApplePlayerArtworkShape = RoundedCornerShape(6.dp)

/**
 * The alternate full player, drawn in the Apple Music 17 layout: artwork on top,
 * title and artist under it, one lyric line, a thin scrubber with its times, a
 * wide transport row, a volume bar and a utility row. It reads the same
 * [PlayerViewModel] and [LocalPlayerSession] the Metrolist player uses, so the
 * two layouts control one playback and cannot drift apart.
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
    val background =
        Brush.verticalGradient(
            listOf(
                dominant.copy(alpha = 0.55f),
                Color.Black.copy(alpha = 0.92f),
                Color.Black,
            ),
        )
    val activeLyric =
        remember(uiState.lyrics, position) {
            uiState.lyrics.lastOrNull { it.time <= position && !it.isBackground && it.text.isNotBlank() }?.text
        }
    var menuExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        if (song?.thumbnail != null) {
            AsyncImage(
                url = song.thumbnail,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().artworkBlur(32.dp, Color.Black),
                alignment = Alignment.TopCenter,
            )
            Box(Modifier.fillMaxSize().background(background))
        } else {
            Box(Modifier.fillMaxSize().background(background))
        }
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(56.dp)) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.align(Alignment.CenterStart).size(40.dp),
                ) {
                    Icon(
                        MetrolistIcons.Outlined.KeyboardArrowDown,
                        contentDescription = null,
                        tint = Color.White,
                    )
                }
                Text(
                    text = uiState.queueTitle.orEmpty().ifBlank { stringResource(Res.string.up_next) },
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 48.dp),
                )
            }
            AsyncImage(
                url = song?.thumbnail,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(ApplePlayerArtworkShape),
                shape = ApplePlayerArtworkShape,
            )
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song?.title.orEmpty(),
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = song?.artists?.joinToString(", ") { it.name }.orEmpty(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier =
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f)),
                    ) {
                        Icon(
                            MetrolistIcons.Filled.MoreHoriz,
                            contentDescription = stringResource(Res.string.more),
                            tint = Color.White,
                        )
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.lyrics)) },
                            onClick = {
                                menuExpanded = false
                                viewModel.setLyricsVisible(true)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.queue)) },
                            onClick = {
                                menuExpanded = false
                                viewModel.setQueueVisible(true)
                            },
                        )
                        song?.albumId?.let { albumId ->
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.album)) },
                                onClick = {
                                    menuExpanded = false
                                    onNavigateToAlbum(albumId)
                                },
                            )
                        }
                        song?.artists?.firstOrNull()?.id?.let { artistId ->
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.artist)) },
                                onClick = {
                                    menuExpanded = false
                                    onNavigateToArtist(artistId)
                                },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { viewModel.setLyricsVisible(true) }
                        .padding(vertical = 6.dp),
            ) {
                Text(
                    text = activeLyric.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp),
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 20.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            AppleScrubber(
                positionMs = position,
                durationMs = if (duration > 0L) duration else (song?.duration ?: 0L),
                onSeek = { session?.seekTo(it) },
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { session?.skipToPrevious() },
                    modifier = Modifier.size(56.dp),
                ) {
                    Icon(
                        MetrolistIcons.Rounded.SkipPrevious,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(38.dp),
                    )
                }
                IconButton(
                    onClick = { session?.togglePlayPause() },
                    modifier = Modifier.size(80.dp),
                ) {
                    Icon(
                        if (uiState.isPlaying) MetrolistIcons.Filled.Pause else MetrolistIcons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(60.dp),
                    )
                }
                IconButton(
                    onClick = { session?.skipToNext() },
                    modifier = Modifier.size(56.dp),
                ) {
                    Icon(
                        MetrolistIcons.Rounded.SkipNext,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(38.dp),
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    MetrolistIcons.AutoMirrored.Filled.VolumeDown,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp),
                )
                Box(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    AppleValueBar(
                        fraction = volume.coerceIn(0f, 1f),
                        onChange = { session?.setVolume(it.coerceIn(0f, 1f)) },
                    )
                }
                Icon(
                    MetrolistIcons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppleUtilityButton(
                    icon = MetrolistIcons.Outlined.Lyrics,
                    label = stringResource(Res.string.lyrics),
                    onClick = { viewModel.setLyricsVisible(true) },
                )
                AppleUtilityButton(
                    icon = MetrolistIcons.Filled.Repeat,
                    label = stringResource(Res.string.queue),
                    onClick = { viewModel.toggleRepeat() },
                )
                AppleUtilityButton(
                    icon = MetrolistIcons.AutoMirrored.Filled.QueueMusic,
                    label = stringResource(Res.string.up_next),
                    onClick = { viewModel.setQueueVisible(true) },
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun AppleUtilityButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Icon(icon, contentDescription = label, tint = Color.White.copy(alpha = 0.75f))
    }
}

/** A thin track that fills as it plays and seeks where it is dragged or tapped. */
@Composable
private fun AppleScrubber(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
) {
    val fraction = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    Column(Modifier.fillMaxWidth()) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 24.dp)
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
                    .background(Color.White.copy(alpha = 0.24f)),
            )
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                appleClock(positionMs),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.55f),
            )
            Text(
                "-" + appleClock((durationMs - positionMs).coerceAtLeast(0L)),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.55f),
            )
        }
    }
}

/** A plain value track, used for the volume row. */
@Composable
private fun AppleValueBar(
    fraction: Float,
    onChange: (Float) -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 24.dp)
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
                .background(Color.White.copy(alpha = 0.24f)),
        )
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.9f)),
        )
    }
}

private fun appleClock(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}
