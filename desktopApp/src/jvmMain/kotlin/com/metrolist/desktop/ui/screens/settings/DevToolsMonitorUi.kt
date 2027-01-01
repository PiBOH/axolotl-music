@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.desktop.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.ui.DesktopDensityProvider
import com.metrolist.desktop.ui.theme.MetrolistTheme
import com.metrolist.desktop.utils.DevToolsMode
import com.metrolist.desktop.utils.DevToolsMonitor
import com.metrolist.desktop.utils.StartupMetrics
import com.metrolist.desktop.utils.SystemStats
import com.metrolist.desktop.utils.formatMonitorBytes
import com.metrolist.desktop.utils.formatMonitorPercent
import com.metrolist.desktop.utils.formatMonitorSpeed
import com.metrolist.desktop.utils.formatMonitorUptime
import com.metrolist.desktop.utils.monitorTitleBarText
import com.metrolist.desktop.utils.rememberDesktopLogoPainter
import com.metrolist.desktop.window.DesktopWindow
import androidx.compose.ui.window.rememberWindowState
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.youtube.playback.PlaybackEventLog
import java.util.Locale
import kotlin.math.roundToInt

/** Measures the composition frame rate while the monitor is on screen. */
@Composable
internal fun rememberFrameRate(): State<Float> {
    val fps = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var frames = 0
        var windowStart = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                frames++
                val elapsed = now - windowStart
                if (elapsed >= 1_000_000_000L) {
                    fps.floatValue = frames * 1_000_000_000f / elapsed
                    frames = 0
                    windowStart = now
                }
            }
        }
    }
    return fps
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Full monitor content, shared by the overlay, the floating window and the Monitor page. */
@Composable
fun DevToolsPanel(
    stats: SystemStats,
    fps: Float,
    modifier: Modifier = Modifier,
) {
    val events = PlaybackEventLog.events.value
    val lastEvent = events.lastOrNull()
    Column(modifier.padding(12.dp)) {
        StatRow("FPS", if (fps > 0f) "%.0f".format(Locale.ROOT, fps) else "—")
        StatRow("CPU · process", formatMonitorPercent(stats.cpuProcess))
        StatRow("CPU · system", formatMonitorPercent(stats.cpuSystem))
        StatRow("RAM · process", formatMonitorBytes(stats.processRamBytes))
        StatRow("Heap", "${formatMonitorBytes(stats.heapUsedBytes)} / ${formatMonitorBytes(stats.heapMaxBytes)}")
        StatRow(
            "RAM · system",
            if (stats.sysRamTotalBytes >= 0) {
                "${formatMonitorBytes(stats.sysRamUsedBytes)} / ${formatMonitorBytes(stats.sysRamTotalBytes)}"
            } else {
                "—"
            },
        )
        StatRow("Network ↓", formatMonitorSpeed(stats.netDownBps))
        StatRow("Network ↑", formatMonitorSpeed(stats.netUpBps))
        StatRow(
            "Total traffic",
            "↓ ${formatMonitorBytes(stats.netDownTotalBytes)} · ↑ ${formatMonitorBytes(stats.netUpTotalBytes)}",
        )
        StatRow("Threads", stats.threadCount.toString())
        StatRow("Uptime", formatMonitorUptime(stats.uptimeMs))
        StatRow("GPU", stats.gpuDevice.ifBlank { "—" })
        StatRow("System", "${stats.osName} · Java ${stats.javaVersion} · ${stats.availableProcessors} cores")
        HorizontalDivider(Modifier.padding(vertical = 6.dp))
        StatRow(
            "Startup",
            buildString {
                append("win ")
                append(StartupMetrics.windowShownMs.takeIf { it >= 0 }?.let { "${it}ms" } ?: "—")
                append(" · backend ")
                append(StartupMetrics.backendReadyMs.takeIf { it >= 0 }?.let { "${it}ms" } ?: "—")
                append(" · frame ")
                append(StartupMetrics.appFrameMs.takeIf { it >= 0 }?.let { "${it}ms" } ?: "—")
            },
        )
        StatRow(
            "Playback events",
            if (lastEvent == null) {
                "${events.size} · none yet"
            } else {
                "${events.size} · ${lastEvent.kind.name} ${lastEvent.message.take(48)}"
            },
        )
    }
}

/** Draggable corner pill shown over the app in OVERLAY mode. */
@Composable
fun BoxScope.DevToolsOverlay() {
    val stats by DevToolsMonitor.stats.collectAsState()
    val movable by DevToolsMonitor.movable.collectAsState()
    val fps by rememberFrameRate()
    var expanded by remember { mutableStateOf(false) }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }

    Surface(
        modifier =
            Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .then(
                    if (movable) {
                        Modifier.pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                offsetX += dragAmount.x
                                offsetY += dragAmount.y
                            }
                        }
                    } else {
                        Modifier
                    },
                ),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "DEV",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "FPS ${if (fps > 0f) "%.0f".format(Locale.ROOT, fps) else "—"}" + stats.monitorTitleBarText(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    if (expanded) "−" else "+",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            if (expanded) {
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                DevToolsPanel(stats, fps, Modifier.width(320.dp))
            }
        }
    }
}

/** Standalone always-on-top monitor window shown in WINDOW mode. */
@Composable
fun DevToolsFloatingWindow(onClose: () -> Unit) {
    val stats by DevToolsMonitor.stats.collectAsState()
    val fps by rememberFrameRate()
    DesktopWindow(
        onCloseRequest = onClose,
        title = "Performance monitor",
        state = rememberWindowState(size = DpSize(400.dp, 640.dp)),
        icon = rememberDesktopLogoPainter(),
        alwaysOnTop = true,
        minimumSize = DpSize(320.dp, 420.dp),
    ) {
        DesktopDensityProvider {
            MetrolistTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.fillMaxSize().padding(top = 8.dp)) {
                        Row(
                            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Performance monitor",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = onClose) { Text("Close") }
                        }
                        DevToolsPanel(stats, fps, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

/** The Monitor sub-page in Developer options. */
@Composable
fun PerformanceMonitorSection(colorScheme: ColorScheme) {
    val enabled by DevToolsMonitor.enabled.collectAsState()
    val mode by DevToolsMonitor.mode.collectAsState()
    val movable by DevToolsMonitor.movable.collectAsState()
    val stats by DevToolsMonitor.stats.collectAsState()
    val fps by rememberFrameRate()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Material3SettingsGroup(
            colorScheme = colorScheme,
            items =
                listOf(
                    Material3SettingsItem(
                        icon = MetrolistIcons.Filled.Speed,
                        title = { Text("Performance monitor") },
                        description = { Text("Live FPS, CPU, process RAM, heap, network, startup and playback timing") },
                        checked = enabled,
                        onClick = { DevToolsMonitor.setEnabled(!enabled) },
                        trailingContent = { SettingsSwitch(checked = enabled) },
                    ),
                ),
        )
        Material3SettingsGroup(
            title = "Display mode",
            colorScheme = colorScheme,
            items =
                DevToolsMode.entries.map { option ->
                    Material3SettingsItem(
                        leadingContent = {
                            RadioButton(selected = mode == option, onClick = null)
                        },
                        title = {
                            Text(
                                when (option) {
                                    DevToolsMode.OVERLAY -> "Overlay"
                                    DevToolsMode.WINDOW -> "Floating window"
                                    DevToolsMode.TITLE_BAR -> "Title bar"
                                },
                            )
                        },
                        description = {
                            Text(
                                when (option) {
                                    DevToolsMode.OVERLAY -> "Draggable pill in the bottom-right corner"
                                    DevToolsMode.WINDOW -> "Separate always-on-top window"
                                    DevToolsMode.TITLE_BAR -> "CPU and RAM appended to the window title"
                                },
                            )
                        },
                        onClick = { DevToolsMonitor.setMode(option) },
                    )
                },
        )
        Material3SettingsGroup(
            colorScheme = colorScheme,
            items =
                listOf(
                    Material3SettingsItem(
                        title = { Text("Movable overlay") },
                        description = { Text("Drag the overlay pill anywhere in the window") },
                        checked = movable,
                        onClick = { DevToolsMonitor.setMovable(!movable) },
                        trailingContent = { SettingsSwitch(checked = movable, enabled = mode == DevToolsMode.OVERLAY) },
                        enabled = mode == DevToolsMode.OVERLAY,
                    ),
                ),
        )
        Surface(
            shape = MaterialTheme.shapes.large,
            color = colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            DevToolsPanel(stats, fps, Modifier.fillMaxWidth())
        }
    }
}
