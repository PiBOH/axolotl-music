package com.piboh.axolotl.desktop.compose

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertTrue

import com.piboh.axolotl.desktop.data.model.Song
import com.piboh.axolotl.desktop.presentation.screens.MainAppScaffold
import com.piboh.axolotl.desktop.ui.theme.AxolotlTheme

/**
 * The bottom bar is the shell's only statement about playback, so it must say
 * what the engine is doing from the first second of a track, and its controls
 * must take the first click a window receives.
 */
@OptIn(ExperimentalTestApi::class)
class PlaybackBarStateTest {

    private fun waitUntilMillis(deadlineMillis: Long = 15_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + deadlineMillis
        while (!condition() && System.currentTimeMillis() < deadline) {
            Thread.sleep(20)
        }
    }

    private fun playingSong(harness: DesktopUiHarness): Song {
        val song = DesktopUiHarness.song(
            id = "bar-song",
            title = "Bar Song",
            lastPlayedTimestamp = System.currentTimeMillis(),
            path = "C:/fixture/bar.mp3"
        )
        harness.viewModel.playSongs(listOf(song), 0)
        waitUntilMillis { harness.viewModel.currentSong.value?.id == song.id }
        return song
    }

    @Test
    fun theBarLeavesThePausedStateWhenATrackStarts() {
        val harness = DesktopUiHarness()
        try {
            runComposeUiTest {
                val song = playingSong(harness)
                setContent {
                    AxolotlTheme {
                        MainAppScaffold(viewModel = harness.viewModel)
                    }
                }

                // The state the bar draws and the state the engine holds are one.
                waitUntil(timeoutMillis = 20_000) { harness.viewModel.playerInfo.value.isPlaying }
                waitForIdle()

                onNodeWithTag("mini-bar-play-pause-icon", useUnmergedTree = true)
                    .assertContentDescriptionEquals("Pause")
                println(
                    "[UI] bar after start isPlaying=${harness.viewModel.playerInfo.value.isPlaying} " +
                        "song=${song.id} engine=${harness.engine.playCalls}"
                )
            }
        } finally {
            harness.close()
        }
    }

    @Test
    fun theFirstClickOnTheBarControlReachesThePlayer() {
        val harness = DesktopUiHarness()
        try {
            runComposeUiTest {
                playingSong(harness)
                // Start from a paused bar, so the click has a state change to make.
                waitUntil(timeoutMillis = 20_000) { harness.viewModel.playerInfo.value.isPlaying }
                harness.viewModel.togglePlayPause()
                waitUntilMillis { !harness.viewModel.playerInfo.value.isPlaying }
                assertTrue(!harness.viewModel.playerInfo.value.isPlaying, "the bar starts paused")

                setContent {
                    AxolotlTheme {
                        MainAppScaffold(viewModel = harness.viewModel)
                    }
                }
                waitForIdle()

                // The first pointer event this scene ever sees is the click on the
                // control: nothing above it may take it first.
                onNodeWithTag("mini-bar-play-pause").performClick()
                waitUntil(timeoutMillis = 20_000) { harness.viewModel.playerInfo.value.isPlaying }
                assertTrue(
                    harness.viewModel.playerInfo.value.isPlaying,
                    "the first click must reach the bar's play/pause action"
                )
                println("[UI] first click isPlaying=${harness.viewModel.playerInfo.value.isPlaying}")
            }
        } finally {
            harness.close()
        }
    }
}
