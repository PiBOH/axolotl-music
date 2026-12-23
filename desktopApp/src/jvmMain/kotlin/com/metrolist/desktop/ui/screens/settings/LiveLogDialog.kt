package com.metrolist.desktop.ui.screens.settings

import androidx.compose.foundation.LocalScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.defaultScrollbarStyle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.metrolist.desktop.utils.AppLogger
import com.metrolist.shared.ui.components.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Live log viewer from the 1.55 developer tools: follows the newest line,
 * stops following when the user scrolls up, jumps to either end, clears the
 * session and exports the support archive.
 */
@Composable
fun LiveLogDialog(onClose: () -> Unit) {
    val entries by AppLogger.entries.collectAsState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var followNewest by remember { mutableStateOf(true) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var exporting by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(entries.size, followNewest) {
        if (followNewest && entries.isNotEmpty()) listState.scrollToItem(entries.lastIndex)
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (scrolling) return@collect
                val info = listState.layoutInfo
                val lastVisible = info.visibleItemsInfo.lastOrNull()?.index
                followNewest = lastVisible == null || lastVisible >= info.totalItemsCount - 1
            }
    }

    val jumpToTop: () -> Unit = {
        followNewest = false
        scope.launch { listState.scrollToItem(0) }
    }
    val jumpToBottom: () -> Unit = {
        followNewest = true
        if (entries.isNotEmpty()) scope.launch { listState.animateScrollToItem(entries.lastIndex) }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Surface(
                modifier = Modifier.fillMaxWidth(0.94f).widthIn(max = 1040.dp).heightIn(max = 720.dp),
                shape = RoundedCornerShape(28.dp),
                color = colors.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Live log",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                            )
                            Text(
                                "${entries.size} lines · session ${AppLogger.getSessionDirectory()?.name ?: "not started"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = jumpToTop, enabled = entries.isNotEmpty()) { Text("↑ Top") }
                        TextButton(onClick = jumpToBottom, enabled = entries.isNotEmpty()) { Text("↓ Bottom") }
                        TextButton(onClick = { AppLogger.clear() }) { Text("Clear") }
                        TextButton(
                            onClick = {
                                if (exporting) return@TextButton
                                exporting = true
                                statusMessage = null
                                scope.launch {
                                    val stamp =
                                        DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").format(LocalDateTime.now())
                                    val file = File(AppLogger.getLogDirectory(), "axolotl-logs-$stamp.zip")
                                    val ok = withContext(Dispatchers.IO) { AppLogger.exportLogs(file) }
                                    statusMessage = if (ok) "Exported to ${file.absolutePath}" else "Could not export logs"
                                    exporting = false
                                }
                            },
                            enabled = !exporting,
                        ) { Text(if (exporting) "Exporting…" else "Export") }
                        TextButton(onClick = onClose) { Text("Close") }
                    }
                    statusMessage?.let { message ->
                        Text(
                            message,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.primary,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                    Row(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f)) {
                            if (entries.isEmpty()) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        "No log lines yet",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            } else {
                                SelectionContainer {
                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(1.dp),
                                    ) {
                                        items(entries, key = { it.seq }) { entry ->
                                            Text(
                                                entry.text,
                                                style =
                                                    MaterialTheme.typography.bodySmall.copy(
                                                        fontFamily = FontFamily.Monospace,
                                                    ),
                                                color = colors.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        CompositionLocalProvider(
                            LocalScrollbarStyle provides liveLogScrollbarStyle(),
                        ) {
                            VerticalScrollbar(
                                adapter = rememberScrollbarAdapter(listState),
                                modifier = Modifier.fillMaxHeight().padding(start = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun liveLogScrollbarStyle() =
    defaultScrollbarStyle().copy(
        thickness = 10.dp,
        shape = MaterialTheme.shapes.extraSmall,
        unhoverColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
        hoverColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
    )
