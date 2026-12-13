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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.state.app.UiState
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.components.AsyncImage
import com.metrolist.shared.model.RepeatMode
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.icons.MetrolistIconsFilled
import com.metrolist.shared.ui.icons.MetrolistIconsRounded
import com.metrolist.shared.utils.formatDuration

/**
 * The desktop edition's capsule mini player, imported from before the rebase.
 * It is the default bottom bar; Settings > Player style can switch it back to
 * the base's bar.
 */
@Composable
fun AxolotlMiniPlayerBar(modifier: Modifier = Modifier) {
    val song = PlayerState.currentTrack ?: return
    val colors = MaterialTheme.colorScheme
    val position by PlayerState.playbackPosition.collectAsState()
    val duration by PlayerState.playbackDuration.collectAsState()
    val isPlaying = PlayerState.isPlaying
    val isBuffering = PlayerState.isPlaybackLoading
    val isFavorite = PlayerState.isLiked(song.id)
    val volume = PlayerState.volume
    val isShuffle = PlayerState.shuffleEnabled
    val repeatMode = PlayerState.repeatMode

    val shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp, bottomStart = 12.dp, bottomEnd = 12.dp)
    val playPauseCorner by animateDpAsState(
        targetValue = if (isPlaying) 12.dp else 24.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "AxolotlMiniPlayerPlayPauseCorner",
    )

    Surface(
        modifier = modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 4.dp).clip(shape),
        color = colors.primaryContainer,
        shape = shape,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
            val barWidth = maxWidth
            val showFavorite = barWidth >= 620.dp
            val showTransport = barWidth >= 420.dp
            val showSeek = barWidth >= 760.dp
            val showVolume = barWidth >= 1000.dp

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AsyncImage(
                    url = PlayerState.currentArtworkUrl.orEmpty(),
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)),
                    shape = RoundedCornerShape(10.dp),
                    artworkPreview = PlayerState.artworkPreview,
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier =
                            Modifier
                                .basicMarquee()
                                .clickable(
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() },
                                ) { PlayerState.enterExpanded() },
                    )
                    Text(
                        text = song.artists.joinToString(", ") { it.name }.ifBlank { song.album?.name.orEmpty() },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onPrimaryContainer.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (showFavorite) {
                    IconButton(onClick = { PlayerState.toggleLike(song) }, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = if (isFavorite) MetrolistIconsRounded.Favorite else MetrolistIconsRounded.FavoriteBorder,
                            contentDescription = null,
                            tint = if (isFavorite) colors.primary else colors.onPrimaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                if (showTransport) {
                    IconButton(onClick = { PlayerState.skipPrevious() }, modifier = Modifier.size(34.dp)) {
                        Icon(
                            MetrolistIconsRounded.SkipPrevious,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer.copy(alpha = 0.8f),
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Surface(
                        onClick = { PlayerState.togglePlay() },
                        shape = RoundedCornerShape(playPauseCorner),
                        color = colors.primary,
                        contentColor = colors.onPrimary,
                        modifier = Modifier.size(width = 46.dp, height = 38.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = colors.onPrimary,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    if (isPlaying) MetrolistIconsRounded.Pause else MetrolistIconsRounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }

                    IconButton(onClick = { PlayerState.skipNext() }, modifier = Modifier.size(34.dp)) {
                        Icon(
                            MetrolistIconsRounded.SkipNext,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer.copy(alpha = 0.8f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                if (showSeek) {
                    Row(
                        modifier = Modifier.weight(1.4f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = formatDuration(position),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPrimaryContainer.copy(alpha = 0.7f),
                        )
                        AxolotlWavySlider(
                            value = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f,
                            onValueChange = { fraction -> PlayerState.seekToPosition((fraction * duration).toLong()) },
                            isPlaying = isPlaying,
                            modifier = Modifier.weight(1f),
                            activeTrackColor = colors.primary,
                            inactiveTrackColor = colors.onPrimaryContainer.copy(alpha = 0.2f),
                            thumbColor = colors.primary,
                        )
                        Text(
                            text = formatDuration(duration),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPrimaryContainer.copy(alpha = 0.7f),
                        )
                    }
                }

                if (showVolume) {
                    Row(
                        modifier = Modifier.width(120.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(
                            onClick = { PlayerState.setVolumeLevel(if (volume <= 0.01f) 0.7f else 0f) },
                            modifier = Modifier.size(30.dp),
                        ) {
                            Icon(
                                when {
                                    volume <= 0.01f -> MetrolistIcons.AutoMirrored.Outlined.VolumeOff
                                    volume < 0.5f -> MetrolistIcons.AutoMirrored.Outlined.VolumeDown
                                    else -> MetrolistIcons.AutoMirrored.Outlined.VolumeUp
                                },
                                contentDescription = null,
                                tint = colors.onPrimaryContainer.copy(alpha = 0.75f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        AxolotlWavySlider(
                            value = volume,
                            onValueChange = { PlayerState.setVolumeLevel(it) },
                            isPlaying = false,
                            modifier = Modifier.weight(1f),
                            activeTrackColor = colors.primary,
                            inactiveTrackColor = colors.onPrimaryContainer.copy(alpha = 0.2f),
                            thumbColor = colors.primary,
                            waveAmplitude = 0.dp,
                            strokeWidth = 3.dp,
                        )
                    }
                }

                IconButton(
                    onClick = { PlayerState.toggleShuffle() },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        MetrolistIconsRounded.Shuffle,
                        contentDescription = null,
                        tint = if (isShuffle) colors.primary else colors.onPrimaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.size(18.dp),
                    )
                }

                IconButton(
                    onClick = { PlayerState.cycleRepeatMode() },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        if (repeatMode == RepeatMode.ONE) MetrolistIconsRounded.RepeatOne else MetrolistIconsRounded.Repeat,
                        contentDescription = null,
                        tint = if (repeatMode != RepeatMode.OFF) colors.primary else colors.onPrimaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.size(18.dp),
                    )
                }

                IconButton(
                    onClick = { UiState.showPersistentPlayerDrawer = true },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
                        contentDescription = null,
                        tint = colors.onPrimaryContainer.copy(alpha = 0.75f),
                        modifier = Modifier.size(19.dp),
                    )
                }

                IconButton(
                    onClick = { PlayerState.showMiniplayer = true },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        MetrolistIconsFilled.PictureInPicture,
                        contentDescription = null,
                        tint = colors.onPrimaryContainer.copy(alpha = 0.75f),
                        modifier = Modifier.size(19.dp),
                    )
                }

                Surface(
                    onClick = { PlayerState.enterExpanded() },
                    shape = CircleShape,
                    color = colors.onPrimary,
                    contentColor = colors.primary,
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            MetrolistIconsFilled.Fullscreen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
