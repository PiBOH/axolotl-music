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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.state.content.ArtistState
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.components.AsyncImage
import com.metrolist.desktop.utils.ComposeTrayManager
import com.metrolist.shared.model.RepeatMode
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.icons.MetrolistIconsRounded
import com.metrolist.shared.utils.formatDuration

/**
 * The desktop edition's windowed player, imported from before the rebase: the
 * small always-on-top window that shows the current track and its controls.
 * Settings > Player style can switch it back to the base's mini window.
 */
@Composable
fun AxolotlWindowedPlayer(
    modifier: Modifier = Modifier,
    isPinned: Boolean = true,
    onTogglePin: () -> Unit = {},
) {
    val song = PlayerState.currentTrack ?: return
    val colors = MaterialTheme.colorScheme
    val positionState = PlayerState.playbackPosition.collectAsState()
    val duration by PlayerState.playbackDuration.collectAsState()
    val isPlaying = PlayerState.isPlaying
    val isBuffering = PlayerState.isPlaybackLoading
    val isFavorite = PlayerState.isLiked(song.id)
    val isShuffle = PlayerState.shuffleEnabled
    val repeatMode = PlayerState.repeatMode
    val artistId = song.artists.firstNotNullOfOrNull { it.id }
    val artist = song.artists.joinToString(", ") { it.name }
    val expandPlayer: () -> Unit = {
        PlayerState.showMiniplayer = false
        PlayerState.enterExpanded()
        ComposeTrayManager.showWindow()
    }

    val playPauseCorner by animateDpAsState(
        targetValue = if (isPlaying) 10.dp else 20.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "AxolotlWindowedPlayPauseCorner",
    )

    Surface(modifier = modifier.fillMaxSize().testTag("axolotl-windowed-player"), color = colors.primaryContainer) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    url = PlayerState.currentArtworkUrl.orEmpty(),
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)),
                    shape = RoundedCornerShape(8.dp),
                    artworkPreview = PlayerState.artworkPreview,
                )

                Spacer(modifier = Modifier.width(10.dp))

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
                                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                                    expandPlayer()
                                },
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onPrimaryContainer.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier =
                            Modifier.clickable(
                                enabled = artistId != null,
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                            ) {
                                artistId?.let {
                                    ArtistState.fetchArtistData(it)
                                    ComposeTrayManager.showWindow()
                                }
                            },
                    )
                }

                IconButton(onClick = { PlayerState.toggleLike(song) }, modifier = Modifier.size(30.dp)) {
                    Icon(
                        imageVector = if (isFavorite) MetrolistIconsRounded.Favorite else MetrolistIconsRounded.FavoriteBorder,
                        contentDescription = null,
                        tint = if (isFavorite) colors.primary else colors.onPrimaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp),
                    )
                }

                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier.size(30.dp).testTag("axolotl-windowed-pin"),
                ) {
                    Icon(
                        MetrolistIcons.Filled.PushPin,
                        contentDescription = if (isPinned) "Always on Top: ON" else "Always on Top: OFF",
                        tint = if (isPinned) colors.primary else colors.onPrimaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.size(18.dp),
                    )
                }

                IconButton(
                    onClick = {
                        PlayerState.showMiniplayer = false
                        ComposeTrayManager.showWindow()
                    },
                    modifier = Modifier.size(30.dp),
                ) {
                    Icon(
                        MetrolistIcons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Restore Full Player",
                        tint = colors.onPrimaryContainer.copy(alpha = 0.75f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                AxolotlWavySlider(
                    value = 0f,
                    valueProvider = {
                        if (duration > 0L) {
                            (positionState.value.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                    },
                    onValueChange = { fraction -> PlayerState.seekToPosition((fraction * duration).toLong()) },
                    isPlaying = isPlaying,
                    modifier = Modifier.fillMaxWidth(),
                    activeTrackColor = colors.primary,
                    inactiveTrackColor = colors.onPrimaryContainer.copy(alpha = 0.2f),
                    thumbColor = colors.primary,
                    strokeWidth = 3.dp,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    AxolotlSeekPositionText(
                        positionState = positionState,
                        scrubFraction = null,
                        duration = duration,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onPrimaryContainer.copy(alpha = 0.75f),
                    )
                    Text(
                        text = formatDuration(duration),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onPrimaryContainer.copy(alpha = 0.75f),
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { PlayerState.toggleShuffle() }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        MetrolistIconsRounded.Shuffle,
                        contentDescription = null,
                        tint = if (isShuffle) colors.primary else colors.onPrimaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp),
                    )
                }

                Row(
                    modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        onClick = { PlayerState.skipPrevious() },
                        shape = RoundedCornerShape(12.dp),
                        color = colors.onPrimary,
                        contentColor = colors.primary,
                        modifier = Modifier.weight(1f).height(38.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                MetrolistIconsRounded.SkipPrevious,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Surface(
                        onClick = { PlayerState.togglePlay() },
                        shape = RoundedCornerShape(playPauseCorner),
                        color = colors.primary,
                        contentColor = colors.onPrimary,
                        modifier = Modifier.weight(1.3f).height(38.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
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

                    Surface(
                        onClick = { PlayerState.skipNext() },
                        shape = RoundedCornerShape(12.dp),
                        color = colors.onPrimary,
                        contentColor = colors.primary,
                        modifier = Modifier.weight(1f).height(38.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                MetrolistIconsRounded.SkipNext,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                IconButton(onClick = { PlayerState.cycleRepeatMode() }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        if (repeatMode == RepeatMode.ONE) MetrolistIconsRounded.RepeatOne else MetrolistIconsRounded.Repeat,
                        contentDescription = null,
                        tint = if (repeatMode != RepeatMode.OFF) colors.primary else colors.onPrimaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
