package com.metrolist.desktop.ui.components.axolotl

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.components.DesktopLyricsContent
import com.metrolist.desktop.ui.components.DesktopQueueContent
import com.metrolist.desktop.ui.components.SleepTimerDialog
import com.metrolist.desktop.ui.components.rememberMetroEqProfilePicker
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.now_playing
import com.metrolist.shared.generated.resources.playback_speed
import com.metrolist.shared.generated.resources.tempo_and_pitch
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.TempoPitchControls
import com.metrolist.shared.ui.equalizer.EqualizerDialog
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.icons.MetrolistIconsFilled
import com.metrolist.shared.ui.icons.MetrolistIconsRounded
import org.jetbrains.compose.resources.stringResource

/**
 * The desktop edition's full player, imported from before the rebase: the
 * expressive hero card, the lyrics panel and the queue panel. It is the
 * default full player; Settings > Player style can switch it back to the
 * base's fullscreen player.
 */
@Composable
fun AxolotlPlayerScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val song = PlayerState.currentTrack
    if (song == null) {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    val colors = MaterialTheme.colorScheme
    var showQueue by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var showAudioDevice by remember { mutableStateOf(false) }
    var showSpeed by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val speed by PlayerState.player.playbackSpeed.collectAsState()
    val pitch by PlayerState.player.playbackPitch.collectAsState()
    val varispeed = Settings.shared.varispeed

    LaunchedEffect(song.id) { focusRequester.requestFocus() }

    Surface(
        modifier =
            modifier
                .fillMaxSize()
                .testTag("axolotl-full-player")
                .focusRequester(focusRequester)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { focusRequester.requestFocus() },
        color = colors.surface,
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(42.dp)
                            .background(colors.surfaceContainerHighest, CircleShape)
                            .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        MetrolistIconsRounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = colors.onSurface,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Text(
                    text = stringResource(Res.string.now_playing),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )

                Spacer(modifier = Modifier.weight(1f))

                HeaderAction(
                    icon = MetrolistIcons.Outlined.Equalizer,
                    description = "Equalizer",
                    tag = "axolotl-full-equalizer",
                    active = false,
                    onClick = { showEqualizer = true },
                )
                HeaderAction(
                    icon = MetrolistIcons.AutoMirrored.Filled.VolumeUp,
                    description = "Audio Output Device",
                    tag = "axolotl-full-audio-device",
                    active = false,
                    onClick = { showAudioDevice = true },
                )
                HeaderAction(
                    icon = MetrolistIconsFilled.Speed,
                    description = if (speed == 1f) "Playback Speed" else "Speed: ${speed}x",
                    tag = "axolotl-full-speed",
                    active = speed != 1f,
                    onClick = { showSpeed = true },
                )
                HeaderAction(
                    icon = MetrolistIcons.Outlined.Bedtime,
                    description = if (PlayerState.sleepTimerEnabled) "Sleep Timer: Active" else "Sleep Timer",
                    tag = "axolotl-full-sleep",
                    active = PlayerState.sleepTimerEnabled,
                    onClick = { showSleepTimer = true },
                )
                HeaderAction(
                    icon = MetrolistIconsFilled.PictureInPicture,
                    description = "Miniplayer",
                    tag = "axolotl-full-pip",
                    active = false,
                    onClick = { PlayerState.showMiniplayer = true },
                )
                HeaderAction(
                    icon = MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
                    description = "Queue",
                    tag = "axolotl-full-queue",
                    active = showQueue,
                    onClick = { showQueue = !showQueue },
                )
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val wide = maxWidth >= 1000.dp
                val queueWidth = if (maxWidth < 1200.dp) 320.dp else 360.dp

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = colors.primaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            AxolotlHeroPlayer(modifier = Modifier.fillMaxWidth())
                        }

                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = colors.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth().weight(1f),
                        ) {
                            DesktopLyricsContent(
                                onClose = {},
                                colorScheme = colors,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    if (wide && showQueue) {
                        Surface(
                            modifier = Modifier.width(queueWidth).fillMaxHeight(),
                            color = colors.surfaceContainerLow,
                            shape = RoundedCornerShape(24.dp),
                        ) {
                            DesktopQueueContent(
                                onDismiss = { showQueue = false },
                                colorScheme = colors,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }

                if (!wide && showQueue) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = colors.surfaceContainerLow,
                        shape = RoundedCornerShape(24.dp),
                    ) {
                        DesktopQueueContent(
                            onDismiss = { showQueue = false },
                            colorScheme = colors,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }

    if (showEqualizer) {
        EqualizerDialog(
            onDismiss = { showEqualizer = false },
            rememberProfilePicker = { onPicked -> rememberMetroEqProfilePicker(onPicked) },
        )
    }
    if (showAudioDevice) {
        AudioOutputDeviceDialog(onDismiss = { showAudioDevice = false })
    }
    if (showSleepTimer) {
        SleepTimerDialog(onDismiss = { showSleepTimer = false })
    }
    if (showSpeed) {
        AlertDialog(
            onDismissRequest = { showSpeed = false },
            modifier = Modifier.testTag("axolotl-speed-dialog"),
            title = { Text(stringResource(if (varispeed) Res.string.playback_speed else Res.string.tempo_and_pitch)) },
            text = {
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { value ->
                            TextButton(
                                onClick = { PlayerState.setPlaybackSpeed(value) },
                                modifier = Modifier.testTag("axolotl-speed-${value}x"),
                            ) { Text("${value}x") }
                        }
                    }
                    TempoPitchControls(
                        speed = speed,
                        pitch = pitch,
                        onSpeedChange = PlayerState::setPlaybackSpeed,
                        onPitchChange = PlayerState::setPlaybackPitch,
                        speedEnabled = true,
                        varispeed = varispeed,
                        onDone = { showSpeed = false },
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showSpeed = false }) { Text("Done") } },
        )
    }
}

@Composable
private fun HeaderAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tag: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    IconButton(
        onClick = onClick,
        modifier =
            Modifier
                .padding(start = 6.dp)
                .size(42.dp)
                .background(if (active) colors.primary else colors.surfaceContainerHighest, CircleShape)
                .testTag(tag),
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = if (active) colors.onPrimary else colors.onSurface,
            modifier = Modifier.size(20.dp),
        )
    }
}
