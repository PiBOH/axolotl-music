/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * When a received playback snapshot is applied, and how its position is read.
 * The rules are the desktop edition's, so a phone and a desktop treat the same
 * snapshot the same way: last-write-wins on `updatedAt`, an exact seek for
 * `userSeek`, and no play/pause while the audio of a track is still resolving.
 *
 * Kept free of platform types so both the relay test and the Android applier use
 * one implementation.
 */

package com.metrolist.shared.devicesync

import kotlin.math.abs

object DeviceSyncApplyPolicy {
    /** A drift below this is jitter, not a reason to seek the stream again. */
    const val DRIFT_THRESHOLD_MS = 1_200L

    /**
     * Last-write-wins: a snapshot is applied only when it is strictly newer than
     * the last one applied and than our own last push, so a delayed copy of what
     * this device sent is not replayed over the local player. Both ends stamp
     * `updatedAt` with their wall clock, so an unstamped (zero) snapshot is not
     * applied either.
     */
    fun shouldApply(
        snapshot: DeviceSyncSnapshot,
        lastAppliedUpdatedAt: Long,
        lastLocalPushAt: Long,
    ): Boolean {
        val playback = snapshot.playback ?: return false
        if (playback.trackId.isNullOrBlank()) return false
        return snapshot.updatedAt > lastAppliedUpdatedAt && snapshot.updatedAt > lastLocalPushAt
    }

    /**
     * The peer's position now: its last position plus the time elapsed since it
     * reported, but only while it says it is playing and not resolving. A paused
     * or still-loading peer reports a position, not a moving one.
     */
    fun effectivePositionMs(playback: DeviceSyncPlayback, serverNowMs: Long): Long {
        val base = playback.positionMs.coerceAtLeast(0L)
        if (playback.positionAtMs <= 0L || !playback.isPlaying || playback.isResolving) return base
        val elapsed = (serverNowMs - playback.positionAtMs).coerceAtLeast(0L)
        return base + elapsed
    }

    /**
     * A position belongs to the track it was reported for: a snapshot that names
     * a track the phone is not on (a peer that sent no queue) must not seek
     * whatever happens to be playing.
     */
    fun shouldSeek(
        playback: DeviceSyncPlayback,
        localTrackId: String?,
        localPositionMs: Long,
        serverNowMs: Long,
    ): Boolean {
        if (playback.trackId != localTrackId) return false
        return playback.userSeek ||
            abs(localPositionMs - effectivePositionMs(playback, serverNowMs)) > DRIFT_THRESHOLD_MS
    }

    /**
     * A play/pause move, unless the phone is still loading the audio: starting
     * the stream before it is ready loses the seek that follows it.
     */
    fun shouldChangePlaying(
        playback: DeviceSyncPlayback,
        localIsPlaying: Boolean,
        localIsLoading: Boolean,
    ): Boolean = !playback.isResolving && !localIsLoading && playback.isPlaying != localIsPlaying
}
