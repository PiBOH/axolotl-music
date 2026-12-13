/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.devicesync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DeviceSyncApplyPolicyTest {
    private fun snapshot(
        updatedAt: Long = 1_000L,
        playback: DeviceSyncPlayback? = playback(),
    ) = DeviceSyncSnapshot(deviceId = "peer", deviceName = "Desktop", updatedAt = updatedAt, playback = playback)

    private fun playback(
        trackId: String? = "track-1",
        positionMs: Long = 30_000L,
        positionAtMs: Long = 0L,
        userSeek: Boolean = false,
        isResolving: Boolean = false,
        isPlaying: Boolean = true,
    ) = DeviceSyncPlayback(
        trackId = trackId,
        positionMs = positionMs,
        positionAtMs = positionAtMs,
        userSeek = userSeek,
        isResolving = isResolving,
        isPlaying = isPlaying,
    )

    @Test
    fun anOlderSnapshotLosesEvenIfItArrivesLater() {
        assertFalse(DeviceSyncApplyPolicy.shouldApply(snapshot(updatedAt = 1_000L), lastAppliedUpdatedAt = 2_000L, lastLocalPushAt = 0L))
    }

    @Test
    fun aSnapshotOlderThanOurOwnPushIsStale() {
        assertFalse(DeviceSyncApplyPolicy.shouldApply(snapshot(updatedAt = 1_000L), lastAppliedUpdatedAt = 0L, lastLocalPushAt = 1_500L))
    }

    @Test
    fun aNewerSnapshotWins() {
        assertTrue(DeviceSyncApplyPolicy.shouldApply(snapshot(updatedAt = 2_000L), lastAppliedUpdatedAt = 1_000L, lastLocalPushAt = 1_500L))
    }

    @Test
    fun aSnapshotThePhoneSentItselfDoesNotReplay() {
        assertFalse(DeviceSyncApplyPolicy.shouldApply(snapshot(updatedAt = 1_500L), lastAppliedUpdatedAt = 0L, lastLocalPushAt = 1_500L))
    }

    @Test
    fun aSnapshotWithoutPlaybackOrTrackIsIgnored() {
        assertFalse(DeviceSyncApplyPolicy.shouldApply(snapshot(playback = null), 0L, 0L))
        assertFalse(DeviceSyncApplyPolicy.shouldApply(snapshot(playback = playback(trackId = "  ")), 0L, 0L))
    }

    @Test
    fun aPlayingPeerMovesWithTheClock() {
        val p = playback(positionMs = 30_000L, positionAtMs = 10_000L, isPlaying = true)
        assertEquals(35_000L, DeviceSyncApplyPolicy.effectivePositionMs(p, serverNowMs = 15_000L))
    }

    @Test
    fun aPausedOrResolvingPeerKeepsItsReportedPosition() {
        assertEquals(
            30_000L,
            DeviceSyncApplyPolicy.effectivePositionMs(
                playback(positionMs = 30_000L, positionAtMs = 10_000L, isPlaying = false),
                serverNowMs = 15_000L,
            ),
        )
        assertEquals(
            30_000L,
            DeviceSyncApplyPolicy.effectivePositionMs(
                playback(positionMs = 30_000L, positionAtMs = 10_000L, isResolving = true),
                serverNowMs = 15_000L,
            ),
        )
    }

    @Test
    fun aClockThatWentBackwardsDoesNotRewind() {
        val p = playback(positionMs = 30_000L, positionAtMs = 20_000L, isPlaying = true)
        assertEquals(30_000L, DeviceSyncApplyPolicy.effectivePositionMs(p, serverNowMs = 15_000L))
    }

    @Test
    fun aUserSeekIsAlwaysExact() {
        assertTrue(
            DeviceSyncApplyPolicy.shouldSeek(
                playback(positionMs = 30_000L, userSeek = true),
                localTrackId = "track-1",
                localPositionMs = 30_000L,
                serverNowMs = 0L,
            ),
        )
    }

    @Test
    fun onlyADriftBeyondTheThresholdSeeks() {
        val p = playback(positionMs = 30_000L)
        assertFalse(
            DeviceSyncApplyPolicy.shouldSeek(p, localTrackId = "track-1", localPositionMs = 30_500L, serverNowMs = 0L),
        )
        assertTrue(
            DeviceSyncApplyPolicy.shouldSeek(p, localTrackId = "track-1", localPositionMs = 32_000L, serverNowMs = 0L),
        )
    }

    @Test
    fun aSeekNeverLandsOnAnotherTrack() {
        // A peer that sends a track without its queue must not move whatever
        // the phone happens to be playing.
        assertFalse(
            DeviceSyncApplyPolicy.shouldSeek(
                playback(trackId = "track-1", positionMs = 30_000L),
                localTrackId = "track-2",
                localPositionMs = 0L,
                serverNowMs = 0L,
            ),
        )
        assertFalse(
            DeviceSyncApplyPolicy.shouldSeek(
                playback(trackId = "track-1", positionMs = 30_000L, userSeek = true),
                localTrackId = "track-2",
                localPositionMs = 0L,
                serverNowMs = 0L,
            ),
        )
        assertFalse(
            DeviceSyncApplyPolicy.shouldSeek(
                playback(trackId = "track-1", positionMs = 30_000L),
                localTrackId = null,
                localPositionMs = 0L,
                serverNowMs = 0L,
            ),
        )
    }

    @Test
    fun playPauseWaitsForTheAudioOfBothSides() {
        assertFalse(DeviceSyncApplyPolicy.shouldChangePlaying(playback(isResolving = true), localIsPlaying = false, localIsLoading = false))
        assertFalse(DeviceSyncApplyPolicy.shouldChangePlaying(playback(), localIsPlaying = false, localIsLoading = true))
        assertFalse(DeviceSyncApplyPolicy.shouldChangePlaying(playback(isPlaying = true), localIsPlaying = true, localIsLoading = false))
        assertTrue(DeviceSyncApplyPolicy.shouldChangePlaying(playback(isPlaying = true), localIsPlaying = false, localIsLoading = false))
    }
}
