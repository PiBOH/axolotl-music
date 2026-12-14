@file:OptIn(ExperimentalTestApi::class)

package com.metrolist.desktop.players

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.DesktopExpandedPlayer
import com.metrolist.desktop.state.playback.DesktopPlaybackController
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.components.StandardBottomPlayer
import com.metrolist.desktop.ui.components.axolotl.AxolotlPlayerScreen
import com.metrolist.desktop.ui.components.WindowedPlayerContent
import com.metrolist.desktop.ui.theme.MetrolistTheme
import com.metrolist.shared.model.AlbumTiny
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.settings.DesktopMiniPlayerDesign
import com.metrolist.shared.settings.DesktopPlayerDesign
import com.metrolist.shared.settings.DesktopWindowedPlayerDesign
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.playback.LocalPlaybackController
import com.russhwolf.settings.MapSettings
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * Renders the real dispatch of the three desktop players in a headless Compose
 * scene and switches each setting while the scene is live.
 */
class DesktopPlayersUiTest {
    companion object {
        private val home = Files.createTempDirectory("axolotl-ui-home").toFile()

        init {
            System.setProperty("user.home", home.absolutePath)
        }
    }

    @BeforeTest
    fun resetSettings() {
        Settings.replaceSharedForTest(Settings(MapSettings()))
    }

    private fun useTestTrack() {
        val track = song()
        // The real app has a queue behind the current track; the player's
        // startup restore clears a track that no queue holds.
        PlayerState.queue.setQueue(listOf(track), startIndex = 0)
        PlayerState.updateCurrentTrack(track, startArtworkFetch = false)
        assertNotNull(PlayerState.currentTrack, "the test track must be the player's current track")
    }

    @Composable
    private fun TestEnvironment(content: @Composable () -> Unit) {
        val scope = rememberCoroutineScope()
        val controller = remember(scope) { DesktopPlaybackController(scope) }
        MetrolistTheme(seedColor = Color(0xFF6750A4), pureBlack = false) {
            CompositionLocalProvider(LocalPlaybackController provides controller) { content() }
        }
    }

    private fun saveShot(node: SemanticsNodeInteraction, name: String) {
        val dir = File("build/reports/axolotl-players").apply { mkdirs() }
        ImageIO.write(node.captureToImage().toAwtImage(), "png", File(dir, "$name.png"))
    }

    @Test
    fun axolotlFullPlayerRendersAlone() =
        runComposeUiTest {
            useTestTrack()
            setContent {
                TestEnvironment {
                    AxolotlPlayerScreen(onClose = {})
                }
            }

            waitForIdle()
            val player = onNodeWithTag("axolotl-full-player")
            player.assertExists()
            onNodeWithTag("axolotl-full-equalizer").assertExists()
            onNodeWithTag("axolotl-full-audio-device").assertExists()
            onNodeWithTag("axolotl-full-speed").assertExists()
            onNodeWithTag("axolotl-full-sleep").assertExists()
            onNodeWithTag("axolotl-full-queue").assertExists()
            saveShot(player, "full-player")
        }

    @Test
    fun fullPlayerHeaderControlsOpenTheirDialogs() =
        runComposeUiTest {
            useTestTrack()
            setContent {
                TestEnvironment {
                    AxolotlPlayerScreen(onClose = {})
                }
            }

            waitForIdle()
            waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag("axolotl-full-audio-device").fetchSemanticsNodes().isNotEmpty() }
            onNodeWithTag("axolotl-full-audio-device").performClick()
            waitForIdle()
            onNodeWithTag("axolotl-audio-device-dialog").assertExists()
        }

    @Test
    fun fullPlayerRendersAndSwitches() =
        runComposeUiTest {
            useTestTrack()
            assertEquals(DesktopPlayerDesign.AXOLOTL, Settings.shared.desktopPlayerDesign)
            val track = song()
            var composedTrack: String? = null
            setContent {
                // Read the track so this frame recomposes when it arrives, and
                // keep it while it renders: the startup restore can clear a
                // track that has no queue behind it yet.
                composedTrack = PlayerState.currentTrack?.id
                SideEffect { PlayerState.updateCurrentTrack(track, startArtworkFetch = false) }
                TestEnvironment {
                    DesktopExpandedPlayer(
                        seedColor = Color(0xFF6750A4),
                        toggleFullscreen = {},
                        onFocus = {},
                        onBackgroundFocusChanged = {},
                    )
                }
            }

            waitForIdle()
            assertEquals("ui-test-song", composedTrack)
            onNodeWithTag("axolotl-full-player").assertExists()
            Settings.shared.desktopPlayerDesign = DesktopPlayerDesign.METROLIST
            waitForIdle()
            onNodeWithTag("axolotl-full-player").assertDoesNotExist()
        }

    @Test
    fun miniPlayerRendersAndSwitches() =
        runComposeUiTest {
            useTestTrack()
            setContent {
                TestEnvironment {
                    // The bar must rest on the bottom of the content, not float at its top.
                    androidx.compose.foundation.layout.Column(
                        modifier = Modifier.size(1100.dp, 220.dp),
                    ) {
                        Spacer(Modifier.weight(1f))
                        StandardBottomPlayer(MaterialTheme.colorScheme, toggleWindowFullscreen = {})
                    }
                }
            }

            waitForIdle()
            val bar = onNodeWithTag("axolotl-mini-player")
            bar.assertExists()
            saveShot(bar, "mini-player-v2")
            saveShot(onRoot(), "mini-player-resting-bottom")
            Settings.shared.desktopMiniPlayerDesign = DesktopMiniPlayerDesign.METROLIST
            waitForIdle()
            onNodeWithTag("axolotl-mini-player").assertDoesNotExist()
        }

    @Test
    fun windowedPlayerRendersAndSwitches() =
        runComposeUiTest {
            useTestTrack()
            setContent {
                TestEnvironment {
                    Box(modifier = Modifier.size(420.dp, 160.dp)) {
                        WindowedPlayerContent(
                            colorScheme = MaterialTheme.colorScheme,
                            isNightMode = false,
                            transparentWindow = false,
                            isFocusMode = false,
                        )
                    }
                }
            }

            waitForIdle()
            val window = onNodeWithTag("axolotl-windowed-player")
            window.assertExists()
            onNodeWithTag("axolotl-windowed-pin").assertExists()
            onNodeWithTag("axolotl-windowed-pin").performClick()
            saveShot(window, "windowed-player")
            Settings.shared.desktopWindowedPlayerDesign = DesktopWindowedPlayerDesign.METROLIST
            waitForIdle()
            onNodeWithTag("axolotl-windowed-player").assertDoesNotExist()
        }

    @Test
    fun switchingOneSurfaceLeavesTheOthers() {
        Settings.shared.desktopPlayerDesign = DesktopPlayerDesign.AXOLOTL
        Settings.shared.desktopMiniPlayerDesign = DesktopMiniPlayerDesign.AXOLOTL
        Settings.shared.desktopWindowedPlayerDesign = DesktopWindowedPlayerDesign.AXOLOTL

        Settings.shared.desktopMiniPlayerDesign = DesktopMiniPlayerDesign.METROLIST

        assertEquals(DesktopPlayerDesign.AXOLOTL, Settings.shared.desktopPlayerDesign)
        assertEquals(DesktopMiniPlayerDesign.METROLIST, Settings.shared.desktopMiniPlayerDesign)
        assertEquals(DesktopWindowedPlayerDesign.AXOLOTL, Settings.shared.desktopWindowedPlayerDesign)
    }

    private fun song() =
        SongItem(
            id = "ui-test-song",
            title = "UI Test Track",
            thumbnail = null,
            artists = listOf(ArtistTiny("artist-1", "UI Test Artist")),
            album = AlbumTiny("album-1", "UI Test Album"),
            duration = 180_000L,
        )
}
