package com.metrolist.desktop.ui.components.axolotl

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.desktop.state.app.UiState
import com.metrolist.desktop.state.content.ArtistState
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.components.AsyncImage
import com.metrolist.shared.model.RepeatMode
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.icons.MetrolistIconsFilled
import com.metrolist.shared.ui.icons.MetrolistIconsRounded
import com.metrolist.shared.utils.formatDuration

/**
 * The desktop edition's capsule mini player, imported from before the rebase:
 * a round cover, the track, a centred transport with the seek track, and the
 * queue, volume, fullscreen and close actions on the right. It rests at the
 * bottom of the content area.
 */
@Composable
fun AxolotlMiniPlayerBar(modifier: Modifier = Modifier) {
    val song = PlayerState.currentTrack ?: return
    val colors = MaterialTheme.colorScheme
    val positionState = PlayerState.playbackPosition.collectAsState()
    val duration by PlayerState.playbackDuration.collectAsState()
    val isPlaying = PlayerState.isPlaying
    val isBuffering = PlayerState.isPlaybackLoading
    val isFavorite = PlayerState.isLiked(song.id)
    val volume = PlayerState.volume
    val isShuffle = PlayerState.shuffleEnabled
    val repeatMode = PlayerState.repeatMode
    val artist = song.artists.joinToString(", ") { it.name }.ifBlank { song.album?.name.orEmpty() }
    val artistId = song.artists.firstNotNullOfOrNull { it.id }

    var scrubFraction by remember { mutableStateOf<Float?>(null) }

    val shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp, bottomStart = 12.dp, bottomEnd = 12.dp)
    val playPauseCorner by animateDpAsState(
        targetValue = if (isPlaying) 12.dp else 24.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "AxolotlMiniPlayerPlayPauseCorner",
    )

    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 4.dp)
                .clip(shape)
                .testTag("axolotl-mini-player"),
        color = colors.primaryContainer,
        shape = shape,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
            val barWidth = maxWidth
            val isNarrow = barWidth < 580.dp
            val isMedium = barWidth < 800.dp
            val isWide = barWidth >= 800.dp
            val centerMaxWidth =
                when {
                    barWidth >= 1150.dp -> 460.dp
                    barWidth >= 950.dp -> 380.dp
                    barWidth >= 800.dp -> 300.dp
                    barWidth >= 680.dp -> 250.dp
                    else -> 200.dp
                }
            val centerMinWidth = if (isMedium) 160.dp else 220.dp

            if (isNarrow) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            url = PlayerState.currentArtworkUrl.orEmpty(),
                            modifier =
                                Modifier
                                    .size(52.dp)
                                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                                        PlayerState.enterExpanded()
                                    },
                            shape = CircleShape,
                            artworkPreview = PlayerState.artworkPreview,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                                fontWeight = FontWeight.Bold,
                                color = colors.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier =
                                    (if (isPlaying) Modifier.basicMarquee() else Modifier)
                                        .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                                            PlayerState.enterExpanded()
                                        },
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = artist,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = colors.onPrimaryContainer.copy(alpha = 0.75f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier =
                                    Modifier.clickable(
                                        enabled = artistId != null,
                                        indication = null,
                                        interactionSource = remember { MutableInteractionSource() },
                                    ) { artistId?.let { ArtistState.fetchArtistData(it) } },
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RoundAction(colors.onPrimary, colors.primary, 38.dp, MetrolistIconsRounded.SkipPrevious) { PlayerState.skipPrevious() }
                        PlayPauseButton(colors.primary, colors.onPrimary, 38.dp, playPauseCorner, isPlaying, isBuffering) { PlayerState.togglePlay() }
                        RoundAction(colors.onPrimary, colors.primary, 38.dp, MetrolistIconsRounded.SkipNext) { PlayerState.skipNext() }
                        IconButton(onClick = { PlayerState.showMiniplayer = true }, modifier = Modifier.size(32.dp)) {
                            Icon(MetrolistIconsFilled.PictureInPicture, null, tint = colors.onPrimaryContainer.copy(alpha = 0.65f), modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { PlayerState.stop() }, modifier = Modifier.size(32.dp)) {
                            Icon(MetrolistIconsFilled.Close, null, tint = colors.onPrimaryContainer.copy(alpha = 0.65f), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    val artworkSize = if (isMedium) 50.dp else 60.dp
                    val artworkSpacing = if (isMedium) 10.dp else 14.dp
                    val actionButtonSize = if (isMedium) 34.dp else 38.dp
                    val actionIconSize = if (isMedium) 19.dp else 22.dp

                    Row(
                        modifier =
                            Modifier
                                .weight(1f)
                                .padding(end = if (isMedium) 4.dp else 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            url = PlayerState.currentArtworkUrl.orEmpty(),
                            modifier =
                                Modifier
                                    .size(artworkSize)
                                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                                        PlayerState.enterExpanded()
                                    },
                            shape = CircleShape,
                            artworkPreview = PlayerState.artworkPreview,
                        )
                        Spacer(Modifier.width(artworkSpacing))
                        Row(Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = if (isMedium) 15.sp else 16.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier =
                                        (if (isPlaying) Modifier.basicMarquee() else Modifier)
                                            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                                                PlayerState.enterExpanded()
                                            },
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = artist,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = if (isMedium) 12.5.sp else 13.5.sp),
                                    color = colors.onPrimaryContainer.copy(alpha = 0.75f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier =
                                        Modifier.clickable(
                                            enabled = artistId != null,
                                            indication = null,
                                            interactionSource = remember { MutableInteractionSource() },
                                        ) { artistId?.let { ArtistState.fetchArtistData(it) } },
                                )
                            }
                            Spacer(Modifier.width(if (isMedium) 6.dp else 8.dp))
                            IconButton(onClick = { PlayerState.toggleLike(song) }, modifier = Modifier.size(actionButtonSize)) {
                                Icon(
                                    if (isFavorite) MetrolistIconsRounded.Favorite else MetrolistIconsRounded.FavoriteBorder,
                                    null,
                                    tint = if (isFavorite) colors.primary else colors.onPrimaryContainer.copy(alpha = 0.75f),
                                    modifier = Modifier.size(actionIconSize),
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.widthIn(min = centerMinWidth, max = centerMaxWidth).padding(horizontal = if (isMedium) 4.dp else 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isMedium) 4.dp else 8.dp),
                        ) {
                            ToggleAction(
                                container = if (isShuffle) colors.primary else Color.Transparent,
                                content = if (isShuffle) colors.onPrimary else colors.onPrimaryContainer.copy(alpha = 0.6f),
                                size = if (isMedium) 32.dp else 36.dp,
                                onClick = { PlayerState.toggleShuffle() },
                            ) { size -> Icon(MetrolistIconsRounded.Shuffle, null, modifier = Modifier.size(size)) }

                            RoundAction(colors.onPrimary, colors.primary, if (isMedium) 36.dp else 40.dp, MetrolistIconsRounded.SkipPrevious, if (isMedium) 20.dp else 24.dp) { PlayerState.skipPrevious() }

                            PlayPauseButton(
                                colors.primary,
                                colors.onPrimary,
                                if (isMedium) 36.dp else 40.dp,
                                playPauseCorner,
                                isPlaying,
                                isBuffering,
                                iconSize = if (isMedium) 20.dp else 24.dp,
                            ) { PlayerState.togglePlay() }

                            RoundAction(colors.onPrimary, colors.primary, if (isMedium) 36.dp else 40.dp, MetrolistIconsRounded.SkipNext, if (isMedium) 20.dp else 24.dp) { PlayerState.skipNext() }

                            ToggleAction(
                                container = if (repeatMode != RepeatMode.OFF) colors.primary else Color.Transparent,
                                content = if (repeatMode != RepeatMode.OFF) colors.onPrimary else colors.onPrimaryContainer.copy(alpha = 0.6f),
                                size = if (isMedium) 32.dp else 36.dp,
                                onClick = { PlayerState.cycleRepeatMode() },
                            ) { size ->
                                Icon(
                                    if (repeatMode == RepeatMode.ONE) MetrolistIconsRounded.RepeatOne else MetrolistIconsRounded.Repeat,
                                    null,
                                    modifier = Modifier.size(size),
                                )
                            }
                        }

                        Spacer(Modifier.height(2.dp))

                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            AxolotlSeekPositionText(
                                positionState = positionState,
                                scrubFraction = scrubFraction,
                                duration = duration,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onPrimaryContainer.copy(alpha = 0.75f),
                            )
                            Spacer(Modifier.width(if (isMedium) 4.dp else 8.dp))
                            AxolotlWavySlider(
                                value = 0f,
                                valueProvider = {
                                    scrubFraction?.coerceIn(0f, 1f)
                                        ?: if (duration > 0L) {
                                            (positionState.value.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                                        } else {
                                            0f
                                        }
                                },
                                onValueChange = { scrubFraction = it },
                                onValueChangeFinished = {
                                    val target = scrubFraction
                                    scrubFraction = null
                                    if (target != null && duration > 0) PlayerState.seekToPosition((target * duration).toLong())
                                },
                                isPlaying = isPlaying,
                                activeTrackColor = colors.primary,
                                inactiveTrackColor = colors.onPrimaryContainer.copy(alpha = 0.20f),
                                thumbColor = colors.primary,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(if (isMedium) 4.dp else 8.dp))
                            Text(
                                text = formatDuration(duration),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onPrimaryContainer.copy(alpha = 0.75f),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.weight(1f).heightIn(min = artworkSize).padding(start = if (isMedium) 4.dp else 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                    ) {
                        IconButton(onClick = { PlayerState.showMiniplayer = true }, modifier = Modifier.size(actionButtonSize)) {
                            Icon(MetrolistIconsFilled.PictureInPicture, null, tint = colors.onPrimaryContainer.copy(alpha = 0.75f), modifier = Modifier.size(actionIconSize))
                        }
                        Spacer(Modifier.width(2.dp))
                        IconButton(onClick = { UiState.showPersistentPlayerDrawer = true }, modifier = Modifier.size(actionButtonSize)) {
                            Icon(MetrolistIcons.AutoMirrored.Outlined.QueueMusic, null, tint = colors.onPrimaryContainer.copy(alpha = 0.75f), modifier = Modifier.size(actionIconSize))
                        }
                        Spacer(Modifier.width(2.dp))
                        IconButton(
                            onClick = { PlayerState.setVolumeLevel(if (volume <= 0.01f) 0.7f else 0f) },
                            modifier = Modifier.size(actionButtonSize),
                        ) {
                            val vol =
                                when {
                                    volume <= 0.01f -> MetrolistIcons.AutoMirrored.Outlined.VolumeOff
                                    volume < 0.5f -> MetrolistIcons.AutoMirrored.Outlined.VolumeDown
                                    else -> MetrolistIcons.AutoMirrored.Outlined.VolumeUp
                                }
                            Icon(vol, null, tint = colors.onPrimaryContainer.copy(alpha = 0.75f), modifier = Modifier.size(actionIconSize))
                        }

                        if (isWide && barWidth >= 840.dp) {
                            var localVolume by remember(volume) { mutableFloatStateOf(volume) }
                            Slider(
                                value = localVolume.coerceIn(0f, 1f),
                                onValueChange = {
                                    localVolume = it
                                    PlayerState.setVolumeLevel(it)
                                },
                                valueRange = 0f..1f,
                                colors =
                                    SliderDefaults.colors(
                                        thumbColor = colors.primary,
                                        activeTrackColor = colors.primary,
                                        inactiveTrackColor = colors.onPrimaryContainer.copy(alpha = 0.20f),
                                    ),
                                modifier = Modifier.width(if (barWidth >= 1050.dp) 96.dp else 72.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                        }

                        IconButton(onClick = { PlayerState.enterExpanded() }, modifier = Modifier.size(actionButtonSize)) {
                            Icon(MetrolistIconsFilled.Fullscreen, null, tint = colors.onPrimaryContainer.copy(alpha = 0.75f), modifier = Modifier.size(actionIconSize))
                        }
                        IconButton(onClick = { PlayerState.stop() }, modifier = Modifier.size(actionButtonSize)) {
                            Icon(MetrolistIconsFilled.Close, null, tint = colors.onPrimaryContainer.copy(alpha = 0.75f), modifier = Modifier.size(if (isMedium) 18.dp else 20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundAction(
    container: Color,
    content: Color,
    size: androidx.compose.ui.unit.Dp,
    icon: ImageVector,
    iconSize: androidx.compose.ui.unit.Dp = 22.dp,
    onClick: () -> Unit,
) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(size),
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = container, contentColor = content),
    ) {
        Icon(icon, null, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun PlayPauseButton(
    container: Color,
    content: Color,
    size: androidx.compose.ui.unit.Dp,
    corner: androidx.compose.ui.unit.Dp,
    isPlaying: Boolean,
    isBuffering: Boolean,
    iconSize: androidx.compose.ui.unit.Dp = 22.dp,
    onClick: () -> Unit,
) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(size),
        shape = RoundedCornerShape(corner),
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = container, contentColor = content),
    ) {
        if (isBuffering) {
            CircularProgressIndicator(modifier = Modifier.size(if (size > 38.dp) 22.dp else 20.dp), color = content, strokeWidth = 2.dp)
        } else {
            Icon(if (isPlaying) MetrolistIconsRounded.Pause else MetrolistIconsRounded.PlayArrow, null, modifier = Modifier.size(iconSize))
        }
    }
}

@Composable
private fun ToggleAction(
    container: Color,
    content: Color,
    size: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    icon: @Composable (androidx.compose.ui.unit.Dp) -> Unit,
) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(size),
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = container, contentColor = content),
    ) {
        icon(if (size > 32.dp) 20.dp else 18.dp)
    }
}
