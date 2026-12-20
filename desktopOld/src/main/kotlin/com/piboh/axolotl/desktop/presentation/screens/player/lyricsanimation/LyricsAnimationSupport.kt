/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Ported to the Axolotl Music desktop client from the Android lyrics engine.
 * Only the platform glue lives here: the model and the two lookups that the
 * Android module kept next to the renderer.
 */

package com.piboh.axolotl.desktop.presentation.screens.player.lyricsanimation

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp

/** Same value as the Android lyric line padding, used by the syllable mask. */
internal val LYRICS_LINE_HORIZONTAL_PADDING = 12.dp

/** The glyph masks pick an opaque bitmap on desktop, as the Android cache does. */
internal const val isDesktop: Boolean = true

/** Android models word timings in seconds; the desktop lyrics are in milliseconds. */
data class WordTimestamp(
    val text: String,
    val startTime: Double,
    val endTime: Double,
    val hasTrailingSpace: Boolean = true,
    val isBackground: Boolean = false,
    val isLineTimed: Boolean = false,
)

/** Index of the first deadline after [positionMs]; the engine walks syllables with it. */
internal fun nextLyricsDeadlineIndex(
    deadlines: List<Long>,
    positionMs: Long,
): Int {
    val index = deadlines.binarySearch(positionMs)
    return if (index >= 0) index + 1 else -index - 1
}

/** Bitmaps are read back by the glyph mask cache; nothing to pin on the JVM. */
internal fun ImageBitmap.markPixelsImmutable() = Unit
