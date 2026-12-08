/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Line look and entry point of the Android lyrics animation, ported to the
 * desktop client. The timings and values come from the Android lyric list:
 * a 750 ms alpha transition, an 800 ms scale transition, both on
 * FastOutSlowIn, 0.35 alpha for every line that is not the active one and a
 * distance-based scale for the lines around it.
 */

package com.piboh.axolotl.desktop.presentation.screens.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.piboh.axolotl.desktop.data.model.SyncedLine
import com.piboh.axolotl.desktop.data.model.SyncedWord
import com.piboh.axolotl.desktop.presentation.screens.player.lyricsanimation.AppleWordAnimation
import com.piboh.axolotl.desktop.presentation.screens.player.lyricsanimation.FixedMotionDurationScale
import com.piboh.axolotl.desktop.presentation.screens.player.lyricsanimation.WordTimestamp
import kotlinx.coroutines.withContext
import kotlin.math.max

/** Android's lyric list draws every line that is not the active one at this alpha. */
internal const val INACTIVE_LINE_ALPHA = 0.35f
internal const val ACTIVE_TRANSLATION_ALPHA = 0.5f

internal const val LINE_ALPHA_MS = 750
internal const val LINE_SCALE_MS = 800
private const val LINE_VISIBILITY_MS = 250

internal data class LyricLineLook(
    val alpha: Float,
    val translationAlpha: Float,
    val focusedAlpha: Float,
    val visibility: Float,
    val scale: Float
)

/**
 * Android interpolates a line between two looks with a FastOutSlowIn clock
 * instead of a spring, so a line reaches its target in a fixed time no matter
 * how many lines move at once.
 */
@Stable
internal class LyricLineLookState(initial: LyricLineLook) {
    private class Segment(
        val from: LyricLineLook,
        val to: LyricLineLook,
        val alphaMs: Int,
        val scaleMs: Int,
        val clock: Animatable<Float, AnimationVector1D>
    )

    private var segment by mutableStateOf(Segment(initial, initial, 1, 1, Animatable(0f)))

    private fun fraction(clockMs: Float, durationMs: Int): Float =
        FastOutSlowInEasing.transform((clockMs / durationMs.coerceAtLeast(1)).coerceIn(0f, 1f))

    private fun mix(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    val alpha: Float
        get() = segment.let { mix(it.from.alpha, it.to.alpha, fraction(it.clock.value, it.alphaMs)) }
    val translationAlpha: Float
        get() = segment.let {
            mix(it.from.translationAlpha, it.to.translationAlpha, fraction(it.clock.value, it.alphaMs))
        }
    val focusedAlpha: Float
        get() = segment.let { mix(it.from.focusedAlpha, it.to.focusedAlpha, fraction(it.clock.value, it.alphaMs)) }
    val visibility: Float
        get() = segment.let { mix(it.from.visibility, it.to.visibility, fraction(it.clock.value, LINE_VISIBILITY_MS)) }
    val scale: Float
        get() = segment.let { mix(it.from.scale, it.to.scale, fraction(it.clock.value, it.scaleMs)) }

    private fun current(): LyricLineLook =
        LyricLineLook(alpha, translationAlpha, focusedAlpha, visibility, scale)

    suspend fun animateTo(target: LyricLineLook, alphaMs: Int, scaleMs: Int) {
        if (segment.to == target) return
        val clock = Animatable(0f)
        segment = Segment(current(), target, alphaMs, scaleMs, clock)
        val total = max(max(alphaMs, scaleMs), LINE_VISIBILITY_MS)
        withContext(FixedMotionDurationScale) {
            clock.animateTo(total.toFloat(), tween(total, easing = LinearEasing))
        }
    }
}

/** Android's distance ladder for the lines above and below the active one. */
internal fun lyricLineScale(distance: Int, isActive: Boolean): Float = when {
    isActive -> 1f
    distance <= 1 -> 0.97f
    distance <= 3 -> 0.93f
    distance == 4 -> 0.90f
    else -> 0.85f
}

internal fun lyricMainStyle(fontSize: TextUnit, textAlign: TextAlign): TextStyle = TextStyle(
    fontSize = fontSize,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-0.5).sp,
    textAlign = textAlign,
    fontFeatureSettings = "liga 0"
)

/** Android timings are in seconds; the desktop model keeps milliseconds. */
internal fun syncedLineWords(line: SyncedLine, lineEndTimeMs: Long): List<WordTimestamp> {
    val words = line.words ?: return emptyList()
    return words.mapIndexed { index, word ->
        val startMs = word.time.toLong()
        val endMs = word.endTime?.toLong()
            ?: words.getOrNull(index + 1)?.time?.toLong()
            ?: lineEndTimeMs
        WordTimestamp(
            text = word.word,
            startTime = startMs / 1000.0,
            endTime = max(endMs, startMs + 1L) / 1000.0
        )
    }
}

/**
 * One synced lyric line, animated the way the Android lyric list animates it:
 * a fixed-time line look, and, when the line has word timings, the Apple
 * word-by-word wipe with its emphasis lift, rise, glow and scale.
 */
@Composable
internal fun AnimatedLyricLine(
    line: SyncedLine,
    isActive: Boolean,
    distance: Int,
    positionProvider: () -> Long,
    nextLineStartMs: Int,
    isPlaying: Boolean,
    fontSize: TextUnit,
    textAlign: TextAlign,
    lineColor: Color,
    accentColor: Color
) {
    val target = remember(isActive, distance) {
        LyricLineLook(
            alpha = if (isActive) 1f else INACTIVE_LINE_ALPHA,
            translationAlpha = if (isActive) ACTIVE_TRANSLATION_ALPHA else INACTIVE_LINE_ALPHA,
            focusedAlpha = INACTIVE_LINE_ALPHA,
            visibility = 1f,
            scale = lyricLineScale(distance, isActive)
        )
    }
    val look = remember(line) { LyricLineLookState(target) }
    LaunchedEffect(look, target) {
        look.animateTo(target, LINE_ALPHA_MS, LINE_SCALE_MS)
    }

    val words = remember(line, nextLineStartMs) {
        syncedLineWords(line, lineEndTimeMs = resolveLineEnd(line, nextLineStartMs))
    }
    val lineEndTimeMs = remember(line, nextLineStartMs) { resolveLineEnd(line, nextLineStartMs) }
    val textMeasurer = rememberTextMeasurer()
    val style = remember(fontSize, textAlign) { lyricMainStyle(fontSize, textAlign) }

    val colorForLine: () -> Color = remember(lineColor, look, words, isActive) {
        {
            val alpha = if (words.isNotEmpty() && isActive) look.focusedAlpha else look.alpha
            lineColor.copy(alpha = alpha)
        }
    }
    val focusedAlpha: () -> Float = remember(look) { { look.focusedAlpha } }

    if (words.isEmpty()) {
        Text(
            text = line.line,
            style = style,
            color = lineColor.copy(alpha = look.alpha),
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = look.scale
                    scaleY = look.scale
                }
        )
    } else {
        val appleWords = words
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = look.scale
                    scaleY = look.scale
                }
        ) {
            AppleWordAnimation(
                mainText = line.line,
                words = appleWords,
                isActiveLine = isActive,
                positionProvider = positionProvider,
                adjustedEndTimeMs = lineEndTimeMs,
                lyricStyle = style,
                lineColor = colorForLine,
                expressiveAccent = accentColor,
                isBackground = false,
                focusedAlpha = focusedAlpha,
                alignment = textAlign,
                textMeasurer = textMeasurer,
                isPlaying = isPlaying
            )
        }
    }
}

internal fun resolveLineEnd(line: SyncedLine, nextLineStartMs: Int): Long {
    val lastWordStart = line.words?.maxOfOrNull { it.time.toLong() } ?: line.time.toLong()
    return if (nextLineStartMs > 0) max(nextLineStartMs.toLong(), lastWordStart + 1L) else lastWordStart + 5000L
}
