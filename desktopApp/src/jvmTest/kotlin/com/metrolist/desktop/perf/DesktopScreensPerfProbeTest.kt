@file:OptIn(ExperimentalTestApi::class)

package com.metrolist.desktop.perf

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import com.metrolist.desktop.di.composeStateModule
import com.metrolist.desktop.state.playback.DesktopPlaybackController
import com.metrolist.desktop.ui.screens.LibraryScreen
import com.metrolist.desktop.ui.theme.MetrolistTheme
import com.metrolist.shared.model.AlbumTiny
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.coreModule
import com.metrolist.shared.ui.components.lyrics.LyricsView
import com.metrolist.shared.ui.playback.LocalPlaybackController
import com.metrolist.shared.youtube.di.sharedModule
import com.russhwolf.settings.MapSettings
import org.koin.core.context.startKoin
import java.nio.file.Files
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * Baseline timings for the two screens the perf pass asks about: the library
 * opening and the synced lyrics renderer. It draws the real composables in the
 * headless Compose scene, warms up once and reports the median of five redraws.
 */
class DesktopScreensPerfProbeTest {
    companion object {
        private val home = Files.createTempDirectory("axolotl-perf-home").toFile()

        init {
            System.setProperty("user.home", home.absolutePath)
            startKoin { modules(coreModule, sharedModule, composeStateModule) }
        }
    }

    @BeforeTest
    fun resetSettings() {
        Settings.replaceSharedForTest(Settings(MapSettings()))
    }

    @Composable
    private fun Environment(content: @Composable () -> Unit) {
        val scope = rememberCoroutineScope()
        val controller = remember(scope) { DesktopPlaybackController(scope) }
        MetrolistTheme(seedColor = Color(0xFF6750A4), pureBlack = false) {
            CompositionLocalProvider(LocalPlaybackController provides controller) {
                Box(Modifier.fillMaxSize()) { content() }
            }
        }
    }

    private fun median(values: List<Double>): Double {
        val sorted = values.sorted()
        return sorted[sorted.size / 2]
    }

    @Test
    fun libraryOpening() =
        runComposeUiTest {
            val sections =
                listOf("Songs", "Albums", "Artists", "Playlists").associateWith { section ->
                    List(60) { index ->
                        SongItem(
                            id = "$section-$index",
                            title = "$section track $index",
                            thumbnail = null,
                            artists = listOf(ArtistTiny("artist-$index", "Artist $index")),
                            album = AlbumTiny("album-$index", "Album $index"),
                            duration = 180_000L,
                        )
                    }
                }
            var generation by mutableStateOf(0)
            setContent {
                Environment {
                    key(generation) {
                        LibraryScreen(
                            sections = sections,
                            colorScheme = MaterialTheme.colorScheme,
                            libraryGridState = rememberLazyGridState(),
                            onScrollStateChange = {},
                        )
                    }
                }
            }
            waitForIdle()
            val times = mutableListOf<Double>()
            repeat(5) {
                val start = System.nanoTime()
                runOnUiThread { generation++ }
                waitForIdle()
                times += (System.nanoTime() - start) / 1_000_000.0
            }
            println("PERF libraryOpenMs=" + "%.1f".format(median(times)) + " samples=" + times.joinToString(",") { "%.1f".format(it) })
        }

    @Test
    fun lyricsRender() =
        runComposeUiTest {
            val entries =
                List(96) { index ->
                    LyricsEntry(
                        time = index * 3_000L,
                        text = "Line $index of the performance probe lyric with a few words",
                    )
                }
            var generation by mutableStateOf(0)
            setContent {
                Environment {
                    key(generation) {
                        LyricsView(
                            noLyricsText = "",
                            autoScrollText = "",
                            lyricsProvidedBy = { it },
                            lyrics = entries,
                            currentPosition = 45_000L,
                            isPlaying = true,
                            onSeek = { _, _ -> },
                            textColor = Color.White,
                        )
                    }
                }
            }
            waitForIdle()
            val times = mutableListOf<Double>()
            repeat(5) {
                val start = System.nanoTime()
                runOnUiThread { generation++ }
                waitForIdle()
                times += (System.nanoTime() - start) / 1_000_000.0
            }
            println("PERF lyricsRenderMs=" + "%.1f".format(median(times)) + " samples=" + times.joinToString(",") { "%.1f".format(it) })
        }
}
