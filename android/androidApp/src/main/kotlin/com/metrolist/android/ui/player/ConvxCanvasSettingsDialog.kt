package com.metrolist.android.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.metrolist.shared.api.artwork.CanvasContentSource
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.canvas_source_apple_music
import com.metrolist.shared.generated.resources.canvas_source_convx
import com.metrolist.shared.generated.resources.canvas_source_spotify
import com.metrolist.shared.generated.resources.canvas_source_tidal
import com.metrolist.shared.generated.resources.canvas_source_vivimusic
import com.metrolist.shared.generated.resources.canvas_source_youtube_music_video
import com.metrolist.shared.generated.resources.done
import com.metrolist.shared.generated.resources.v17_canvas_settings
import com.metrolist.shared.generated.resources.v17_canvas_sources
import com.metrolist.shared.generated.resources.v17_move_down
import com.metrolist.shared.generated.resources.v17_move_up
import com.metrolist.shared.generated.resources.v17_output_canvas
import com.metrolist.shared.generated.resources.v17_output_canvas_wifi_only
import com.metrolist.shared.settings.CanvasSource
import com.metrolist.shared.settings.Settings as AppSettings
import org.jetbrains.compose.resources.stringResource

private val CanvasQuickRowShape = RoundedCornerShape(16.dp)

/**
 * The canvas quick settings behind the output sheet: the master switch, the
 * Wi-Fi-only switch, and the per-source switches with manual up/down ordering.
 *
 * Toggling a source or moving it switches the canvas source to Auto, so the
 * edited order and the enabled set are what the player actually tries next.
 */
@Composable
internal fun ConvxCanvasSettingsDialog(onDismiss: () -> Unit) {
    val settings = AppSettings.shared
    val canvasEnabled = settings.isCanvasEnabled
    val wifiOnly = settings.canvasLoadOnlyWifi
    val orderCsv = settings.canvasContentOrder
    val enabledCsv = settings.canvasEnabledSources
    val order = remember(orderCsv) { CanvasContentSource.parseOrder(orderCsv) }
    val enabled = remember(enabledCsv) { CanvasContentSource.parseEnabled(enabledCsv) }
    fun useAuto() {
        if (settings.canvasSource != CanvasSource.AUTO) settings.canvasSource = CanvasSource.AUTO
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier =
                Modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xFF141414))
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.v17_canvas_settings),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
            )
            ConvxCanvasSwitchRow(
                title = stringResource(Res.string.v17_output_canvas),
                icon = Icons.Rounded.Movie,
                checked = canvasEnabled,
                enabled = true,
                onToggle = { settings.playerCanvasEnabled = !settings.isCanvasEnabled },
            )
            ConvxCanvasSwitchRow(
                title = stringResource(Res.string.v17_output_canvas_wifi_only),
                icon = Icons.Rounded.Wifi,
                checked = wifiOnly,
                enabled = canvasEnabled,
                onToggle = { settings.canvasLoadOnlyWifi = !settings.canvasLoadOnlyWifi },
            )
            Text(
                text = stringResource(Res.string.v17_canvas_sources),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
            )
            order.forEachIndexed { index, source ->
                ConvxCanvasSourceRow(
                    label = stringResource(source.labelRes()),
                    checked = source in enabled,
                    canMoveUp = index > 0,
                    canMoveDown = index < order.lastIndex,
                    onToggle = {
                        val next = if (source in enabled) enabled - source else enabled + source
                        settings.canvasEnabledSources = CanvasContentSource.serializeEnabled(next)
                        useAuto()
                    },
                    onMoveUp = {
                        val next = order.toMutableList().apply { add(index - 1, removeAt(index)) }
                        settings.canvasContentOrder = CanvasContentSource.serialize(next)
                        useAuto()
                    },
                    onMoveDown = {
                        val next = order.toMutableList().apply { add(index + 1, removeAt(index)) }
                        settings.canvasContentOrder = CanvasContentSource.serialize(next)
                        useAuto()
                    },
                )
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text(text = stringResource(Res.string.done), color = Color.White.copy(alpha = 0.9f))
            }
        }
    }
}

private fun CanvasContentSource.labelRes() =
    when (this) {
        CanvasContentSource.SPOTIFY_CANVAS -> Res.string.canvas_source_spotify
        CanvasContentSource.APPLE_MUSIC -> Res.string.canvas_source_apple_music
        CanvasContentSource.VIVIMUSIC -> Res.string.canvas_source_vivimusic
        CanvasContentSource.TIDAL -> Res.string.canvas_source_tidal
        CanvasContentSource.CONVX -> Res.string.canvas_source_convx
        CanvasContentSource.YOUTUBE_MUSIC_VIDEO -> Res.string.canvas_source_youtube_music_video
    }

@Composable
private fun ConvxCanvasSwitchRow(
    title: String,
    icon: ImageVector,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(CanvasQuickRowShape)
                .background(Color.White.copy(alpha = 0.05f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = enabled,
                ) { onToggle() }
                .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = if (enabled) 0.8f else 0.3f),
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.size(13.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = if (enabled) 0.88f else 0.35f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = { onToggle() }, enabled = enabled)
    }
}

@Composable
private fun ConvxCanvasSourceRow(
    label: String,
    checked: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggle: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(CanvasQuickRowShape)
                .background(Color.White.copy(alpha = 0.05f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { onToggle() }
                .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.07f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Movie,
                contentDescription = null,
                tint = Color.White.copy(alpha = if (checked) 0.78f else 0.32f),
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.size(11.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = if (checked) 0.88f else 0.42f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(30.dp)) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowUp,
                contentDescription = stringResource(Res.string.v17_move_up),
                tint = Color.White.copy(alpha = if (canMoveUp) 0.75f else 0.2f),
                modifier = Modifier.size(20.dp),
            )
        }
        IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(30.dp)) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(Res.string.v17_move_down),
                tint = Color.White.copy(alpha = if (canMoveDown) 0.75f else 0.2f),
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.size(2.dp))
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}
