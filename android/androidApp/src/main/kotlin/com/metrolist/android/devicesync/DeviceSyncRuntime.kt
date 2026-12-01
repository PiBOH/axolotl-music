/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.devicesync

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.metrolist.android.playback.PlayerConnection
import com.metrolist.shared.devicesync.AndroidDeviceSync

/**
 * Keeps the relay connected to the player wherever the user is, not only while
 * the settings page is open: every snapshot the peer sends is applied to the
 * queue, the index and the position. Installed once by the app shell.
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
}
