package com.metrolist.desktop.ui.components.axolotl

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.components.AsyncImage
import com.metrolist.shared.model.RepeatMode
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.icons.MetrolistIconsRounded
import com.metrolist.shared.utils.formatDuration
import kotlinx.coroutines.delay

/**
 * The desktop edition's expressive player card, cloned from the beta9 freeze
 * player: artwork, title, wavy seek with both times, transport controls with
 * the click weights, and a vertical volume bar.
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
        val titleLineHeight = if (isCompact) 24.sp else 32.sp
        val controlHeight = if (isCompact) 48.dp else 56.dp
        val shuffleRepeatSize = if (isCompact) 36.dp else 42.dp
        val favButtonSize = if (isCompact) 36.dp else 42.dp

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
                        modifier = Modifier.size(72.dp),
                        shape = RoundedCornerShape(16.dp),
                        artworkPreview = PlayerState.artworkPreview,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp,
                                lineHeight = 23.sp,
                            ),
                            color = colors.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (isPlaying) Modifier.basicMarquee() else Modifier,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = song.artists.joinToString(", ") { it.name },
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                            color = colors.onPrimaryContainer.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    FavoriteButton(isFavorite, 32.dp) { PlayerState.toggleLike(song) }
                }

                HeroProgressTrack(
                    position = position,
                    duration = duration,
                    effectiveDuration = if (duration > 0) duration else (song.duration ?: 0L) * 1000L,
                    isPlaying = isPlaying,
                    modifier = Modifier.fillMaxWidth(),
                )

                PlaybackControlsRow(
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    isShuffle = isShuffle,
                    repeatMode = repeatMode,
                    onPlayPause = { PlayerState.togglePlay() },
                    onPrev = { PlayerState.skipPrevious() },
                    onNext = { PlayerState.skipNext() },
                    onToggleShuffle = { PlayerState.toggleShuffle() },
                    onCycleRepeat = { PlayerState.cycleRepeatMode() },
                    buttonHeight = 52.dp,
                    shuffleRepeatSize = 40.dp,
                )
            }
        } else {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isCompact) 16.dp else 22.dp, vertical = if (isCompact) 14.dp else 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().wrapContentHeight(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        url = PlayerState.currentArtworkUrl.orEmpty(),
                        modifier = Modifier.size(artworkSize),
                        shape = RoundedCornerShape(20.dp),
                        artworkPreview = PlayerState.artworkPreview,
                    )

                    Column(modifier = Modifier.weight(1f).padding(vertical = 2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = titleSize,
                                        lineHeight = titleLineHeight,
                                    ),
                                    color = colors.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = if (isPlaying) Modifier.basicMarquee() else Modifier,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = song.artists.joinToString(", ") { it.name },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = if (isCompact) 13.5.sp else 15.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = colors.onPrimaryContainer.copy(alpha = 0.75f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            FavoriteButton(isFavorite, favButtonSize) { PlayerState.toggleLike(song) }
                        }

                        Spacer(modifier = Modifier.height(if (isCompact) 8.dp else 14.dp))

                        HeroProgressTrack(
                            position = position,
                            duration = duration,
                            effectiveDuration = if (duration > 0) duration else (song.duration ?: 0L) * 1000L,
                            isPlaying = isPlaying,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Spacer(modifier = Modifier.height(if (isCompact) 8.dp else 14.dp))

                        PlaybackControlsRow(
                            isPlaying = isPlaying,
                            isBuffering = isBuffering,
                            isShuffle = isShuffle,
                            repeatMode = repeatMode,
                            onPlayPause = { PlayerState.togglePlay() },
                            onPrev = { PlayerState.skipPrevious() },
                            onNext = { PlayerState.skipNext() },
                            onToggleShuffle = { PlayerState.toggleShuffle() },
                            onCycleRepeat = { PlayerState.cycleRepeatMode() },
                            buttonHeight = controlHeight,
                            shuffleRepeatSize = shuffleRepeatSize,
                        )
                    }

                    VerticalVolumeBar(
                        volume = volume,
                        onVolumeChange = { PlayerState.setVolumeLevel(it) },
                        modifier = Modifier.padding(start = 2.dp).height(if (isCompact) 140.dp else 180.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteButton(
    isFavorite: Boolean,
    size: Dp,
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
            contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
            tint = tint,
            modifier = Modifier.size(if (size < 40.dp) 18.dp else 22.dp),
        )
    }
}

@Composable
private fun HeroProgressTrack(
    position: Long,
    duration: Long,
    effectiveDuration: Long,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var scrubFraction by remember { mutableStateOf<Float?>(null) }
    val progress = if (effectiveDuration > 0) (position.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f) else 0f
    val shownPosition =
        scrubFraction?.let { fraction ->
            if (effectiveDuration > 0) (fraction * effectiveDuration).toLong() else 0L
        } ?: position

    Column(modifier = modifier) {
        AxolotlWavySlider(
            value = scrubFraction ?: progress,
            onValueChange = { scrubFraction = it },
            onValueChangeFinished = {
                val fraction = scrubFraction
                scrubFraction = null
                if (fraction != null && effectiveDuration > 0) {
                    PlayerState.seekToPosition((fraction * effectiveDuration).toLong())
                }
            },
            isPlaying = isPlaying,
            activeTrackColor = colors.primary,
            inactiveTrackColor = colors.onPrimaryContainer.copy(alpha = 0.22f),
            thumbColor = colors.primary,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = formatDuration(shownPosition),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                fontWeight = FontWeight.SemiBold,
                color = colors.onPrimaryContainer.copy(alpha = 0.85f),
            )
            Text(
                text = formatDuration(effectiveDuration),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                fontWeight = FontWeight.SemiBold,
                color = colors.onPrimaryContainer.copy(alpha = 0.85f),
            )
        }
    }
}

@Composable
fun PlaybackControlsRow(
    isPlaying: Boolean,
    isBuffering: Boolean = false,
    isShuffle: Boolean,
    repeatMode: RepeatMode,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    buttonHeight: Dp = 56.dp,
    shuffleRepeatSize: Dp = 42.dp,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var lastClickedButton by remember { mutableStateOf<String?>(null) }
    var triggerCount by remember { mutableLongStateOf(0L) }

    LaunchedEffect(triggerCount) {
        if (lastClickedButton != null) {
            delay(220L)
            lastClickedButton = null
        }
    }

    fun weightFor(button: String): Float =
        when (lastClickedButton) {
            button -> 1.25f
            null -> 1f
            else -> 0.72f
        }

    val prevWeight by animateFloatAsState(targetValue = weightFor("PREVIOUS"), animationSpec = tween(240, easing = FastOutSlowInEasing), label = "prevWeight")
    val playWeight by animateFloatAsState(targetValue = weightFor("PLAY_PAUSE"), animationSpec = tween(240, easing = FastOutSlowInEasing), label = "playWeight")
    val nextWeight by animateFloatAsState(targetValue = weightFor("NEXT"), animationSpec = tween(240, easing = FastOutSlowInEasing), label = "nextWeight")
    val playPauseCornerRadius by animateDpAsState(
        targetValue = if (isPlaying) 22.dp else 38.dp,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "playCornerDesk",
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(shuffleRepeatSize)
                    .clip(CircleShape)
                    .background(if (isShuffle) colors.primary else colors.onPrimary.copy(alpha = 0.45f))
                    .clickable(onClick = onToggleShuffle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MetrolistIconsRounded.Shuffle,
                contentDescription = if (isShuffle) "Shuffle: On" else "Shuffle: Off",
                tint = if (isShuffle) colors.onPrimary else colors.primary,
                modifier = Modifier.size(if (shuffleRepeatSize < 40.dp) 18.dp else 20.dp),
            )
        }

        Row(
            modifier = Modifier.weight(1f).height(buttonHeight),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier
                        .weight(prevWeight)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(colors.onPrimary)
                        .clickable {
                            lastClickedButton = "PREVIOUS"
                            triggerCount++
                            onPrev()
                        },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MetrolistIconsRounded.SkipPrevious,
                    contentDescription = "Previous song",
                    tint = colors.primary,
                    modifier = Modifier.size(if (buttonHeight < 50.dp) 24.dp else 28.dp),
                )
            }

            Box(
                modifier =
                    Modifier
                        .weight(playWeight * 1.35f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(playPauseCornerRadius))
                        .background(colors.primary)
                        .clickable {
                            lastClickedButton = "PLAY_PAUSE"
                            triggerCount++
                            onPlayPause()
                        },
                contentAlignment = Alignment.Center,
            ) {
                if (isBuffering) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(if (buttonHeight < 50.dp) 24.dp else 28.dp),
                        color = colors.onPrimary,
                        strokeWidth = 2.5.dp,
                    )
                } else {
                    Icon(
                        imageVector = if (isPlaying) MetrolistIconsRounded.Pause else MetrolistIconsRounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = colors.onPrimary,
                        modifier = Modifier.size(if (buttonHeight < 50.dp) 28.dp else 34.dp),
                    )
                }
            }

            Box(
                modifier =
                    Modifier
                        .weight(nextWeight)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(colors.onPrimary)
                        .clickable {
                            lastClickedButton = "NEXT"
                            triggerCount++
                            onNext()
                        },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MetrolistIconsRounded.SkipNext,
                    contentDescription = "Next song",
                    tint = colors.primary,
                    modifier = Modifier.size(if (buttonHeight < 50.dp) 24.dp else 28.dp),
                )
            }
        }

        val repeatLabel =
            when (repeatMode) {
                RepeatMode.ALL -> "Repeat: All"
                RepeatMode.ONE -> "Repeat: One"
                RepeatMode.OFF -> "Repeat: Off"
            }
        Box(
            modifier =
                Modifier
                    .size(shuffleRepeatSize)
                    .clip(CircleShape)
                    .background(if (repeatMode != RepeatMode.OFF) colors.primary else colors.onPrimary.copy(alpha = 0.45f))
                    .clickable(onClick = onCycleRepeat),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (repeatMode == RepeatMode.ONE) MetrolistIconsRounded.RepeatOne else MetrolistIconsRounded.Repeat,
                contentDescription = repeatLabel,
                tint = if (repeatMode != RepeatMode.OFF) colors.onPrimary else colors.primary,
                modifier = Modifier.size(if (shuffleRepeatSize < 40.dp) 18.dp else 20.dp),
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
                imageVector =
                    when {
                        volume <= 0.01f -> MetrolistIcons.AutoMirrored.Outlined.VolumeOff
                        volume < 0.5f -> MetrolistIcons.AutoMirrored.Outlined.VolumeDown
                        else -> MetrolistIcons.AutoMirrored.Outlined.VolumeUp
                    },
                contentDescription = if (volume <= 0.01f) "Unmute" else "Mute",
                tint = if (volume <= 0.01f) colors.error else colors.onPrimaryContainer.copy(alpha = 0.75f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
