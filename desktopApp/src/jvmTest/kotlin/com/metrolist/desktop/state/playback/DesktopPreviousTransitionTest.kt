package com.metrolist.desktop.state.playback

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesktopPreviousTransitionTest {
    @Test
    fun pendingSelectionIgnoresEofUntilItFinishes() =
        runTest {
            val transitions = DesktopPlaybackTransitions(backgroundScope)
            val generation = transitions.begin()
            assertTrue(transitions.pending)
            assertFalse(
                desktopShouldAcceptPlaybackEof(
                    acceptedPlaybackEvent = true,
                    transitionPending = transitions.pending,
                ),
            )

            transitions.finish(generation)
            assertFalse(transitions.pending)
            assertTrue(
                desktopShouldAcceptPlaybackEof(
                    acceptedPlaybackEvent = true,
                    transitionPending = transitions.pending,
                ),
            )
        }

    @Test
    fun stalePreviousSelectionCannotMoveQueueOrRestartTheNewTrack() {
        assertNull(
            desktopPreviousQueueTargetIndex(
                isLive = false,
                positionMs = 1_000L,
                previousIndex = 0,
                transitionCurrent = false,
            ),
        )
        assertNull(
            desktopPreviousQueueTargetIndex(
                isLive = true,
                positionMs = 1_000L,
                previousIndex = 0,
                transitionCurrent = false,
            ),
        )

        assertEquals(
            0,
            desktopPreviousQueueTargetIndex(
                isLive = false,
                positionMs = 1_000L,
                previousIndex = 0,
                transitionCurrent = true,
            ),
        )
        assertNull(
            desktopPreviousQueueTargetIndex(
                isLive = false,
                positionMs = 4_000L,
                previousIndex = 0,
                transitionCurrent = true,
            ),
        )
        assertEquals(
            0,
            desktopPreviousQueueTargetIndex(
                isLive = true,
                positionMs = 4_000L,
                previousIndex = 0,
                transitionCurrent = true,
            ),
        )
    }
}
