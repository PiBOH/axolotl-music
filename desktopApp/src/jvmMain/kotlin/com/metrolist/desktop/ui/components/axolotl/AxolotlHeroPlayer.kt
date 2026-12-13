package com.metrolist.desktop.ui.components.axolotl

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.components.AsyncImage
import com.metrolist.shared.model.RepeatMode
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.icons.MetrolistIconsRounded
import com.metrolist.shared.utils.formatDuration

/**
 * The desktop edition's expressive player card, imported from before the
 * rebase: artwork, title, seek, transport and a vertical volume bar.
 */
@Composable
fun AxolotlHeroPlayer(modifier: Modifier = Modifier) {
    val song = PlayerState.currentTrack ?: return
    val colors = MaterialTheme.colorScheme
    val position by PlayerState.playbackPosition.collectAsState()
    val duration by PlayerState.playbackDuration.collectAsState()
    val isPlaying = PlayerState.isPlaying
    val isBuffering = PlayerState.isPlaybackLoading
    val isFavorite = PlayerState.isLiked(song.id)
    val isShuffle = PlayerState.shuffleEnabled
    val repeatMode = PlayerState.repeatMode
    val volume = PlayerState.volume

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth().wrapContentHeight(),
        contentAlignment = Alignment.Center,
    ) {
        val heroWidth = maxWidth
        val isStacked = heroWidth < 460.dp
        val isCompact = heroWidth < 700.dp
        val artworkSize =
            when {
                heroWidth < 500.dp -> 105.dp
                heroWidth < 650.dp -> 135.dp
                heroWidth < 850.dp -> 175.dp
                else -> 215.dp
            }
        val gap = if (isCompact) 12.dp else 20.dp
        val titleSize = if (isCompact) 19.sp else 26.sp
        val controlHeight = if (isCompact) 48.dp else 56.dp

        if (isStacked) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        url = PlayerState.currentArtworkUrl.orEmpty(),
                        modifier = Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        artworkPreview = PlayerState.artworkPreview,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp,
                            color = colors.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.basicMarquee(),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = song.artists.joinToString(", ") { it.name },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onPrimaryContainer.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    FavoriteButton(isFavorite) { PlayerState.toggleLike(song) }
                }

                SeekRow(position, duration, isPlaying)
                TransportRow(isPlaying, isBuffering, isShuffle, repeatMode, controlHeight)
            }
        } else {
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = if (isCompact) 16.dp else 22.dp, vertical = if (isCompact) 14.dp else 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().wrapContentHeight(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        url = PlayerState.currentArtworkUrl.orEmpty(),
                        modifier = Modifier.size(artworkSize).clip(RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        artworkPreview = PlayerState.artworkPreview,
                    )

                    Column(modifier = Modifier.weight(1f).padding(vertical = 2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = titleSize,
                                    color = colors.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.basicMarquee(),
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = song.artists.joinToString(", ") { it.name },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontSize = if (isCompact) 13.5.sp else 15.sp,
                                    color = colors.onPrimaryContainer.copy(alpha = 0.75f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            FavoriteButton(isFavorite, size = if (isCompact) 36.dp else 42.dp) {
                                PlayerState.toggleLike(song)
                            }
                        }

                        Spacer(modifier = Modifier.height(if (isCompact) 8.dp else 14.dp))
                        SeekRow(position, duration, isPlaying)
                        Spacer(modifier = Modifier.height(if (isCompact) 8.dp else 14.dp))
                        TransportRow(isPlaying, isBuffering, isShuffle, repeatMode, controlHeight)
                    }

                    VerticalVolumeBar(
                        volume = volume,
                        onVolumeChange = { PlayerState.setVolumeLevel(it) },
                        modifier = Modifier.height(if (isCompact) 140.dp else 180.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteButton(
    isFavorite: Boolean,
    size: androidx.compose.ui.unit.Dp = 36.dp,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val corner by animateDpAsState(
        targetValue = if (isFavorite) size / 4 else size / 2,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "AxolotlFavoriteCorner",
    )
    val background by animateColorAsState(
        targetValue = if (isFavorite) colors.primary else colors.onPrimary.copy(alpha = 0.45f),
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "AxolotlFavoriteBackground",
    )
    val tint by animateColorAsState(
        targetValue = if (isFavorite) colors.onPrimary else colors.primary,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "AxolotlFavoriteTint",
    )

    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(corner)).background(background).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isFavorite) MetrolistIconsRounded.Favorite else MetrolistIconsRounded.FavoriteBorder,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.55f),
        )
    }
}

@Composable
private fun SeekRow(
    position: Long,
    duration: Long,
    isPlaying: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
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

@Composable
private fun TransportRow(
    isPlaying: Boolean,
    isBuffering: Boolean,
    isShuffle: Boolean,
    repeatMode: RepeatMode,
    buttonHeight: androidx.compose.ui.unit.Dp,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        IconButton(onClick = { PlayerState.toggleShuffle() }, modifier = Modifier.size(buttonHeight * 0.75f)) {
            Icon(
                MetrolistIconsRounded.Shuffle,
                contentDescription = null,
                tint = if (isShuffle) colors.primary else colors.onPrimaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp),
            )
        }

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = { PlayerState.skipPrevious() },
                shape = RoundedCornerShape(14.dp),
                color = colors.onPrimary,
                contentColor = colors.primary,
                modifier = Modifier.weight(1f).height(buttonHeight),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(MetrolistIconsRounded.SkipPrevious, contentDescription = null, modifier = Modifier.size(24.dp))
                }
            }

            Surface(
                onClick = { PlayerState.togglePlay() },
                shape = RoundedCornerShape(if (isPlaying) 14.dp else 28.dp),
                color = colors.primary,
                contentColor = colors.onPrimary,
                modifier = Modifier.weight(1.3f).height(buttonHeight),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = colors.onPrimary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            if (isPlaying) MetrolistIconsRounded.Pause else MetrolistIconsRounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }

            Surface(
                onClick = { PlayerState.skipNext() },
                shape = RoundedCornerShape(14.dp),
                color = colors.onPrimary,
                contentColor = colors.primary,
                modifier = Modifier.weight(1f).height(buttonHeight),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(MetrolistIconsRounded.SkipNext, contentDescription = null, modifier = Modifier.size(24.dp))
                }
            }
        }

        IconButton(onClick = { PlayerState.cycleRepeatMode() }, modifier = Modifier.size(buttonHeight * 0.75f)) {
            Icon(
                if (repeatMode == RepeatMode.ONE) MetrolistIconsRounded.RepeatOne else MetrolistIconsRounded.Repeat,
                contentDescription = null,
                tint = if (repeatMode != RepeatMode.OFF) colors.primary else colors.onPrimaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun VerticalVolumeBar(
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var isDragging by remember { mutableStateOf(false) }
    var localVolume by remember(volume) { mutableFloatStateOf(volume) }
    val displayVolume = if (isDragging) localVolume else volume

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(modifier = Modifier.width(44.dp).weight(1f), contentAlignment = Alignment.Center) {
            val sliderLength = maxHeight
            Slider(
                value = displayVolume.coerceIn(0f, 1f),
                onValueChange = {
                    isDragging = true
                    localVolume = it
                    onVolumeChange(it)
                },
                onValueChangeFinished = {
                    isDragging = false
                    onVolumeChange(localVolume)
                },
                valueRange = 0f..1f,
                colors =
                    SliderDefaults.colors(
                        thumbColor = colors.primary,
                        activeTrackColor = colors.primary,
                        inactiveTrackColor = colors.onPrimaryContainer.copy(alpha = 0.20f),
                    ),
                modifier =
                    Modifier
                        .requiredWidth(sliderLength)
                        .graphicsLayer { rotationZ = 270f },
            )
        }

        IconButton(
            onClick = { onVolumeChange(if (volume <= 0.01f) 0.7f else 0f) },
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                when {
                    volume <= 0.01f -> MetrolistIcons.AutoMirrored.Outlined.VolumeOff
                    volume < 0.5f -> MetrolistIcons.AutoMirrored.Outlined.VolumeDown
                    else -> MetrolistIcons.AutoMirrored.Outlined.VolumeUp
                },
                contentDescription = null,
                tint = colors.onPrimaryContainer.copy(alpha = 0.75f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
