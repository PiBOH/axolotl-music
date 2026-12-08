/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.devicesync

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.metrolist.shared.devicesync.AndroidDeviceSync
import com.metrolist.shared.devicesync.DeviceSyncPlayback
import com.metrolist.shared.ui.settings.DeviceSyncSettingsHost

/**
 * The settings row state for the relay pairing. [playback] is read only when the
 * user sends something, so a player that is not running is a snapshot without
 * playback rather than an error.
 *
 * Pairing happens by scanning the QR code the desktop draws: this host owns the
 * camera intent, the shared page only knows that a scanner exists.
 */
@Composable
fun rememberDeviceSyncSettingsHost(playback: () -> DeviceSyncPlayback?): DeviceSyncSettingsHost {
    val controller = AndroidDeviceSync.controller
    val scanner =
        rememberLauncherForActivityResult(ScanContract()) { result ->
            pairingCodeFrom(result.contents)?.let(controller::joinPair)
        }
    // Built on every composition on purpose: the send callback has to read the
    // player as it is now, not as it was when the page was first composed.
    return DeviceSyncSettingsHost(
        state = controller.state,
        relayUrl = controller.relayUrl,
        deviceName = controller.deviceName,
        onEnabledChange = controller::setEnabled,
        onScanQr = {
            scanner.launch(
                ScanOptions()
                    .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                    .setPrompt("Scan the QR code shown by Axolotl Music on the desktop")
                    .setBeepEnabled(false)
                    .setOrientationLocked(false),
            )
        },
        onPushPlayback = { controller.sendPlayback(playback()) },
        onPullSnapshot = controller::pullSnapshot,
        onUnpair = controller::unpair,
    )
}

/**
 * The pairing code inside `axolotlmusic://pair?addr=…&code=123456`, or a bare
 * six-digit payload. Anything else is not a pairing code and is ignored instead
 * of being sent to the relay.
 */
internal fun pairingCodeFrom(raw: String?): String? {
    val text = raw?.trim().orEmpty()
    if (text.isEmpty()) return null
    val fromUri =
        runCatching { Uri.parse(text) }
            .getOrNull()
            ?.takeIf { it.scheme == "axolotlmusic" }
            ?.getQueryParameter("code")
    return (fromUri ?: text).filter(Char::isDigit).takeIf { it.length == 6 }
}
