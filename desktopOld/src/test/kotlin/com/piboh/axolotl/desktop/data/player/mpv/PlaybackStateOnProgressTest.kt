package com.piboh.axolotl.desktop.data.player.mpv

import com.piboh.axolotl.desktop.domain.player.PlaybackState
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The bars draw whatever the engine's state says, so a state that lags the
 * audible audio is a wrong bar. These are the transitions that used to be
 * missed: a start is reported as BUFFERING, and only mpv's own events moved it
 * to PLAYING — an event pair that never arrived left every player on "paused"
 * over a track that was playing.
 */
class PlaybackStateOnProgressTest {

    @Test
    fun aMovingPlayheadMeansTheTrackIsPlaying() {
        assertEquals(
            PlaybackState.PLAYING,
            playbackStateOnProgress(PlaybackState.BUFFERING, paused = false),
            "a start that is producing audio must not stay buffering"
        )
        assertEquals(
            PlaybackState.PLAYING,
            playbackStateOnProgress(PlaybackState.PAUSED, paused = false),
            "a resume that is producing audio must not stay paused"
        )
    }

    @Test
    fun aPausedPlayerKeepsItsStateAndTheRestIsUntouched() {
        assertEquals(
            PlaybackState.PAUSED,
            playbackStateOnProgress(PlaybackState.PAUSED, paused = true),
            "a seek while paused must not report playback"
        )
        assertEquals(PlaybackState.PLAYING, playbackStateOnProgress(PlaybackState.PLAYING, paused = false))
        assertEquals(PlaybackState.IDLE, playbackStateOnProgress(PlaybackState.IDLE, paused = false))
        assertEquals(PlaybackState.ENDED, playbackStateOnProgress(PlaybackState.ENDED, paused = false))
        assertEquals(PlaybackState.ERROR, playbackStateOnProgress(PlaybackState.ERROR, paused = false))
    }
}
