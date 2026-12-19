package com.metrolist.desktop.ui.components.axolotl

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.desktop.state.app.AppState
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.ui.components.AsyncImage
import com.metrolist.desktop.ui.components.SongContextMenu
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.remove_from_queue
import com.metrolist.shared.generated.resources.removed_from_queue
import com.metrolist.shared.generated.resources.repeat_mode_all
import com.metrolist.shared.generated.resources.repeat_mode_off
import com.metrolist.shared.generated.resources.repeat_mode_one
import com.metrolist.shared.generated.resources.undo
import com.metrolist.shared.generated.resources.up_next
import com.metrolist.shared.model.RepeatMode
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.previewThumbnailUrl
import com.metrolist.shared.playback.MusicQueueEntry
import com.metrolist.shared.playback.QueueRemoval
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.SongMetadataState
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.icons.MetrolistIconsFilled
import com.metrolist.shared.ui.icons.MetrolistIconsRounded
import com.metrolist.shared.ui.menu.cursorContextMenu
import com.metrolist.shared.ui.menu.rememberCursorContextMenuState
import com.metrolist.shared.utils.formatDuration
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

private val panelOuterCorner = 26.dp
private val panelInnerCorner = 4.dp
private val panelButtonGap = 2.dp

private var queueUndoJob: Job? = null

/**
 * The frozen full player's right-hand queue panel: the "Up next" header with
 * locate, shuffle, repeat and clear controls, then the reorderable queue with
 * drag handles and the playing track highlighted.
 */
@Composable
fun AxolotlQueuePanel(
    modifier: Modifier = Modifier,
    isFullPanel: Boolean = false,
    onClose: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val queueState by PlayerState.queue.state.collectAsState()
    val entries = queueState.entries
    val currentIndex = queueState.currentIndex
    val currentSong = PlayerState.currentTrack
    val isPlaying = PlayerState.isPlaying
    val isShuffleOn = PlayerState.shuffleEnabled
    val repeatMode = PlayerState.repeatMode
    val isQueueLocked = Settings.shared.isQueueLocked
    val isGuest = PlayerState.isListenTogetherGuest()
    val canEdit = !isQueueLocked && !isGuest
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var showClearDialog by remember { mutableStateOf(false) }
    var draggingKey by remember { mutableStateOf<Long?>(null) }

    fun showRemovalUndo(removal: QueueRemoval) {
        queueUndoJob?.cancel()
        queueUndoJob =
            AppState.scope.launch {
                val count = removal.items.size
                val result =
                    AppState.snackbarHostState.showSnackbar(
                        message = getPluralString(Res.plurals.removed_from_queue, count, count),
                        actionLabel = getString(Res.string.undo),
                        duration = androidx.compose.material3.SnackbarDuration.Short,
                    )
                if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                    PlayerState.restoreQueueItems(removal)
                }
            }
    }

    val reorderableState =
        rememberReorderableLazyListState(listState) { from, to ->
            val fromKey = (from.key as? Long) ?: return@rememberReorderableLazyListState
            val toKey = (to.key as? Long) ?: return@rememberReorderableLazyListState
            PlayerState.moveQueueItem(fromKey, toKey)
        }

    fun locateCurrent() {
        if (currentIndex in entries.indices) {
            coroutineScope.launch { listState.animateScrollToItem((currentIndex - 2).coerceAtLeast(0)) }
        }
    }

    LaunchedEffect(currentSong?.id) {
        if (currentIndex in entries.indices) {
            listState.animateScrollToItem((currentIndex - 2).coerceAtLeast(0))
        }
    }

    val isCurrentVisible by remember(currentIndex, listState) {
        derivedStateOf {
            if (currentIndex < 0) {
                true
            } else {
                val visible = listState.layoutInfo.visibleItemsInfo
                visible.isEmpty() || currentIndex in visible.first().index..visible.last().index
            }
        }
    }
    val showLocateButton = !isCurrentVisible && currentIndex >= 0
    val shuffleCorner by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (showLocateButton) panelInnerCorner else panelOuterCorner,
        label = "queueShuffleCorner",
    )
    val locateGap by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (showLocateButton) panelButtonGap else 0.dp,
        label = "queueLocateGap",
    )

    val repeatLabel =
        stringResource(
            when (repeatMode) {
                RepeatMode.OFF -> Res.string.repeat_mode_off
                RepeatMode.ALL -> Res.string.repeat_mode_all
                RepeatMode.ONE -> Res.string.repeat_mode_one
            },
        )

    Row(modifier = modifier.fillMaxHeight().testTag("axolotl-queue-panel")) {
        if (!isFullPanel) {
            VerticalDivider(
                color = colors.outlineVariant.copy(alpha = 0.25f),
                thickness = 1.dp,
                modifier = Modifier.fillMaxHeight().padding(vertical = 12.dp),
            )
        }
        Column(modifier = Modifier.fillMaxSize().padding(top = 6.dp, bottom = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.primaryContainer.copy(alpha = 0.8f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(Res.string.up_next),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                        )
                        Text(
                            text = "${entries.size} ${if (entries.size == 1) "song" else "songs"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedVisibility(
                        visible = showLocateButton,
                        enter = slideInHorizontally(initialOffsetX = { it / 2 }) + fadeIn(),
                        exit = slideOutHorizontally(targetOffsetX = { it / 2 }) + fadeOut(),
                    ) {
                        FilledTonalIconButton(
                            onClick = ::locateCurrent,
                            shape = RoundedCornerShape(topStart = panelOuterCorner, bottomStart = panelOuterCorner, topEnd = panelInnerCorner, bottomEnd = panelInnerCorner),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = colors.surfaceContainerHighest.copy(alpha = 0.6f),
                                contentColor = colors.primary,
                            ),
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = MetrolistIcons.Outlined.MusicNote,
                                contentDescription = "Locate playing song",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(locateGap))

                    FilledIconButton(
                        onClick = { PlayerState.toggleShuffle() },
                        shape = RoundedCornerShape(topStart = shuffleCorner, bottomStart = shuffleCorner, topEnd = panelInnerCorner, bottomEnd = panelInnerCorner),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (isShuffleOn) colors.primary else colors.surfaceContainerHighest.copy(alpha = 0.6f),
                            contentColor = if (isShuffleOn) colors.onPrimary else colors.onSurfaceVariant,
                        ),
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = MetrolistIconsRounded.Shuffle,
                            contentDescription = "Shuffle",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(panelButtonGap))

                    FilledIconButton(
                        onClick = { PlayerState.cycleRepeatMode() },
                        shape = RoundedCornerShape(panelInnerCorner),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (repeatMode != RepeatMode.OFF) colors.primary else colors.surfaceContainerHighest.copy(alpha = 0.6f),
                            contentColor = if (repeatMode != RepeatMode.OFF) colors.onPrimary else colors.onSurfaceVariant,
                        ),
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = if (repeatMode == RepeatMode.ONE) MetrolistIconsRounded.RepeatOne else MetrolistIconsRounded.Repeat,
                            contentDescription = repeatLabel,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(panelButtonGap))

                    FilledIconButton(
                        onClick = { showClearDialog = true },
                        enabled = entries.isNotEmpty() && canEdit,
                        shape = RoundedCornerShape(topStart = panelInnerCorner, bottomStart = panelInnerCorner, topEnd = panelOuterCorner, bottomEnd = panelOuterCorner),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = colors.surfaceContainerHighest.copy(alpha = 0.6f),
                            contentColor = colors.onSurfaceVariant,
                            disabledContainerColor = colors.surfaceContainerHighest.copy(alpha = 0.25f),
                            disabledContentColor = colors.onSurfaceVariant.copy(alpha = 0.38f),
                        ),
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = MetrolistIcons.Outlined.Delete,
                            contentDescription = "Clear queue",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            if (entries.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = "No songs in queue",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(items = entries, key = { _, entry -> entry.key }) { index, entry ->
                        val isCurrent = index == currentIndex && (currentSong == null || currentSong.id == entry.song.id)
                        ReorderableItem(state = reorderableState, key = entry.key) {
                            val scale by animateFloatAsState(
                                targetValue = if (draggingKey == entry.key) 1.025f else 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                                label = "queueRowScale",
                            )
                            AxolotlQueueRow(
                                entry = entry,
                                isCurrent = isCurrent,
                                isPlaying = isPlaying && isCurrent,
                                canEdit = canEdit,
                                dragHandleModifier = if (canEdit) {
                                    Modifier.draggableHandle(
                                        onDragStarted = { draggingKey = entry.key },
                                        onDragStopped = { draggingKey = null },
                                    )
                                } else {
                                    Modifier
                                },
                                onClick = { PlayerState.playQueueOccurrence(entry.key) },
                                onRemove = if (canEdit) {
                                    { PlayerState.removeQueueOccurrence(entry.key)?.let(::showRemovalUndo) }
                                } else {
                                    null
                                },
                                modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            icon = {
                Icon(
                    imageVector = MetrolistIconsFilled.Clear,
                    contentDescription = null,
                    tint = colors.error,
                    modifier = Modifier.size(28.dp),
                )
            },
            title = { Text("Clear queue?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Are you sure you want to clear all ${entries.size} songs from the queue?",
                    color = colors.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        PlayerState.clearQueue()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError),
                ) {
                    Text("Clear", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun AxolotlQueueRow(
    entry: MusicQueueEntry,
    isCurrent: Boolean,
    isPlaying: Boolean,
    canEdit: Boolean,
    dragHandleModifier: Modifier,
    onClick: () -> Unit,
    onRemove: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val song = remember(entry.song) { SongMetadataState.apply(entry.song) }
    val containerColor = if (isCurrent) colors.primaryContainer else colors.surfaceContainer
    val contentColor = if (isCurrent) colors.onPrimaryContainer else colors.onSurface
    val subtitleColor = if (isCurrent) colors.onPrimaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val menuState = rememberCursorContextMenuState()
    val rowColor =
        if (isHovered) contentColor.copy(alpha = 0.08f).compositeOver(containerColor) else containerColor

    Surface(
        shape = RoundedCornerShape(if (isCurrent) 26.dp else 18.dp),
        color = rowColor,
        modifier =
            modifier
                .fillMaxWidth()
                .testTag("axolotl-queue-row-${entry.key}")
                .hoverable(interactionSource)
                .cursorContextMenu(menuState)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (canEdit) {
                Box(modifier = dragHandleModifier.size(28.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = MetrolistIcons.Outlined.DragIndicator,
                        contentDescription = "Reorder song",
                        tint = contentColor.copy(alpha = 0.45f),
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(2.dp))
            }
            AsyncImage(
                url = song.previewThumbnailUrl.orEmpty(),
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(10.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontSize = 15.sp,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = song.artists.joinToString(", ") { it.name },
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 13.sp,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isCurrent) {
                Icon(
                    imageVector = MetrolistIcons.Outlined.Equalizer,
                    contentDescription = if (isPlaying) "Playing" else "Paused",
                    tint = if (isPlaying) colors.primary else contentColor.copy(alpha = 0.6f),
                    modifier = Modifier.padding(horizontal = 6.dp).size(18.dp),
                )
            }
            val durationMs = song.duration
            if (durationMs != null && durationMs > 0) {
                Text(
                    text = formatDuration(durationMs),
                    style = MaterialTheme.typography.labelMedium,
                    fontSize = 12.sp,
                    color = contentColor.copy(alpha = if (isCurrent) 0.8f else 0.55f),
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }
            IconButton(
                onClick = { menuState.open() },
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = MetrolistIcons.Outlined.MoreVert,
                    contentDescription = "Options for ${song.title}",
                    tint = contentColor.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }

    SongContextMenu(
        song = song,
        expanded = menuState.expanded,
        offset = menuState.offset,
        onRemoveFromPlaylist = onRemove,
        removeLabel = stringResource(Res.string.remove_from_queue),
        onDismiss = menuState::dismiss,
    )
}
