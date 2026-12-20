package com.piboh.axolotl.desktop.presentation.screens.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers

import com.piboh.axolotl.desktop.data.model.Lyrics
import com.piboh.axolotl.desktop.data.model.SyncedLine
import com.piboh.axolotl.desktop.data.model.SyncedWord
import com.piboh.axolotl.desktop.ui.theme.AxolotlTheme

/**
 * The word animation follows the audio, so the check is the pixels: the same
 * line drawn early in the line and late in the line has to look different, and
 * a still position has to settle on one frame.
 *
 * No window opens; the scene is rendered offscreen.
 */
class LyricsWordWipeTest {

    private val lyrics = Lyrics(
        synced = listOf(
            SyncedLine(
                time = 0,
                line = "hold on to the sound",
                words = listOf(
                    SyncedWord(time = 0, word = "hold"),
                    SyncedWord(time = 600, word = " on"),
                    SyncedWord(time = 1_200, word = " to"),
                    SyncedWord(time = 1_800, word = " the"),
                    SyncedWord(time = 2_400, word = " sound")
                )
            ),
            SyncedLine(time = 6_000, line = "")
        )
    )

    private fun withScene(block: (render: (Long) -> IntArray) -> Unit) {
        var positionMs by mutableStateOf(0L)
        val scene = ImageComposeScene(
            width = 420,
            height = 240,
            density = Density(1f),
            coroutineContext = Dispatchers.Default
        ) {
            AxolotlTheme {
                Box(modifier = Modifier.size(420.dp, 240.dp)) {
                    LyricsView(
                        lyrics = lyrics,
                        currentPositionMs = positionMs,
                        isPlaying = false,
                        onSeekToMs = {}
                    )
                }
            }
        }
        try {
            var nanos = 0L
            val render: (Long) -> IntArray = { targetPosition ->
                positionMs = targetPosition
                var frame = IntArray(0)
                // 800 ms of frames: the line transitions finish inside this
                // window, so the last frame is the look the line settles on.
                repeat(40) {
                    frame = scene.render(nanos).toComposeImageBitmap().toPixelMap().buffer
                    nanos += 20_000_000L
                }
                frame
            }
            block(render)
        } finally {
            scene.close()
        }
    }

    @Test
    fun theWordWipeMovesWithThePlaybackPosition() {
        withScene { render ->
            val early = render(250L)
            val late = render(2_900L)

            val painted = early.count { it != 0 }
            val changed = early.indices.count { early[it] != late[it] }
            println("[lyrics] word wipe: $painted painted pixels, $changed changed between 250 ms and 2900 ms")

            assertTrue(painted > 200, "the line has to be painted, not an empty frame")
            assertTrue(changed > 40, "the sung part of the line must move with the position (changed: $changed)")
            assertFalse(early.contentEquals(late))
        }
    }

    @Test
    fun theSamePositionSettlesOnOneFrame() {
        var positionMs by mutableStateOf(0L)
        val scene = ImageComposeScene(
            width = 420,
            height = 240,
            density = Density(1f),
            coroutineContext = Dispatchers.Default
        ) {
            AxolotlTheme {
                Box(modifier = Modifier.size(420.dp, 240.dp)) {
                    LyricsView(
                        lyrics = lyrics,
                        currentPositionMs = positionMs,
                        isPlaying = false,
                        onSeekToMs = {}
                    )
                }
            }
        }
        try {
            positionMs = 1_300L
            val frames = mutableListOf<IntArray>()
            var nanos = 0L
            repeat(150) {
                frames += scene.render(nanos).toComposeImageBitmap().toPixelMap().buffer
                nanos += 20_000_000L
            }
            val changedNow = frames[148].indices.count { frames[148][it] != frames[149][it] }
            val changedEarly = frames[0].indices.count { frames[0][it] != frames[1][it] }
            println("[lyrics] still position: $changedEarly changed between the first frames, $changedNow at the end")
            assertTrue(changedNow == 0, "a still position must settle on one frame (changed: $changedNow)")
        } finally {
            scene.close()
        }
    }
}
