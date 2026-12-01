/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.devicesync

import androidx.compose.runtime.Composable
import com.metrolist.shared.devicesync.AndroidDeviceSync
import com.metrolist.shared.devicesync.DeviceSyncPlayback
import com.metrolist.shared.ui.settings.DeviceSyncSettingsHost

/**
 * The settings row state for the relay pairing. [playback] is read only when the
 * user sends something, so a player that is not running is a snapshot without
 * playback rather than an error.
 */
@Composable
fun rememberDeviceSyncSettingsHost(playback: () -> DeviceSyncPlayback?): DeviceSyncSettingsHost {
    val controller = AndroidDeviceSync.controller
    // Built on every composition on purpose: the send callback has to read the
    // player as it is now, not as it was when the page was first composed.
    return DeviceSyncSettingsHost(
        state = controller.state,
        relayUrl = controller.relayUrl,
        deviceName = controller.deviceName,
        onEnabledChange = controller::setEnabled,
        onRequestCode = controller::requestPairingCode,
        onJoinCode = controller::joinPair,
        onPushPlayback = { controller.sendPlayback(playback()) },
        onPullSnapshot = controller::pullSnapshot,
        onUnpair = controller::unpair,
    )
}
