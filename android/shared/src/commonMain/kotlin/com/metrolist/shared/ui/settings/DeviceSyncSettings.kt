/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.metrolist.shared.devicesync.DeviceSyncConnectionState
import com.metrolist.shared.devicesync.DeviceSyncController
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.device_sync_code
import com.metrolist.shared.generated.resources.device_sync_code_hint
import com.metrolist.shared.generated.resources.device_sync_enable
import com.metrolist.shared.generated.resources.device_sync_get_code
import com.metrolist.shared.generated.resources.device_sync_join_action
import com.metrolist.shared.generated.resources.device_sync_join_label
import com.metrolist.shared.generated.resources.device_sync_join_placeholder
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
 */
data class DeviceSyncSettingsHost(
    val state: StateFlow<DeviceSyncController.State>,
    val relayUrl: String,
    val deviceName: String,
    val onEnabledChange: (Boolean) -> Unit,
    val onRequestCode: () -> Unit,
    val onJoinCode: (String) -> Unit,
    val onPushPlayback: () -> Unit,
    val onPullSnapshot: () -> Unit,
    val onUnpair: () -> Unit,
)

@Composable
internal fun SettingsUiRegistryBuilder.deviceSyncPage(host: DeviceSyncSettingsHost) {
    // State changes must rebuild the registry that owns these rows.
    val state by host.state.collectAsState()
    var joinCode by rememberSaveable { mutableStateOf("") }
    val statusLabel =
        when (state.connection) {
            DeviceSyncConnectionState.CONNECTED -> stringResource(Res.string.device_sync_status_connected)
            DeviceSyncConnectionState.CONNECTING -> stringResource(Res.string.device_sync_status_connecting)
            DeviceSyncConnectionState.ERROR -> stringResource(Res.string.device_sync_status_offline)
            DeviceSyncConnectionState.DISCONNECTED -> stringResource(Res.string.device_sync_status_disconnected)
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
            custom("deviceSyncStatus", "") {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(text = "${host.deviceName} · $statusLabel", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = host.relayUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    state.pairCode?.let { code ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(Res.string.device_sync_code, code),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(Res.string.device_sync_code_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    state.message?.let { message ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            if (!state.paired) {
                action(
                    id = "deviceSyncGetCode",
                    title = stringResource(Res.string.device_sync_get_code),
                ) { host.onRequestCode() }
            }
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
            group("deviceSyncJoin", stringResource(Res.string.device_sync_pair_group), enabled = state.enabled) {
                text(
                    id = "deviceSyncJoinCode",
                    title = stringResource(Res.string.device_sync_join_label),
                    value = joinCode,
                    placeholder = stringResource(Res.string.device_sync_join_placeholder),
                ) { value -> joinCode = value.filter(Char::isDigit).take(6) }
                action(
                    id = "deviceSyncJoinAction",
                    title = stringResource(Res.string.device_sync_join_action),
                    enabled = joinCode.length == 6,
                ) {
                    host.onJoinCode(joinCode)
                    joinCode = ""
                }
            }
        }
    }
}
