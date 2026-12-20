package com.piboh.axolotl.desktop.presentation.screens.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test

import com.piboh.axolotl.desktop.data.model.Lyrics
import com.piboh.axolotl.desktop.data.model.SyncedLine
import com.piboh.axolotl.desktop.presentation.components.subcomps.NOTES_TEST_TAG
import com.piboh.axolotl.desktop.ui.theme.AxolotlTheme

/**
 * What the player draws when a song has no words.
 *
 * The three notes are the same canvas a lyric break draws; these tests mount the
 * real [LyricsView] in a headless Compose scene and count them, so the claim
 * "an instrumental shows the notes" is read off the composition and not off the
 * source.
 */
@OptIn(ExperimentalTestApi::class)
class LyricsNotesTest {

    private fun countNotes(
        lyrics: Lyrics?,
        positionMs: Long = 0L
    ): Int {
        var found = -1
        runComposeUiTest {
            setContent {
                AxolotlTheme {
                    Box(modifier = Modifier.size(480.dp, 360.dp)) {
                        LyricsView(
                            lyrics = lyrics,
                            currentPositionMs = positionMs,
                            isPlaying = true,
                            onSeekToMs = {}
                        )
                    }
                }
            }
            mainClock.advanceTimeBy(600)
            waitForIdle()
            found = onAllNodesWithTag(NOTES_TEST_TAG, useUnmergedTree = true).fetchSemanticsNodes().size
        }
        return found
    }

    @Test
    fun aTrackWithoutLyricsDrawsTheBouncingNotes() {
        val notes = countNotes(lyrics = null)

        assertCountEquals(1, notes)
    }

    @Test
    fun aSyncedBreakBetweenLinesDrawsTheBouncingNotes() {
        val notes = countNotes(
            lyrics = Lyrics(
                synced = listOf(
                    SyncedLine(time = 0, line = "A verse that is sung"),
                    SyncedLine(time = 4_000, line = ""),
                    SyncedLine(time = 9_000, line = "and the words come back")
                )
            ),
            positionMs = 4_500L
        )

        assertCountEquals(1, notes)
    }

    @Test
    fun syncedLyricsWithTextDrawNoNotes() {
        val notes = countNotes(
            lyrics = Lyrics(
                synced = listOf(
                    SyncedLine(time = 0, line = "A verse that is sung"),
                    SyncedLine(time = 4_000, line = "and the words come back")
                )
            ),
            positionMs = 1_000L
        )

        assertCountEquals(0, notes)
    }

    private fun assertCountEquals(expected: Int, actual: Int) {
        kotlin.test.assertEquals(expected, actual, "note rows drawn")
    }
}
