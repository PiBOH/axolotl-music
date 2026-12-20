package com.piboh.axolotl.desktop.compose

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertTrue

import com.piboh.axolotl.desktop.presentation.components.PLAY_PAUSE_TAG
import com.piboh.axolotl.desktop.presentation.screens.AppRoot
import com.piboh.axolotl.desktop.presentation.screens.MainAppScaffold
import com.piboh.axolotl.desktop.ui.theme.AxolotlTheme

/**
 * The window root is the only place that decides between the startup intro and
 * the shell. The intro is a full-size clickable surface, so the rule the root
 * owns is: while it is up the shell is not composed at all.
 *
 * The bug this locks down is the reported "the first click does nothing": with
 * the intro drawn *over* a live shell, the click that dismisses the intro is a
 * click the control under the pointer never sees.
 */
@OptIn(ExperimentalTestApi::class)
class AppRootFirstClickTest {

    private fun waitUntilMillis(deadlineMillis: Long = 15_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + deadlineMillis
        while (!condition() && System.currentTimeMillis() < deadline) {
            Thread.sleep(20)
        }
    }

    @Test
    fun theShellComesAfterTheIntroAndTakesItsFirstClick() {
        val harness = DesktopUiHarness()
        try {
            val song = DesktopUiHarness.song(
                id = "root-song",
                title = "Root Song",
                lastPlayedTimestamp = System.currentTimeMillis(),
                path = "C:/fixture/root.mp3"
            )
            harness.viewModel.playSongs(listOf(song), 0)
            waitUntilMillis { harness.viewModel.currentSong.value?.id == song.id }
            waitUntilMillis { harness.viewModel.playerInfo.value.isPlaying }
            // Paused, so the bar's control has a state change to make.
            harness.viewModel.togglePlayPause()
            waitUntilMillis { !harness.viewModel.playerInfo.value.isPlaying }
            assertTrue(!harness.viewModel.playerInfo.value.isPlaying, "the bar starts paused")

            runComposeUiTest {
                setContent {
                    AxolotlTheme {
                        AppRoot(
                            showIntro = true,
                            introStyle = "logo",
                            introBackground = "dark"
                        ) {
                            MainAppScaffold(viewModel = harness.viewModel)
                        }
                    }
                }
                waitForIdle()

                // The invariant: no shell control exists under the intro.
                onNodeWithTag(PLAY_PAUSE_TAG).assertDoesNotExist()

                // Dismissing the intro is the click that used to be lost.
                onNodeWithText("Click to skip").performClick()
                waitUntil(timeoutMillis = 10_000) {
                    onAllNodesWithTag(PLAY_PAUSE_TAG).fetchSemanticsNodes().isNotEmpty()
                }

                // The first press the shell receives after the intro must act.
                onNodeWithTag(PLAY_PAUSE_TAG).performClick()
                waitUntil(timeoutMillis = 20_000) { harness.viewModel.playerInfo.value.isPlaying }
                assertTrue(
                    harness.viewModel.playerInfo.value.isPlaying,
                    "the first click after the intro must reach the bar's play/pause action"
                )
                println("[UI] root intro dismissed, first click isPlaying=true")
            }
        } finally {
            harness.close()
        }
    }
}
