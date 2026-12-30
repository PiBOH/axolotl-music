package com.metrolist.desktop.ui.components.axolotl

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.desktop.state.playback.LyricsState
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.components.DesktopLyricsContent
import com.metrolist.desktop.ui.components.LyricsActionsMenuCard
import com.metrolist.desktop.ui.components.SleepTimerDialog
import com.metrolist.desktop.ui.components.rememberMetroEqProfilePicker
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.lyrics_menu
import com.metrolist.shared.generated.resources.now_playing
import com.metrolist.shared.generated.resources.playback_speed
import com.metrolist.shared.generated.resources.tempo_and_pitch
import com.metrolist.shared.model.LyricsProvider
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.TempoPitchControls
import com.metrolist.shared.ui.components.lyrics.LyricsOffsetEditor
import com.metrolist.shared.ui.equalizer.EqualizerDialog
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.icons.MetrolistIconsFilled
import com.metrolist.shared.ui.icons.MetrolistIconsOutlined
import com.metrolist.shared.ui.icons.MetrolistIconsRounded
import org.jetbrains.compose.resources.stringResource

private val outerCorner = 26.dp
private val innerCorner = 4.dp
private val buttonGap = 4.dp
private val buttonSize = 42.dp

/**
 * The desktop edition's full player, cloned from the beta9 freeze release:
 * the header actions, the expressive hero card and lyrics on the left, and the
 * reorderable "Up next" queue panel docked on the right (a full panel below
 * 800 dp).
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
    val queueState by PlayerState.queue.state.collectAsState()
    var showQueue by remember { mutableStateOf(true) }
    var queueExpanded by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var showAudioDevice by remember { mutableStateOf(false) }
    var showSpeed by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val speed by PlayerState.player.playbackSpeed.collectAsState()
    val pitch by PlayerState.player.playbackPitch.collectAsState()
    val varispeed = Settings.shared.varispeed
    val equalizerEnabled = Settings.shared.equalizerEnabled
    var rememberForTrack by remember(song.id) { mutableStateOf(song.id in Settings.shared.songTempoPitch) }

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
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isCompactLayout = maxWidth < 800.dp

            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(buttonSize)
                                .background(colors.surfaceContainerHighest, CircleShape)
                                .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MetrolistIconsRounded.KeyboardArrowDown,
                            contentDescription = "Collapse player",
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

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HeaderActionButton(
                            icon = MetrolistIconsFilled.PictureInPicture,
                            description = "Miniplayer",
                            tag = "axolotl-full-pip",
                            active = false,
                            shape = CircleShape,
                            onClick = { PlayerState.showMiniplayer = true },
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        HeaderActionButton(
                            icon = MetrolistIconsOutlined.Equalizer,
                            description = "Equalizer",
                            tag = "axolotl-full-equalizer",
                            active = equalizerEnabled,
                            shape = RoundedCornerShape(topStart = outerCorner, bottomStart = outerCorner, topEnd = innerCorner, bottomEnd = innerCorner),
                            onClick = { showEqualizer = true },
                        )

                        Spacer(modifier = Modifier.width(buttonGap))

                        HeaderActionButton(
                            icon = MetrolistIcons.AutoMirrored.Outlined.VolumeUp,
                            description = "Audio Output Device",
                            tag = "axolotl-full-audio-device",
                            active = false,
                            shape = RoundedCornerShape(innerCorner),
                            onClick = { showAudioDevice = true },
                        )

                        Spacer(modifier = Modifier.width(buttonGap))

                        HeaderActionButton(
                            icon = MetrolistIconsFilled.Speed,
                            description = if (speed == 1f) "Playback Speed" else "Speed: ${speed}x",
                            tag = "axolotl-full-speed",
                            active = speed != 1f,
                            shape = RoundedCornerShape(innerCorner),
                            onClick = { showSpeed = true },
                        )

                        Spacer(modifier = Modifier.width(buttonGap))

                        HeaderActionButton(
                            icon = MetrolistIconsOutlined.Bedtime,
                            description = if (PlayerState.sleepTimerEnabled) "Sleep Timer: Active" else "Sleep Timer",
                            tag = "axolotl-full-sleep",
                            active = PlayerState.sleepTimerEnabled,
                            shape =
                                if (isCompactLayout) {
                                    RoundedCornerShape(innerCorner)
                                } else {
                                    RoundedCornerShape(topStart = innerCorner, bottomStart = innerCorner, topEnd = outerCorner, bottomEnd = outerCorner)
                                },
                            onClick = { showSleepTimer = true },
                        )

                        if (isCompactLayout) {
                            Spacer(modifier = Modifier.width(buttonGap))
                        }

                        AxolotlQueueToggleButton(
                            visible = true,
                            isQueueOpen = if (isCompactLayout) queueExpanded else showQueue,
                            queueCount = queueState.entries.size,
                            onClick = {
                                if (isCompactLayout) {
                                    queueExpanded = !queueExpanded
                                } else {
                                    showQueue = !showQueue
                                }
                            },
                            modifier = Modifier.testTag("axolotl-full-queue"),
                            showLabel = !isCompactLayout,
                            shape = RoundedCornerShape(topStart = innerCorner, bottomStart = innerCorner, topEnd = outerCorner, bottomEnd = outerCorner),
                            height = buttonSize,
                            containerColor = colors.surfaceContainerHighest,
                            contentColor = colors.onSurface,
                        )
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize().weight(1f).clipToBounds(),
                ) {
                    val queueWidth = if (maxWidth < 960.dp) 320.dp else 360.dp
                    val paneGap = if (maxWidth < 900.dp) 12.dp else 20.dp
                    val heroRadius = if (maxWidth < 900.dp) 22.dp else 28.dp

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(paneGap),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(paneGap),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(heroRadius),
                                color = colors.primaryContainer,
                                modifier = Modifier.fillMaxWidth().wrapContentHeight(),
                            ) {
                                AxolotlHeroPlayer(modifier = Modifier.fillMaxWidth())
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                color = colors.surfaceContainerLow,
                                shape = RoundedCornerShape(24.dp),
                            ) {
                                AxolotlLyricsPanel(modifier = Modifier.fillMaxSize())
                            }
                        }

                        if (!isCompactLayout && showQueue) {
                            Surface(
                                modifier = Modifier.width(queueWidth).fillMaxHeight(),
                                color = colors.surfaceContainerLow,
                                shape = RoundedCornerShape(24.dp),
                            ) {
                                AxolotlQueuePanel(modifier = Modifier.fillMaxSize())
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = isCompactLayout && queueExpanded,
                        enter = slideInHorizontally(animationSpec = tween(320)) { it } + fadeIn(tween(200)),
                        exit = slideOutHorizontally(animationSpec = tween(260)) { it } + fadeOut(tween(180)),
                        modifier = Modifier.fillMaxSize().background(colors.surface),
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = colors.surfaceContainerLow,
                            shape = RoundedCornerShape(24.dp),
                        ) {
                            AxolotlQueuePanel(isFullPanel = true, modifier = Modifier.fillMaxSize())
                        }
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
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Remember for this track", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = rememberForTrack,
                            onCheckedChange = { checked ->
                                rememberForTrack = checked
                                if (checked) {
                                    Settings.shared.setSongTempoPitch(song.id, speed, pitch)
                                } else {
                                    Settings.shared.clearSongTempoPitch(song.id)
                                }
                            },
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSpeed = false }) { Text("Done") } },
        )
    }
}

@Composable
private fun HeaderActionButton(
    icon: ImageVector,
    description: String,
    tag: String,
    active: Boolean,
    shape: Shape,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    FilledIconButton(
        onClick = onClick,
        shape = shape,
        colors =
            IconButtonDefaults.filledIconButtonColors(
                containerColor = if (active) colors.primary else colors.surfaceContainerHighest,
                contentColor = if (active) colors.onPrimary else colors.onSurface,
            ),
        modifier = Modifier.size(buttonSize).testTag(tag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun AxolotlLyricsPanel(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val currentSongId = PlayerState.currentTrack?.id
    var showLyricsMenu by remember { mutableStateOf(false) }

    LaunchedEffect(
        currentSongId,
        Settings.shared.lyricsProviderOrder,
        Settings.shared.lyricsEnabledProviders,
        Settings.shared.lyricsYoutubeCaptionsEnabled,
    ) {
        if (currentSongId != null) {
            PlayerState.currentTrack?.let { track ->
                val currentProvider =
                    LyricsState.currentLyricsProvider?.let {
                        LyricsProvider.parseTokenFromSettings(it)
                    }
                val isCurrentProviderDisabled =
                    currentProvider in LyricsProvider.userConfigurable &&
                        currentProvider !in LyricsState.lyricsEnabledProviders
                LyricsState.fetchLyrics(track, skipCache = isCurrentProviderDisabled)
            }
        }
    }

    val isMatchingTrack = currentSongId != null && currentSongId == LyricsState.currentLyricsSongId
    val lyricsSource = if (isMatchingTrack) LyricsState.currentLyricsProvider else null
    val synced = isMatchingTrack && LyricsState.currentLyricsEntries.any { it.time > 0L }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = MetrolistIconsOutlined.Lyrics,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = stringResource(Res.string.lyrics),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )
                if (!lyricsSource.isNullOrBlank()) {
                    Text(
                        text = "$lyricsSource · ${if (synced) "synced" else "plain"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(start = 2.dp),
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { showLyricsMenu = !showLyricsMenu },
                    modifier = Modifier.size(40.dp).testTag("axolotl-lyrics-menu-button"),
                ) {
                    Icon(
                        imageVector = MetrolistIconsOutlined.MoreVert,
                        contentDescription = stringResource(Res.string.lyrics_menu),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                LyricsActionsMenuCard(
                    expanded = showLyricsMenu,
                    colorScheme = colors,
                    onDismiss = { showLyricsMenu = false },
                    onShowLyricsOffset = {
                        showLyricsMenu = false
                        LyricsState.showLyricsOffsetEditor = true
                    },
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.fillMaxWidth(),
            color = colors.outlineVariant.copy(alpha = 0.25f),
        )

        Box(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
            DesktopLyricsContent(
                textColor = colors.onSurface,
                isVisible = true,
            )
            if (showLyricsMenu) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                            ) { showLyricsMenu = false },
                )
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = LyricsState.showLyricsOffsetEditor,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            LyricsOffsetEditor(
                offsetMs = LyricsState.currentLyricsOffsetMs,
                onOffsetChange = { offset -> LyricsState.updateLyricsOffset(offset) },
                onDone = { LyricsState.showLyricsOffsetEditor = false },
                contentColor = colors.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}
