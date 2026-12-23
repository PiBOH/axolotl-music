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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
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

/**
 * Device Sync settings page: identity on the left, pairing + terminal on the
 * right. Material 3 window breakpoints: compact (<600 dp) and medium
 * (600–839 dp) stack the two cards in one list with a fixed pairing-card
 * height; expanded (>=840 dp) shows them side by side.
 */
@Composable
fun DeviceSyncScreen(colorScheme: ColorScheme) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = maxWidth
        if (width >= 840.dp) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                IdentityCard(
                    colorScheme = colorScheme,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                PairingCard(
                    colorScheme = colorScheme,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        } else {
            val horizontalPadding = if (width < 600.dp) 16.dp else 24.dp
            LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = horizontalPadding, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(if (width < 600.dp) 16.dp else 20.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                item(key = "identity", contentType = "identity") {
                    IdentityCard(colorScheme = colorScheme, scrollable = false, modifier = Modifier.fillMaxWidth())
                }
                item(key = "pairing", contentType = "pairing") {
                    PairingCard(
                        colorScheme = colorScheme,
                        modifier = Modifier.fillMaxWidth().height(if (width < 600.dp) 520.dp else 540.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CardBadge(
    icon: ImageVector,
    colorScheme: ColorScheme,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(52.dp).clip(CircleShape).background(colorScheme.primaryContainer),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = colorScheme.onPrimaryContainer,
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
private fun IdentityCard(
    colorScheme: ColorScheme,
    scrollable: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val manager = DesktopSyncState.manager
    val identity by manager.identity.collectAsState()
    val connection by manager.connectionState.collectAsState()
    val lanAddress by manager.lanAddress.collectAsState()
    val pairId by manager.pairId.collectAsState()
    val mode = Settings.shared.deviceSyncMode
    val syncVolume = Settings.shared.deviceSyncVolumeOverlay
    val autoResync = Settings.shared.deviceSyncAutoResync
    val relayUrlSetting = Settings.shared.deviceSyncRelayUrl
    var relayDraft by remember(relayUrlSetting) {
        mutableStateOf(relayUrlSetting.ifBlank { SyncServer.DEFAULT_URL })
    }
    val contentModifier =
        if (scrollable) {
            Modifier.fillMaxSize().verticalScrollWithDrag(rememberScrollState())
        } else {
            Modifier.fillMaxWidth()
        }

    Surface(modifier = modifier, shape = RoundedCornerShape(28.dp), color = colorScheme.surfaceContainer) {
        Column(
            contentModifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CardBadge(MetrolistIcons.Outlined.Sync, colorScheme)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Axolotl Music DE",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                    )
                    Text(
                        identity.deviceName.ifBlank { "This desktop" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Text(
                "Device ID  ${identity.deviceId}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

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

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "CONNECTION",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurfaceVariant,
                )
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
            }

            if (mode != "lan") {
                OutlinedTextField(
                    value = relayDraft,
                    onValueChange = { relayDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Relay URL") },
                    singleLine = true,
                )
                TextButton(
                    onClick = { manager.setRelayUrl(relayDraft) },
                    enabled = relayDraft.trim() != relayUrlSetting.trim(),
                ) {
                    Text("Save relay URL")
                }
            } else {
                Text(
                    "The phone connects to this computer on the same Wi-Fi. The LAN relay starts when you generate the code.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }

            if (connection != SyncConnectionState.DISCONNECTED || pairId.isNotEmpty()) {
                TextButton(onClick = { manager.disconnect() }) { Text("Disconnect") }
            }
        }
    }
}

@Composable
private fun PairingCard(
    colorScheme: ColorScheme,
    modifier: Modifier = Modifier,
) {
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
    var pairingRequested by remember { mutableStateOf(false) }
    var joinCode by remember { mutableStateOf("") }

    LaunchedEffect(pairId) {
        if (pairId.isNotEmpty()) pairingRequested = false
    }

    Surface(modifier = modifier, shape = RoundedCornerShape(28.dp), color = colorScheme.surfaceContainerHigh) {
        Box(Modifier.fillMaxSize().padding(20.dp)) {
            when {
                pairId.isNotEmpty() -> {
                    PairedTerminal(
                        colorScheme = colorScheme,
                        desktopName = identity.deviceName.ifBlank { "This desktop" },
                        desktopId = identity.deviceId,
                        desktopConnected = connection == SyncConnectionState.CONNECTED,
                        peerDeviceName = peerDeviceName,
                        peerDeviceId = peerDeviceId,
                        peerOnline = peerOnline,
                        sharingEnabled = sharingEnabled,
                        logs = logs,
                        onToggleSharing = { manager.setSharingEnabled(!sharingEnabled) },
                        onDisconnect = { manager.disconnect() },
                        onUnpair = { manager.unpair() },
                    )
                }

                pairingRequested || pairingCode != null -> {
                    val code = pairingCode.orEmpty()
                    val address =
                        if (mode == "lan" && lanAddress.isNotEmpty()) {
                            lanAddress
                        } else {
                            val candidate = relayUrlSetting.trim()
                            if (candidate.startsWith("ws://") || candidate.startsWith("wss://") ||
                                candidate.startsWith("http://") || candidate.startsWith("https://")
                            ) {
                                candidate
                            } else {
                                SyncServer.DEFAULT_URL
                            }
                        }
                    val payload = "axolotlmusic://pair?addr=${URLEncoder.encode(address, "UTF-8")}&code=$code"
                    PairingQr(
                        colorScheme = colorScheme,
                        pairCode = code,
                        qrContent = if (code.isNotBlank()) payload else "",
                        connection = connection,
                        lanAddress = if (mode == "lan") lanAddress else "",
                        onCancel = {
                            pairingRequested = false
                            manager.disconnect()
                        },
                    )
                }

                else -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CardBadge(MetrolistIcons.Outlined.Devices, colorScheme)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Pair devices",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface,
                                )
                                Text(
                                    "Generate a code for the Android app, or join with the phone's code",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Button(
                                    onClick = {
                                        pairingRequested = true
                                        manager.beginPairing(mode, relayUrlSetting)
                                    },
                                    enabled = connection != SyncConnectionState.CONNECTING,
                                ) {
                                    Icon(
                                        MetrolistIcons.Outlined.Devices,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Generate QR code")
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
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
        }
    }
}

@Composable
private fun PairingQr(
    colorScheme: ColorScheme,
    pairCode: String,
    qrContent: String,
    connection: SyncConnectionState,
    lanAddress: String,
    onCancel: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (pairCode.isBlank() || qrContent.isBlank()) {
            CircularProgressIndicator()
            Text(
                if (connection == SyncConnectionState.ERROR) {
                    "Relay unreachable. Check the URL and try again."
                } else {
                    "Generating pairing code…"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (connection == SyncConnectionState.ERROR) colorScheme.error else colorScheme.onSurfaceVariant,
            )
        } else {
            QrCode(text = qrContent, size = 220.dp)
            Text(
                pairCode,
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface,
            )
            Text(
                "Scan with the Android app",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
            )
            if (lanAddress.isNotEmpty()) {
                Text(
                    lanAddress,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
        OutlinedButton(onClick = onCancel) { Text("Cancel") }
    }
}

@Composable
private fun PairedTerminal(
    colorScheme: ColorScheme,
    desktopName: String,
    desktopId: String,
    desktopConnected: Boolean,
    peerDeviceName: String,
    peerDeviceId: String,
    peerOnline: Boolean,
    sharingEnabled: Boolean,
    logs: List<com.metrolist.desktop.sync.SyncLogLine>,
    onToggleSharing: () -> Unit,
    onDisconnect: () -> Unit,
    onUnpair: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CardBadge(MetrolistIcons.Outlined.PhoneAndroid, colorScheme)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Paired",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                )
                Text(
                    when {
                        !peerOnline -> "Phone offline — open the Android app to reconnect"
                        sharingEnabled -> "Phone online · sharing playback, settings and library"
                        else -> "Phone online · sharing is paused"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (peerOnline) colorScheme.primary else colorScheme.onSurfaceVariant,
                )
            }
        }

        DeviceLine(
            icon = MetrolistIcons.Outlined.Computer,
            label = "This desktop",
            name = desktopName,
            id = desktopId,
            online = desktopConnected,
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

        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(16.dp),
            color = colorScheme.surfaceContainerLowest,
        ) {
            if (logs.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "Waiting for the first packet…",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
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
                            color = if (line.text.contains(" ERR ")) colorScheme.error else colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.weight(1f))
            if (sharingEnabled) {
                TextButton(onClick = onToggleSharing) { Text("Stop sharing") }
            } else {
                Button(onClick = onToggleSharing) { Text("Start sharing") }
            }
            TextButton(onClick = onDisconnect) { Text("Disconnect") }
            TextButton(onClick = onUnpair) { Text("Unpair") }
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
                if (id.isBlank()) "waiting for the device id" else id.take(24).uppercase(),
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
