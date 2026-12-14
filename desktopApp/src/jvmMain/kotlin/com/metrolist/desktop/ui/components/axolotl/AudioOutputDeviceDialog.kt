package com.metrolist.desktop.ui.components.axolotl

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.icons.MetrolistIcons
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Mixer

/**
 * The frozen full player's audio output picker, on the current engine: the
 * names are the Java Sound mixers the FFmpeg renderer opens its line on.
 */
@Composable
fun AudioOutputDeviceDialog(onDismiss: () -> Unit) {
    var devices by remember { mutableStateOf(emptyList<Mixer.Info>()) }
    var selected by remember { mutableStateOf(Settings.shared.audioOutputDevice) }

    LaunchedEffect(Unit) {
        devices = runCatching { AudioSystem.getMixerInfo().toList() }.getOrDefault(emptyList())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("axolotl-audio-device-dialog"),
        title = { Text("Audio Output Device") },
        text = {
            Column {
                Text(
                    "The choice applies from the next track.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    item {
                        DeviceRow(
                            name = "",
                            label = "Autoselect device (System Default)",
                            subtitle = null,
                            isSelected = selected.isBlank(),
                            onSelect = {
                                Settings.shared.audioOutputDevice = ""
                                selected = ""
                            },
                        )
                    }
                    items(devices, key = { it.name }) { device ->
                        DeviceRow(
                            name = device.name,
                            label = device.description.ifBlank { device.name },
                            subtitle = device.name.takeIf { it != device.description },
                            isSelected = selected == device.name,
                            onSelect = {
                                Settings.shared.audioOutputDevice = device.name
                                selected = device.name
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun DeviceRow(
    name: String,
    label: String,
    subtitle: String?,
    isSelected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onSelect)
                .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = isSelected, onClick = onSelect)
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        if (name.isEmpty()) {
            Icon(
                MetrolistIcons.AutoMirrored.Filled.VolumeUp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
