@file:OptIn(ExperimentalTestApi::class)

package com.metrolist.desktop.players

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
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
import java.nio.file.Files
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
            onNodeWithTag("axolotl-full-player").assertExists()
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
                    Box(modifier = Modifier.size(1280.dp, 200.dp)) {
                        StandardBottomPlayer(MaterialTheme.colorScheme, toggleWindowFullscreen = {})
                    }
                }
            }

            waitForIdle()
            onNodeWithTag("axolotl-mini-player").assertExists()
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
            onNodeWithTag("axolotl-windowed-player").assertExists()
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
