package com.metrolist.desktop.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.sync.DesktopSyncState
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.utils.verticalScrollWithDrag
import com.piboh.axolotl.sync.SyncConnectionState
import com.piboh.axolotl.sync.SyncServer
import java.net.URLEncoder

/** Device Sync settings page: identity on the left, pairing + terminal on the right. */
@Composable
fun DeviceSyncScreen(colorScheme: ColorScheme) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= 760.dp) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScrollWithDrag(rememberScrollState()),
                ) {
                    IdentityCard(colorScheme)
                }
                PairingCard(colorScheme, Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                item(key = "identity", contentType = "identity") { IdentityCard(colorScheme) }
                item(key = "pairing", contentType = "pairing") {
                    PairingCard(colorScheme, Modifier.fillMaxWidth().height(520.dp))
                }
            }
        }
    }
}

@Composable
private fun IdentityCard(colorScheme: ColorScheme) {
    val manager = DesktopSyncState.manager
    val identity by manager.identity.collectAsState()
    val connection by manager.connectionState.collectAsState()
    val lanAddress by manager.lanAddress.collectAsState()
    val mode = Settings.shared.deviceSyncMode
    val syncVolume = Settings.shared.deviceSyncVolumeOverlay
    val autoResync = Settings.shared.deviceSyncAutoResync

    Surface(shape = MaterialTheme.shapes.extraLarge, color = colorScheme.surfaceContainer) {
        Column(
            Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("This desktop", style = MaterialTheme.typography.titleLarge, color = colorScheme.onSurface)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    identity.deviceName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    identity.deviceId,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusChip(
                    text = when (connection) {
                        SyncConnectionState.CONNECTED -> "Connected"
                        SyncConnectionState.CONNECTING -> "Connecting"
                        SyncConnectionState.ERROR -> "Relay unreachable"
                        SyncConnectionState.DISCONNECTED -> "Disconnected"
                    },
                    active = connection == SyncConnectionState.CONNECTED,
                    colorScheme = colorScheme,
                )
                StatusChip(
                    text = if (mode == "lan") "LAN" else "Relay",
                    active = false,
                    colorScheme = colorScheme,
                )
            }
            if (lanAddress.isNotEmpty()) {
                Text(
                    "LAN address $lanAddress",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = colorScheme.onSurfaceVariant,
                )
            }
            if (connection == SyncConnectionState.ERROR) {
                Text(
                    "The relay did not answer. Check the URL or try again.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.error,
                )
            }
            Material3SettingsGroup(
                colorScheme = colorScheme,
                horizontalPadding = 0.dp,
                items =
                    listOf(
                        Material3SettingsItem(
                            icon = MetrolistIcons.Outlined.Sync,
                            title = { Text("Sync volume") },
                            description = { Text("Keep both players at the same volume") },
                            checked = syncVolume,
                            onClick = { Settings.shared.deviceSyncVolumeOverlay = !syncVolume },
                            trailingContent = { SettingsSwitch(checked = syncVolume) },
                        ),
                        Material3SettingsItem(
                            icon = MetrolistIcons.Outlined.Refresh,
                            title = { Text("Automatic resync") },
                            description = { Text("Refresh the pairing every 5 seconds") },
                            checked = autoResync,
                            onClick = { Settings.shared.deviceSyncAutoResync = !autoResync },
                            trailingContent = { SettingsSwitch(checked = autoResync) },
                        ),
                    ),
            )
            if (connection != SyncConnectionState.DISCONNECTED) {
                TextButton(onClick = { manager.disconnect() }) { Text("Disconnect") }
            }
        }
    }
}

@Composable
private fun PairingCard(colorScheme: ColorScheme, modifier: Modifier = Modifier) {
    val manager = DesktopSyncState.manager
    val identity by manager.identity.collectAsState()
    val pairingCode by manager.pairingCode.collectAsState()
    val pairId by manager.pairId.collectAsState()
    val peerDeviceId by manager.peerDeviceId.collectAsState()
    val peerDeviceName by manager.peerDeviceName.collectAsState()
    val peerOnline by manager.peerOnline.collectAsState()
    val connection by manager.connectionState.collectAsState()
    val lanAddress by manager.lanAddress.collectAsState()
    val sharingEnabled by manager.sharingEnabled.collectAsState()
    val logs by manager.logs.collectAsState()
    val mode = Settings.shared.deviceSyncMode
    val relayUrlSetting = Settings.shared.deviceSyncRelayUrl
    var relayUrlInput by remember(relayUrlSetting) {
        mutableStateOf(relayUrlSetting.ifBlank { SyncServer.DEFAULT_URL })
    }
    var joinCode by remember { mutableStateOf("") }

    Surface(modifier = modifier, shape = MaterialTheme.shapes.extraLarge, color = colorScheme.surfaceContainer) {
        Column(
            Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Pair devices", style = MaterialTheme.typography.titleLarge, color = colorScheme.onSurface)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = mode != "lan",
                    onClick = { manager.setMode("relay") },
                    label = { Text("Relay") },
                    leadingIcon = {
                        Icon(
                            MetrolistIcons.Outlined.Link,
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize),
                        )
                    },
                )
                FilterChip(
                    selected = mode == "lan",
                    onClick = { manager.setMode("lan") },
                    label = { Text("LAN") },
                    leadingIcon = {
                        Icon(
                            MetrolistIcons.Outlined.Devices,
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize),
                        )
                    },
                )
            }

            if (mode != "lan") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = relayUrlInput,
                        onValueChange = { relayUrlInput = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Relay URL") },
                        singleLine = true,
                    )
                    TextButton(onClick = { manager.setRelayUrl(relayUrlInput) }) { Text("Save") }
                }
            }

            when {
                pairingCode != null -> {
                    val code = pairingCode.orEmpty()
                    val address = if (mode == "lan" && lanAddress.isNotEmpty()) {
                        lanAddress
                    } else {
                        val candidate = relayUrlInput.trim()
                        if (candidate.startsWith("ws://") || candidate.startsWith("wss://") ||
                            candidate.startsWith("http://") || candidate.startsWith("https://")
                        ) {
                            candidate
                        } else {
                            SyncServer.DEFAULT_URL
                        }
                    }
                    val payload = "axolotlmusic://pair?addr=${URLEncoder.encode(address, "UTF-8")}&code=$code"
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QrCode(text = payload, size = 220.dp)
                        Text(
                            code,
                            style = MaterialTheme.typography.headlineMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurface,
                        )
                        Text(
                            "Scan with the Android app",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                        if (mode == "lan" && lanAddress.isNotEmpty()) {
                            Text(
                                lanAddress,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(onClick = { manager.disconnect() }) { Text("Cancel") }
                    }
                }
                pairId.isNotEmpty() -> {
                    DeviceLine(
                        icon = MetrolistIcons.Outlined.Computer,
                        label = "This desktop",
                        name = identity.deviceName,
                        id = identity.deviceId,
                        online = connection == SyncConnectionState.CONNECTED,
                        colorScheme = colorScheme,
                    )
                    DeviceLine(
                        icon = MetrolistIcons.Outlined.PhoneAndroid,
                        label = "Android app",
                        name = peerDeviceName.ifBlank { "Paired device" },
                        id = peerDeviceId,
                        online = peerOnline,
                        colorScheme = colorScheme,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (sharingEnabled) {
                            TextButton(onClick = { manager.setSharingEnabled(false) }) { Text("Stop sharing") }
                        } else {
                            Button(onClick = { manager.setSharingEnabled(true) }) { Text("Start sharing") }
                        }
                        TextButton(onClick = { manager.disconnect() }) { Text("Disconnect") }
                        TextButton(onClick = { manager.unpair() }) { Text("Unpair") }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        color = colorScheme.surfaceContainerHighest,
                    ) {
                        LazyColumn(
                            Modifier.fillMaxSize().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            itemsIndexed(
                                logs,
                                key = { index, line -> "${line.at}-$index" },
                                contentType = { _, _ -> "log" },
                            ) { _, line ->
                                Text(
                                    line.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                else -> {
                    Button(
                        onClick = { manager.beginPairing(mode, relayUrlInput) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = connection != SyncConnectionState.CONNECTING,
                    ) {
                        Icon(MetrolistIcons.Outlined.Devices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (connection == SyncConnectionState.CONNECTING) "Connecting…" else "Generate QR code",
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = joinCode,
                            onValueChange = { joinCode = it.filter(Char::isDigit).take(6) },
                            modifier = Modifier.weight(1f),
                            label = { Text("Pairing code") },
                            singleLine = true,
                        )
                        TextButton(
                            onClick = {
                                manager.joinPair(joinCode)
                                joinCode = ""
                            },
                            enabled = joinCode.length == 6,
                        ) { Text("Join") }
                    }
                    Text(
                        if (mode == "lan") {
                            "Both devices must be on the same Wi-Fi. The desktop hosts a local relay; no internet needed."
                        } else {
                            "Generate a code here and scan it with the Android app, or enter the phone's code above."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusChip(text: String, active: Boolean, colorScheme: ColorScheme) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (active) colorScheme.primaryContainer else colorScheme.surfaceContainerHighest,
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = if (active) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DeviceLine(
    icon: ImageVector,
    label: String,
    name: String,
    id: String,
    online: Boolean,
    colorScheme: ColorScheme,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(shape = MaterialTheme.shapes.medium, color = colorScheme.surfaceContainerHighest) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.padding(8.dp).size(20.dp),
                tint = colorScheme.onSurfaceVariant,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            Text(
                name.ifBlank { "—" },
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                id.take(8).uppercase(),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = colorScheme.onSurfaceVariant,
            )
        }
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (online) colorScheme.primary else colorScheme.outlineVariant),
        )
    }
}
