/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.metrolist.shared.devicesync.DeviceSyncConnectionState
import com.metrolist.shared.devicesync.DeviceSyncController
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.device_sync_enable
import com.metrolist.shared.generated.resources.device_sync_last
import com.metrolist.shared.generated.resources.device_sync_no_snapshot
import com.metrolist.shared.generated.resources.device_sync_pair_group
import com.metrolist.shared.generated.resources.device_sync_peer_group
import com.metrolist.shared.generated.resources.device_sync_peer_line
import com.metrolist.shared.generated.resources.device_sync_peer_offline
import com.metrolist.shared.generated.resources.device_sync_peer_online
import com.metrolist.shared.generated.resources.device_sync_pull
import com.metrolist.shared.generated.resources.device_sync_push
import com.metrolist.shared.generated.resources.device_sync_relay_group
import com.metrolist.shared.generated.resources.device_sync_scan_action
import com.metrolist.shared.generated.resources.device_sync_scan_hint
import com.metrolist.shared.generated.resources.device_sync_scan_title
import com.metrolist.shared.generated.resources.device_sync_scan_unavailable
import com.metrolist.shared.generated.resources.device_sync_status_connected
import com.metrolist.shared.generated.resources.device_sync_status_connecting
import com.metrolist.shared.generated.resources.device_sync_status_disconnected
import com.metrolist.shared.generated.resources.device_sync_status_offline
import com.metrolist.shared.generated.resources.device_sync_summary
import com.metrolist.shared.generated.resources.device_sync_title
import com.metrolist.shared.generated.resources.device_sync_unpair
import com.metrolist.shared.generated.resources.device_sync_unpair_confirm
import com.metrolist.shared.ui.icons.MetrolistIcons
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.stringResource

/**
 * The page the settings registry shows for the relay pairing. The device-sync
 * relay is not the LAN *Device Connect* feature of this app: that one talks to
 * peers on the local network, this one talks to `sync-server` and to the desktop
 * edition.
 *
 * Pairing is one direction only: the desktop draws a QR code and this phone
 * scans it. There is no code to generate and nothing to type, so the page is
 * the scanner plus the state of the connection.
 */
data class DeviceSyncSettingsHost(
    val state: StateFlow<DeviceSyncController.State>,
    val relayUrl: String,
    val deviceName: String,
    val onEnabledChange: (Boolean) -> Unit,
    /** Opens the camera scanner; null when the platform has no scanner. */
    val onScanQr: (() -> Unit)?,
    val onPushPlayback: () -> Unit,
    val onPullSnapshot: () -> Unit,
    val onUnpair: () -> Unit,
)

@Composable
internal fun SettingsUiRegistryBuilder.deviceSyncPage(host: DeviceSyncSettingsHost) {
    // State changes must rebuild the registry that owns these rows.
    val state by host.state.collectAsState()
    val statusLabel =
        when (state.connection) {
            DeviceSyncConnectionState.CONNECTED -> stringResource(Res.string.device_sync_status_connected)
            DeviceSyncConnectionState.CONNECTING -> stringResource(Res.string.device_sync_status_connecting)
            DeviceSyncConnectionState.ERROR -> stringResource(Res.string.device_sync_status_offline)
            DeviceSyncConnectionState.DISCONNECTED -> stringResource(Res.string.device_sync_status_disconnected)
        }
    val statusColor =
        when (state.connection) {
            DeviceSyncConnectionState.CONNECTED -> Color(0xFF2E7D32)
            DeviceSyncConnectionState.CONNECTING -> MaterialTheme.colorScheme.primary
            DeviceSyncConnectionState.ERROR -> MaterialTheme.colorScheme.error
            DeviceSyncConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant
        }

    page(
        id = SettingsPageId.DEVICE_SYNC,
        title = stringResource(Res.string.device_sync_title),
        subtitle = settingsPageSubtitle(stringResource(Res.string.device_sync_summary), integrationStatus(state.enabled)),
        icon = MetrolistIcons.Outlined.Devices,
        tone = SettingsTone.CYAN,
    ) {
        group("deviceSyncMaster", "") {
            mainSwitch(
                id = "deviceSyncEnabled",
                title = stringResource(Res.string.device_sync_enable),
                checked = state.enabled,
                description = stringResource(Res.string.device_sync_summary),
                onCheckedChange = host.onEnabledChange,
            )
        }
        group("deviceSyncRelay", stringResource(Res.string.device_sync_relay_group), enabled = state.enabled) {
            custom("deviceSyncStatus", "") { connectionCard(host, statusLabel, statusColor, state.message) }
        }
        if (state.paired) {
            group(
                "deviceSyncPeer",
                stringResource(Res.string.device_sync_peer_group),
                description = stringResource(Res.string.device_sync_peer_line, state.peerName.ifBlank { "—" }),
                enabled = state.enabled,
            ) {
                action(
                    id = "deviceSyncPeerOnline",
                    title =
                        if (state.peerOnline) {
                            stringResource(Res.string.device_sync_peer_online)
                        } else {
                            stringResource(Res.string.device_sync_peer_offline)
                        },
                    description =
                        state.lastSnapshot?.playback?.trackTitle?.let { title ->
                            stringResource(
                                Res.string.device_sync_last,
                                state.lastSnapshot?.deviceName.orEmpty(),
                                title,
                            )
                        } ?: stringResource(Res.string.device_sync_no_snapshot),
                    enabled = false,
                ) {}
                action(
                    id = "deviceSyncPush",
                    title = stringResource(Res.string.device_sync_push),
                ) { host.onPushPlayback() }
                action(
                    id = "deviceSyncPull",
                    title = stringResource(Res.string.device_sync_pull),
                ) { host.onPullSnapshot() }
                action(
                    id = "deviceSyncUnpair",
                    title = stringResource(Res.string.device_sync_unpair),
                    confirmationMessage = stringResource(Res.string.device_sync_unpair_confirm),
                ) { host.onUnpair() }
            }
        } else {
            group("deviceSyncScan", stringResource(Res.string.device_sync_pair_group), enabled = state.enabled) {
                custom("deviceSyncScanCard", "") { scanCard(host, statusLabel, statusColor) }
            }
        }
    }
}

/** The connection as it reads at a glance: a coloured dot, the state, the device and the relay. */
@Composable
private fun connectionCard(
    host: DeviceSyncSettingsHost,
    statusLabel: String,
    statusColor: Color,
    message: String?,
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(statusColor))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = statusColor,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = host.deviceName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = host.relayUrl,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            message?.let { error ->
                Spacer(Modifier.height(8.dp))
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

/**
 * The one action this page has: point the camera at the QR code the desktop
 * shows. No code to read, no code to type.
 */
@Composable
private fun scanCard(
    host: DeviceSyncSettingsHost,
    statusLabel: String,
    statusColor: Color,
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MetrolistIcons.Outlined.Devices,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = stringResource(Res.string.device_sync_scan_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(Res.string.device_sync_scan_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f),
                textAlign = TextAlign.Center,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(statusColor))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            val scan = host.onScanQr
            Button(
                onClick = { scan?.invoke() },
                enabled = scan != null,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(
                    imageVector = MetrolistIcons.Outlined.AddLink,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.device_sync_scan_action))
            }
            if (scan == null) {
                Text(
                    text = stringResource(Res.string.device_sync_scan_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
