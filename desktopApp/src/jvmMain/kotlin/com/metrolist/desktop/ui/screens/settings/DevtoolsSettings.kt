@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.desktop.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.metrolist.desktop.crash.DesktopCrashRecovery
import com.metrolist.desktop.state.app.UiState
import com.metrolist.desktop.utils.AppLogger
import com.metrolist.desktop.utils.DesktopRenderBackend
import com.metrolist.desktop.utils.DevToolsMonitor
import com.metrolist.desktop.utils.desktopRenderBackends
import com.metrolist.innertubex.extraction.strategy.PlaybackClientCatalog
import com.metrolist.innertubex.extraction.strategy.PlaybackClientManifest
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.crash_logs
import com.metrolist.shared.generated.resources.crash_restart
import com.metrolist.shared.generated.resources.devtools_playback_client
import com.metrolist.shared.generated.resources.devtools_playback_client_automatic
import com.metrolist.shared.generated.resources.devtools_playback_client_automatic_description
import com.metrolist.shared.generated.resources.devtools_playback_client_diagnostics_description
import com.metrolist.shared.generated.resources.devtools_playback_client_legend_access
import com.metrolist.shared.generated.resources.devtools_playback_client_legend_content
import com.metrolist.shared.generated.resources.devtools_playback_client_sabr_first
import com.metrolist.shared.generated.resources.devtools_playback_client_sabr_first_description
import com.metrolist.shared.generated.resources.devtools_render_backend
import com.metrolist.shared.generated.resources.devtools_render_backend_auto
import com.metrolist.shared.generated.resources.devtools_render_backend_description
import com.metrolist.shared.generated.resources.devtools_render_backend_direct3d
import com.metrolist.shared.generated.resources.devtools_render_backend_metal
import com.metrolist.shared.generated.resources.devtools_render_backend_opengl
import com.metrolist.shared.generated.resources.devtools_render_backend_software
import com.metrolist.shared.generated.resources.devtools_switch_description
import com.metrolist.shared.generated.resources.devtools_title
import com.metrolist.shared.generated.resources.settings_crash_reports_summary
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.crash.CrashLogsScreen
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.settings.CapabilityStatusKey
import com.metrolist.shared.ui.settings.ClientAccessKey
import com.metrolist.shared.ui.settings.ClientAccessLabel
import com.metrolist.shared.ui.settings.ClientCapabilityChips
import com.metrolist.shared.ui.utils.DragScrollableColumn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import java.awt.Desktop
import java.io.File

private enum class DevToolsSection(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
) {
    DIAGNOSTICS("Diagnostics", "Application logs, live log, crash logs", MetrolistIcons.Outlined.Warning),
    PLAYBACK("Playback", "Playback client and detailed logging", MetrolistIcons.Filled.Speed),
    RENDERING("Rendering", "Render backend and restart", MetrolistIcons.Outlined.Computer),
    MONITOR("Monitor", "Live performance overlay, window or title bar", MetrolistIcons.Outlined.BarChart),
    ADVANCED("Advanced", "Master switch and reset overrides", MetrolistIcons.Outlined.Settings),
}

@Composable
fun DevtoolsSettingsScreen(colorScheme: ColorScheme) {
    var showCrashLogs by remember { mutableStateOf(false) }
    var showLiveLog by remember { mutableStateOf(false) }
    var section by remember { mutableStateOf<DevToolsSection?>(null) }
    var overridesRevision by remember { mutableIntStateOf(0) }

    if (showCrashLogs) {
        CrashLogsScreen(DesktopCrashRecovery.store, onClose = { showCrashLogs = false }, onShare = DesktopCrashRecovery::share)
        return
    }
    if (showLiveLog) {
        LiveLogDialog(onClose = { showLiveLog = false })
    }

    when (section) {
        null -> {
            DevToolsHome(
                colorScheme = colorScheme,
                onOpen = { section = it },
            )
        }

        DevToolsSection.DIAGNOSTICS -> {
            DevToolsDiagnostics(
                colorScheme = colorScheme,
                onBack = { section = null },
                onOpenLiveLog = { showLiveLog = true },
                onOpenCrashLogs = { showCrashLogs = true },
            )
        }

        DevToolsSection.PLAYBACK -> {
            DevToolsPlayback(
                colorScheme = colorScheme,
                revision = overridesRevision,
                onBack = { section = null },
            )
        }

        DevToolsSection.RENDERING -> {
            DevToolsRendering(
                colorScheme = colorScheme,
                onBack = { section = null },
                onResetOverride = { overridesRevision++ },
            )
        }

        DevToolsSection.MONITOR -> {
            DevToolsSectionPage(
                section = DevToolsSection.MONITOR,
                onBack = { section = null },
            ) {
                item { PerformanceMonitorSection(colorScheme) }
            }
        }

        DevToolsSection.ADVANCED -> {
            DevToolsAdvanced(
                colorScheme = colorScheme,
                onBack = { section = null },
                onResetOverrides = { overridesRevision++ },
            )
        }
    }
}

@Composable
private fun SectionHeader(
    section: DevToolsSection,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(MetrolistIcons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Column {
            Text(section.title, style = MaterialTheme.typography.titleLarge)
            Text(
                section.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DevToolsSectionPage(
    section: DevToolsSection,
    onBack: () -> Unit,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    DragScrollableColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 28.dp),
    ) {
        item { SectionHeader(section, onBack) }
        content()
    }
}

@Composable
private fun DevToolsHome(
    colorScheme: ColorScheme,
    onOpen: (DevToolsSection) -> Unit,
) {
    DragScrollableColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 28.dp),
    ) {
        item {
            Material3SettingsGroup(
                colorScheme = colorScheme,
                searchKeywords = listOf("devtools", "diagnostics", "playback", "rendering", "monitor", "advanced"),
                items =
                    DevToolsSection.entries.map { section ->
                        Material3SettingsItem(
                            icon = section.icon,
                            title = { Text(section.title) },
                            description = { Text(section.subtitle) },
                            onClick = { onOpen(section) },
                        )
                    },
            )
        }
    }
}

@Composable
private fun DevToolsDiagnostics(
    colorScheme: ColorScheme,
    onBack: () -> Unit,
    onOpenLiveLog: () -> Unit,
    onOpenCrashLogs: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    DevToolsSectionPage(DevToolsSection.DIAGNOSTICS, onBack) {
        item {
            Material3SettingsGroup(
                colorScheme = colorScheme,
                items =
                    listOf(
                        Material3SettingsItem(
                            icon = MetrolistIcons.Outlined.Info,
                            title = { Text("Application logs") },
                            description = { Text("Read, copy and export app.log") },
                            onClick = { UiState.showLogViewer = true },
                        ),
                        Material3SettingsItem(
                            icon = MetrolistIcons.Outlined.Refresh,
                            title = { Text("Live log") },
                            description = { Text("Follow app and category logs as they are written") },
                            onClick = onOpenLiveLog,
                        ),
                        Material3SettingsItem(
                            icon = MetrolistIcons.Outlined.Warning,
                            title = { Text(stringResource(Res.string.crash_logs)) },
                            description = { Text(stringResource(Res.string.settings_crash_reports_summary)) },
                            onClick = onOpenCrashLogs,
                        ),
                        Material3SettingsItem(
                            icon = MetrolistIcons.Outlined.Settings,
                            title = { Text("Open log folder") },
                            description = { Text(AppLogger.getLogDirectory().absolutePath) },
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    runCatching {
                                        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                                            Desktop.getDesktop().open(AppLogger.getLogDirectory())
                                        }
                                    }
                                }
                            },
                        ),
                    ),
            )
        }
        item { PlaybackEventLogSection() }
    }
}

@Composable
private fun DevToolsPlayback(
    colorScheme: ColorScheme,
    revision: Int,
    onBack: () -> Unit,
) {
    var loggingEnabled by remember { mutableStateOf(Settings.shared.enableLogging) }
    val storedClientId = Settings.shared.devtoolsPlaybackClient
    val initialClientId =
        storedClientId.takeIf(PlaybackClientCatalog::isDevtoolsSelectionAllowed)
            ?: PlaybackClientCatalog.AUTOMATIC_ID
    var selectedClientId by remember(revision) { mutableStateOf(initialClientId) }
    LaunchedEffect(initialClientId, storedClientId) {
        if (initialClientId != storedClientId) {
            Settings.shared.devtoolsPlaybackClient = initialClientId
        }
    }
    val automaticTitle = stringResource(Res.string.devtools_playback_client_automatic)
    val automaticDescription = stringResource(Res.string.devtools_playback_client_automatic_description)
    val sabrFirstTitle = stringResource(Res.string.devtools_playback_client_sabr_first)
    val sabrFirstDescription = stringResource(Res.string.devtools_playback_client_sabr_first_description)
    val options =
        remember(automaticTitle, automaticDescription, sabrFirstTitle, sabrFirstDescription) {
            listOf(
                ClientRow(
                    id = PlaybackClientCatalog.AUTOMATIC_ID,
                    title = automaticTitle,
                    description = automaticDescription,
                ),
                ClientRow(
                    id = PlaybackClientCatalog.SABR_FIRST_ID,
                    title = sabrFirstTitle,
                    description = sabrFirstDescription,
                ),
            ) +
                PlaybackClientCatalog.devtoolsOverrideOptions.map { option ->
                    ClientRow(
                        id = option.id,
                        title = option.displayName,
                        description =
                            "${option.client.clientName} ·\u00a0${option.client.clientVersion} ·\u00a0" +
                                if (option.client.useSabr) "SABR" else "Direct",
                        manifest = option.manifest,
                    )
                }
        }

    DevToolsSectionPage(DevToolsSection.PLAYBACK, onBack) {
        item {
            Material3SettingsGroup(
                colorScheme = colorScheme,
                items =
                    listOf(
                        Material3SettingsItem(
                            icon = MetrolistIcons.Outlined.Info,
                            title = { Text("Detailed logging") },
                            description = { Text("Write verbose app and playback log lines; same switch as Privacy → Diagnostic logging") },
                            checked = loggingEnabled,
                            trailingContent = { SettingsSwitch(checked = loggingEnabled) },
                            onClick = {
                                loggingEnabled = !loggingEnabled
                                Settings.shared.enableLogging = loggingEnabled
                                AppLogger.setEnabled(loggingEnabled)
                            },
                        ),
                    ),
            )
        }
        item {
            Material3SettingsGroup(
                title = stringResource(Res.string.devtools_playback_client),
                colorScheme = colorScheme,
                searchKeywords = listOf("playback", "client", "SABR", "streaming", "YouTube"),
                items =
                    listOf(
                        Material3SettingsItem(
                            title = {
                                Text(
                                    stringResource(Res.string.devtools_playback_client_diagnostics_description),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            },
                            enabled = true,
                            onClick = null,
                        ),
                        Material3SettingsItem(
                            title = { Text(stringResource(Res.string.devtools_playback_client_legend_content)) },
                            description = {
                                CapabilityStatusKey(Modifier.padding(top = 8.dp))
                            },
                            enabled = true,
                            onClick = null,
                        ),
                        Material3SettingsItem(
                            title = { Text(stringResource(Res.string.devtools_playback_client_legend_access)) },
                            description = {
                                ClientAccessKey(Modifier.padding(top = 8.dp))
                            },
                            enabled = true,
                            onClick = null,
                        ),
                    ) +
                        options.map { option ->
                            Material3SettingsItem(
                                leadingContent = {
                                    RadioButton(
                                        selected = selectedClientId == option.id,
                                        enabled = option.enabled,
                                        onClick = null,
                                    )
                                },
                                title = { Text(option.title) },
                                description = {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(option.description)
                                        option.manifest?.let { manifest ->
                                            ClientCapabilityChips(manifest)
                                            ClientAccessLabel(manifest.authentication)
                                        }
                                    }
                                },
                                enabled = option.enabled,
                                onClick = {
                                    selectedClientId = option.id
                                    Settings.shared.devtoolsPlaybackClient = option.id
                                },
                            )
                        },
            )
        }
    }
}

@Composable
private fun DevToolsRendering(
    colorScheme: ColorScheme,
    onBack: () -> Unit,
    onResetOverride: () -> Unit,
) {
    var resetRevision by remember { mutableIntStateOf(0) }
    DevToolsSectionPage(DevToolsSection.RENDERING, onBack) {
        item {
            RenderBackendSettings(colorScheme, resetRevision)
        }
        item {
            Material3SettingsGroup(
                colorScheme = colorScheme,
                items =
                    listOf(
                        Material3SettingsItem(
                            icon = MetrolistIcons.Outlined.Refresh,
                            title = { Text("Reset render backend") },
                            description = { Text("Set the render backend back to Automatic") },
                            onClick = {
                                Settings.shared.desktopRenderBackend = DesktopRenderBackend.AUTO.name
                                resetRevision++
                                onResetOverride()
                            },
                        ),
                    ),
            )
        }
    }
}

@Composable
private fun DevToolsAdvanced(
    colorScheme: ColorScheme,
    onBack: () -> Unit,
    onResetOverrides: () -> Unit,
) {
    var devtoolsEnabled by remember { mutableStateOf(Settings.shared.devtoolsUnlocked) }
    DevToolsSectionPage(DevToolsSection.ADVANCED, onBack) {
        item {
            Material3SettingsGroup(
                colorScheme = colorScheme,
                items =
                    listOf(
                        Material3SettingsItem(
                            title = { Text(stringResource(Res.string.devtools_title)) },
                            description = { Text(stringResource(Res.string.devtools_switch_description)) },
                            trailingContent = { SettingsSwitch(checked = devtoolsEnabled) },
                            checked = devtoolsEnabled,
                            onClick = {
                                devtoolsEnabled = !devtoolsEnabled
                                Settings.shared.setDevtoolsEnabled(devtoolsEnabled)
                                if (!devtoolsEnabled) DevToolsMonitor.setEnabled(false)
                            },
                        ),
                    ),
            )
        }
        item {
            Material3SettingsGroup(
                colorScheme = colorScheme,
                items =
                    listOf(
                        Material3SettingsItem(
                            icon = MetrolistIcons.Outlined.Refresh,
                            title = { Text("Reset overrides") },
                            description = { Text("Restore automatic playback client and render backend; keep logs and monitor settings") },
                            onClick = {
                                Settings.shared.devtoolsPlaybackClient = PlaybackClientCatalog.AUTOMATIC_ID
                                Settings.shared.devtoolsBenchmarkClients = ""
                                Settings.shared.desktopRenderBackend = DesktopRenderBackend.AUTO.name
                                onResetOverrides()
                            },
                        ),
                    ),
            )
        }
    }
}

@Composable
private fun RenderBackendSettings(
    colorScheme: ColorScheme,
    revision: Int,
) {
    val backends = remember { desktopRenderBackends() }
    var selected by remember(revision) {
        mutableStateOf(backends.firstOrNull { it.name == Settings.shared.desktopRenderBackend } ?: DesktopRenderBackend.AUTO)
    }
    Material3SettingsGroup(
        title = stringResource(Res.string.devtools_render_backend),
        colorScheme = colorScheme,
        items =
            listOf(
                Material3SettingsItem(
                    title = { Text(stringResource(Res.string.devtools_render_backend_description)) },
                    trailingContent = {
                        TextButton(onClick = { UiState.restartRequested = true }, shapes = ButtonDefaults.shapes()) {
                            Text(stringResource(Res.string.crash_restart))
                        }
                    },
                ),
            ) +
                backends.map { backend ->
                    Material3SettingsItem(
                        leadingContent = { RadioButton(selected = selected == backend, onClick = null) },
                        title = {
                            Text(
                                stringResource(
                                    when (backend) {
                                        DesktopRenderBackend.AUTO -> Res.string.devtools_render_backend_auto
                                        DesktopRenderBackend.DIRECT3D -> Res.string.devtools_render_backend_direct3d
                                        DesktopRenderBackend.OPENGL -> Res.string.devtools_render_backend_opengl
                                        DesktopRenderBackend.SOFTWARE -> Res.string.devtools_render_backend_software
                                        DesktopRenderBackend.METAL -> Res.string.devtools_render_backend_metal
                                    },
                                ),
                            )
                        },
                        onClick = {
                            selected = backend
                            Settings.shared.desktopRenderBackend = backend.name
                        },
                    )
                },
    )
}

private data class ClientRow(
    val id: String,
    val title: String,
    val description: String,
    val manifest: PlaybackClientManifest? = null,
    val enabled: Boolean = true,
)
