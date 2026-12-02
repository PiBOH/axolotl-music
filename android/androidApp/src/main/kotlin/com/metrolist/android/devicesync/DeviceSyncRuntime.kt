/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.devicesync

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import com.metrolist.android.playback.PlayerConnection
import com.metrolist.shared.devicesync.AndroidDeviceSync
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop

/**
 * Keeps the relay connected to the player wherever the user is, not only while
 * the settings page is open: every snapshot the peer sends is applied to the
 * queue, the index and the position, and the phone publishes its own session so
 * the desktop can follow it. Installed once by the app shell.
 */
@Composable
fun AndroidDeviceSyncRuntime(connection: PlayerConnection?) {
    if (connection == null) return
    val controller = AndroidDeviceSync.controller
    val applier = remember(connection) { DeviceSyncSnapshotApplier(connection) }
    LaunchedEffect(controller, applier) {
        controller.incomingSnapshots.collect { snapshot ->
            runCatching {
                applier.apply(
                    snapshot = snapshot,
                    serverNowMs = controller::serverNowMs,
                    lastLocalPushAtMs = controller.lastLocalPushAtMs,
                )
            }
        }
    }

    // The phone publishes on a track or play/pause change, never while the audio
    // is still resolving (a resolve is not a session the desktop can follow), and
    // only when paired. `sendPlayback` stamps `updatedAt` and remembers the push,
    // so the echo of it is stale by the same rule the desktop uses.
    LaunchedEffect(controller, connection) {
        snapshotFlow {
            Triple(
                connection.currentSong.value?.id,
                connection.isPlaying.value,
                connection.isPlaybackLoading.value,
            )
        }
            .drop(1)
            .debounce(1_000)
            .collect { (trackId, _, loading) ->
                val state = controller.state.value
                if (trackId != null && !loading && state.enabled && state.paired) {
                    runCatching { controller.sendPlayback(connection.deviceSyncPlayback()) }
                }
            }
    }
}
