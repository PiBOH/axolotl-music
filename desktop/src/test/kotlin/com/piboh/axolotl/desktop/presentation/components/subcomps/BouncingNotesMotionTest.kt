package com.piboh.axolotl.desktop.presentation.components.subcomps

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers

/**
 * The notes are an animation, so the check is the pixels: two frames of the real
 * canvas a few hundred milliseconds apart have to differ while the track plays,
 * and have to be identical while it is paused.
 *
 * No window opens and no pointer is moved; the scene is rendered offscreen.
 */
class BouncingNotesMotionTest {

    private fun frames(isPlaying: Boolean): Pair<IntArray, IntArray> {
        val scene = ImageComposeScene(
            width = 200,
            height = 80,
            density = Density(1f),
            coroutineContext = Dispatchers.Default
        ) {
            BouncingNotes(color = Color.Black, isPlaying = isPlaying)
        }
        return try {
            val first = scene.render(0L).toComposeImageBitmap().toPixelMap().buffer
            // The ticker inside the canvas samples wall time, so the wait is real.
            Thread.sleep(500L)
            val second = scene.render(500_000_000L).toComposeImageBitmap().toPixelMap().buffer
            first to second
        } finally {
            scene.close()
        }
    }

    @Test
    fun theNotesMoveWhileTheTrackPlays() {
        val (first, second) = frames(isPlaying = true)
        val painted = first.count { it != 0 }
        val moved = first.indices.count { first[it] != second[it] }
        println("[lyrics] playing: $painted painted pixels, $moved changed between two frames")

        assertTrue(painted > 100, "the canvas has to paint the notes, not an empty frame")
        assertTrue(
            moved > 50,
            "the notes must bounce between two frames of a playing track (changed: $moved)"
        )
        assertFalse(first.contentEquals(second))
    }

    @Test
    fun theNotesHoldTheirFrameWhilePaused() {
        val (first, second) = frames(isPlaying = false)

        val painted = first.count { it != 0 }
        println("[lyrics] paused: $painted painted pixels, identical frames=${first.contentEquals(second)}")

        assertTrue(painted > 100, "a paused track still shows the notes")
        assertTrue(
            first.contentEquals(second),
            "a paused track must leave the notes on one frame"
        )
    }
}
