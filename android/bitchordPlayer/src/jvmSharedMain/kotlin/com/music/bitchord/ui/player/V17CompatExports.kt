package com.music.bitchord.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.playback.PlaybackPosition
import dev.chrisbanes.haze.HazeState

/**
 * Public edge of the imported BitChord v17 parts that the Convx-shaped host
 * screen reuses: the bottom action row, its output caption and sheet, and the
 * animated lyrics panel.
 */
@Composable
fun V17ActionRow(
    lyricsOpen: Boolean,
    queueOpen: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    autoplayEnabled: Boolean,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoplay: () -> Unit,
    onOpenOutput: () -> Unit,
    onListenTogether: () -> Unit,
    onOpenListenTogetherMembers: () -> Unit,
    deviceCaption: (@Composable () -> Unit)? = null,
) {
    PlayerActionRow(
        lyricsOpen = lyricsOpen,
        queueOpen = queueOpen,
        shuffleEnabled = shuffleEnabled,
        repeatMode = repeatMode,
        autoplayEnabled = autoplayEnabled,
        onToggleLyrics = onToggleLyrics,
        onToggleQueue = onToggleQueue,
        onToggleShuffle = onToggleShuffle,
        onCycleRepeat = onCycleRepeat,
        onToggleAutoplay = onToggleAutoplay,
        onOpenOutput = onOpenOutput,
        onListenTogether = onListenTogether,
        onOpenListenTogetherMembers = onOpenListenTogetherMembers,
        deviceCaption = deviceCaption,
    )
}

/** The output device's name under its glyph, as the imported row draws it. */
@Composable
fun V17DeviceCaption(
    accountName: String?,
    onOpenOutput: () -> Unit,
    onOpenMembers: () -> Unit,
) {
    OutputCaption(
        accountName = accountName,
        onOpenOutput = onOpenOutput,
        onOpenMembers = onOpenMembers,
    )
}

/** The audio output sheet the imported player opens from the output glyph. */
@Composable
fun V17AudioOutputSheet(
    hazeState: HazeState,
    accountName: String?,
    onDismiss: () -> Unit,
    onToggleCanvas: () -> Unit,
    canvasOnCellular: Boolean,
    onToggleCanvasCellular: () -> Unit,
    canvasSettings: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
) {
    var pipelineOpen by remember { mutableStateOf(false) }
    AudioOutputSheet(
        hazeState = hazeState,
        accountName = accountName,
        onDismiss = onDismiss,
        onOpenPipeline = { pipelineOpen = true },
        onOpenCast = {},
        onToggleCanvas = onToggleCanvas,
        canvasOnCellular = canvasOnCellular,
        onToggleCanvasCellular = onToggleCanvasCellular,
        canvasSettings = canvasSettings,
    )
    if (pipelineOpen) {
        AudioPipelineDialog(
            hazeState = hazeState,
            isPlaying = true,
            onDismiss = { pipelineOpen = false },
        )
    }
}

@Composable
fun V17LyricsPanel(
    lines: List<LyricLine>,
    trackKey: String,
    position: PlaybackPosition,
    isPlaying: Boolean,
    onSeekToLine: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val playhead = rememberLyricPlayhead(position)
    LyricsPanel(
        lines = lines,
        trackKey = trackKey,
        playhead = playhead,
        looking = false,
        isPlaying = isPlaying,
        onSeekToLine = onSeekToLine,
        controlsOpen = true,
        onRevealControls = {},
        onHideControls = {},
        centerFocus = true,
        modifier = modifier,
    )
}
