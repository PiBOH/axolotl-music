package com.piboh.axolotl.desktop.presentation.screens.player

import kotlin.math.roundToLong

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/**
 * Walks the position forward between the player samples, because the word
 * wipe follows the audio and a position that only moves once per sample would
 * make every word light up in steps.
 */
@Composable
internal fun rememberInterpolatedPlaybackPosition(
    sampledPositionMs: Long,
    isPlaying: Boolean,
    enabled: Boolean,
    playbackSpeed: Float = 1f
): Long {
    var interpolatedPositionMs by remember {
        mutableLongStateOf(sampledPositionMs)
    }

    if (!enabled) {
        return sampledPositionMs
    }

    LaunchedEffect(sampledPositionMs, isPlaying, playbackSpeed, enabled) {
        val anchorPositionMs = sampledPositionMs.coerceAtLeast(0L)
        val safePlaybackSpeed = playbackSpeed.takeIf { it.isFinite() && it > 0f } ?: 1f
        interpolatedPositionMs = anchorPositionMs
        if (!isPlaying || !enabled) return@LaunchedEffect

        val anchorNano = System.nanoTime()
        while (true) {
            delay(33L)
            val nowNano = System.nanoTime()
            val elapsedMs = ((nowNano - anchorNano) / 1_000_000L).coerceAtLeast(0L)
            interpolatedPositionMs = anchorPositionMs + (elapsedMs * safePlaybackSpeed).roundToLong()
        }
    }

    return interpolatedPositionMs
}
