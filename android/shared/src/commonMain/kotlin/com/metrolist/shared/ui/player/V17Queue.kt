@file:OptIn(ExperimentalFoundationApi::class)

package com.metrolist.shared.ui.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.clear
import com.metrolist.shared.generated.resources.lock_queue
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.removed_from_queue
import com.metrolist.shared.generated.resources.repeat_mode_all
import com.metrolist.shared.generated.resources.repeat_mode_one
import com.metrolist.shared.generated.resources.repeat_mode_off
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.generated.resources.sleep_timer
import com.metrolist.shared.generated.resources.undo
import com.metrolist.shared.generated.resources.unlock_queue
import com.metrolist.shared.generated.resources.v17_playing_from
import com.metrolist.shared.generated.resources.v17_playing_next
import com.metrolist.shared.playback.LocalPlayerSession
import com.metrolist.shared.playback.QueueRemoval
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.SleepTimerDialog
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.icons.V17AppleGlyphs
import com.metrolist.shared.ui.navigation.NavigationBackHandler
import com.metrolist.shared.utils.formatQueueDuration
import com.metrolist.shared.viewmodels.PlayerViewModel
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * The v17 player's queue.
 *
 * Opening the queue is a mode of the player, not a page of its own, so this is
 * the same dark sleeve with the list on it. Its shape is Convx's, measured off a
 * 720 x 1612 capture of `com.convx.music` (360 x 806 dp, 2 px per dp) — the
 * reference the owner installed next to vivi music, whose queue it lightens by
 * about a quarter:
 *
 * - a 49.5 x 4.5 dp handle pill 64 dp down, then the 56 dp header: artwork at a
 *   28.5 dp gutter, a 22 sp bold title and a 15 sp artist, and the two 31 dp
 *   discs (16 dp star, 13 dp overflow) that end at the gutter on the right;
 * - **four pills, 68 x 31 dp at an 11.5 dp gap**, not vivi's 60 dp circles: the
 *   one that is on is white with a dark glyph and the others are 12 % white;
 * - a *Playing next* heading at 22 sp bold over the 15 sp source line, with
 *   *Clear* and the 32.5 dp lock disc on the same band;
 * - **58.5 dp rows** of a 44 dp thumb, a 16 sp bold title 7.5 dp after it and a
 *   13 sp `artist • time` line, flush — no card, no hairlines — with the playing
 *   row a full-bleed band instead of a boxed one.
 *
 * The behaviour stays BitChord's, which is the other half of the model the owner
 * asked for: the artwork of a row is its drag handle and never its play control,
 * a row's overflow opens the queue menu rather than removing it on a hidden
 * gesture, and the playing row carries a live equaliser where its artwork would
 * be. `Coda` and the plain list it headed are gone.
 *
 * Everything here comes from the one session: the queue and its index, the
 * shuffle and repeat state, the sleep timer and the removal undo. Nothing on
 * this screen keeps a second copy of what is playing.
 */
@Composable
fun V17Queue(
    viewModel: PlayerViewModel,
    onClose: () -> Unit,
    onNavigateToAlbum: (String) -> Unit,
    onNavigateToArtist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val session = LocalPlayerSession.current
    val platform = LocalPlayerPlatform.current
    var sleepTimerOpen by remember { mutableStateOf(false) }
    var menuEntryKey by remember { mutableStateOf<Long?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val downloadedSongIds = platform.downloadedSongIds()
    val downloadSongs = platform.rememberSongDownloader()
    val queueTracks =
        remember(uiState.queueItems, uiState.queueEntryKeys, downloadedSongIds) {
            prepareQueueTracks(uiState.queueItems, uiState.queueEntryKeys, downloadedSongIds)
        }
    val currentEntryKey = uiState.queueEntryKeys.getOrNull(uiState.currentQueueIndex)
    val isUnlocked = !Settings.shared.isQueueLocked

    // The drawn order is local so a drag can move a row before the player has
    // acknowledged it; every order the player reports puts it back in step.
    var order by remember { mutableStateOf(queueTracks) }
    LaunchedEffect(queueTracks) { order = queueTracks }

    val listState = rememberLazyListState()
    val reorderState =
        rememberReorderableLazyListState(listState) { from, to ->
            val fromIndex = order.indexOfFirst { it.uniqueKey == from.key }
            val toIndex = order.indexOfFirst { it.uniqueKey == to.key }
            if (fromIndex >= 0 && toIndex >= 0) {
                order = order.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
            }
            // Keep the viewport still while the keys move under it.
            listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        }

    LaunchedEffect(Unit) {
        val index = order.indexOfFirst { it.entryKey == currentEntryKey }
        if (index > 0) listState.scrollToItem(index + V17QueueTokens.LeadingItems)
    }

    val removals: List<QueueRemoval> = viewModel.pendingQueueRemovals()
    if (removals.isNotEmpty()) {
        LaunchedEffect(removals) {
            val count = removals.sumOf { it.items.size }
            val result =
                snackbarHostState.showSnackbar(
                    message = getPluralString(Res.plurals.removed_from_queue, count, count),
                    actionLabel = getString(Res.string.undo),
                    duration = SnackbarDuration.Short,
                )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.restoreQueueItems(removals)
            } else {
                viewModel.discardQueueUndo(removals)
            }
        }
    }

    NavigationBackHandler {
        if (menuEntryKey != null) menuEntryKey = null else onClose()
    }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding =
                PaddingValues(
                    top = V17QueueTokens.HandleTop,
                    bottom = 32.dp,
                ),
        ) {
            item(key = "v17-queue-head") {
                Column(Modifier.fillMaxWidth()) {
                    V17Handle()
                    Spacer(Modifier.height(V17QueueTokens.HeaderGap))
                    V17QueueHeader(
                        title = uiState.currentSong?.title.orEmpty(),
                        artist = uiState.currentSong?.artists?.joinToString(", ") { it.name }.orEmpty(),
                        artwork = uiState.currentSong?.thumbnail,
                        isLiked = uiState.isLiked,
                        onLike = viewModel::toggleLike,
                        onMore = { menuEntryKey = currentEntryKey?.takeIf { it >= 0 } },
                    )
                    Spacer(Modifier.height(V17QueueTokens.ActionsGap))
                    V17QueueActions(
                        isShuffleOn = uiState.isShuffleOn,
                        repeatMode = uiState.repeatMode,
                        isLocked = !isUnlocked,
                        onShuffle = { viewModel.toggleShuffle() },
                        onRepeat = { viewModel.toggleRepeat() },
                        onSleepTimer = { sleepTimerOpen = true },
                        onLock = { Settings.shared.isQueueLocked = !Settings.shared.isQueueLocked },
                    )
                    Spacer(Modifier.height(V17QueueTokens.HeadingGap))
                    V17QueueHeading(
                        source = uiState.queueTitle,
                        count = order.count { it.canRemove },
                        isEmpty = order.none { it.canRemove },
                        isLocked = !isUnlocked,
                        onClear = {
                            val removable = order.filter { it.canRemove }.mapTo(mutableSetOf(), QueueTrack::entryKey)
                            if (removable.isNotEmpty()) viewModel.removeQueueEntries(removable)
                        },
                        onLock = { Settings.shared.isQueueLocked = !Settings.shared.isQueueLocked },
                    )
                }
            }

            itemsIndexed(
                items = order,
                key = { _, track -> track.uniqueKey },
            ) { _, track ->
                ReorderableItem(state = reorderState, key = track.uniqueKey) {
                    V17QueueRow(
                        track = track,
                        isCurrent = track.entryKey == currentEntryKey,
                        isPlaying = uiState.isPlaying && track.entryKey == currentEntryKey,
                        unlocked = isUnlocked,
                        dragHandle = Modifier.draggableHandle(onDragStopped = { commitOrder(viewModel, order) }),
                        onPlay = { viewModel.playQueueEntry(track.entryKey) },
                        onLike = { if (track.entryKey >= 0) viewModel.toggleLikeQueueEntry(track.entryKey) },
                        onMore = { if (track.entryKey >= 0) menuEntryKey = track.entryKey },
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp),
        )
    }

    if (sleepTimerOpen && session != null) {
        val sleepTimerState by session.sleepTimerState.collectAsState()
        SleepTimerDialog(
            state = sleepTimerState,
            onDismiss = { sleepTimerOpen = false },
            onStart = { durationMs, fadeOut, finishCurrentSong ->
                session.startSleepTimer(durationMs, fadeOut, finishCurrentSong)
            },
            onStopAfterCurrentSong = { fadeOut -> session.stopAfterCurrentSong(fadeOut) },
            onCancelTimer = { session.cancelSleepTimer() },
        )
    }

    val menuKey = menuEntryKey
    if (menuKey != null) {
        val track = order.firstOrNull { it.entryKey == menuKey }
        val song = viewModel.getQueueSong(menuKey)
        if (track != null && song != null) {
            platform.QueueMenu(
                song = song.copy(thumbnail = track.thumbnailUrl ?: song.thumbnail),
                durationText = formatQueueDuration(track.duration),
                isLiked = track.isLiked,
                onDismiss = { menuEntryKey = null },
                onRemoveFromQueue =
                    if (track.canRemove && isUnlocked) {
                        {
                            viewModel.removeQueueEntry(menuKey)
                            menuEntryKey = null
                        }
                    } else {
                        null
                    },
                onPlayNext = {
                    viewModel.playNextQueueEntry(menuKey)
                    menuEntryKey = null
                },
                onStartRadio = {
                    viewModel.startRadio(song)
                    menuEntryKey = null
                },
                onAddToQueue = {
                    viewModel.addQueueEntry(menuKey)
                    menuEntryKey = null
                },
                onLike = {
                    viewModel.toggleLikeQueueEntry(menuKey)
                    menuEntryKey = null
                },
                onGoToAlbum =
                    song.album?.id?.let { albumId ->
                        {
                            menuEntryKey = null
                            onNavigateToAlbum(albumId)
                        }
                    },
                onGoToArtist = { artist ->
                    menuEntryKey = null
                    onNavigateToArtist(artist)
                },
                onShare = {
                    viewModel.shareSong(song)
                    menuEntryKey = null
                },
                onDownload = {
                    downloadSongs(listOf(song))
                    menuEntryKey = null
                },
                onNavigateToListenTogether = { menuEntryKey = null },
            )
        }
    }
}

private fun commitOrder(
    viewModel: PlayerViewModel,
    order: List<QueueTrack>,
) {
    val keys = order.filter { it.canRemove }.map(QueueTrack::entryKey)
    if (keys.isNotEmpty() && keys.any { it >= 0 }) viewModel.reorderQueueEntries(keys)
}

@Composable
private fun V17Handle() {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(width = V17QueueTokens.HandleWidth, height = V17QueueTokens.HandleHeight)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.28f)),
        )
    }
}

@Composable
private fun V17QueueHeader(
    title: String,
    artist: String,
    artwork: String?,
    isLiked: Boolean,
    onLike: () -> Unit,
    onMore: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = V17QueueTokens.Gutter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            url = artwork,
            contentDescription = null,
            modifier =
                Modifier
                    .size(V17QueueTokens.HeaderArtwork)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 22.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = artist,
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 15.sp,
                lineHeight = 19.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(6.dp))
        V17Disc(selected = isLiked, onClick = onLike) {
            Icon(
                imageVector = if (isLiked) MetrolistIcons.Default.Star else MetrolistIcons.Outlined.Star,
                contentDescription = stringResource(Res.string.action_like),
                tint = if (isLiked) MaterialTheme.colorScheme.primary else Color.White,
                modifier = Modifier.size(V17QueueTokens.DiscGlyph),
            )
        }
        Spacer(Modifier.width(7.dp))
        V17Disc(selected = false, onClick = onMore) {
            Icon(
                imageVector = MetrolistIcons.Rounded.MoreVert,
                contentDescription = stringResource(Res.string.queue),
                tint = Color.White,
                modifier = Modifier.size(V17QueueTokens.DotsGlyph),
            )
        }
    }
}

/** Convx's action control: a 68 x 31 dp pill, white when it is on. */
@Composable
private fun V17ActionPill(
    selected: Boolean,
    description: String,
    onClick: () -> Unit,
    glyph: @Composable () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(width = V17QueueTokens.PillWidth, height = V17QueueTokens.PillHeight)
                .clip(CircleShape)
                .background(if (selected) Color.White else Color.White.copy(alpha = 0.12f))
                .semantics { contentDescription = description }
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(V17QueueTokens.PillGlyph), contentAlignment = Alignment.Center) {
            glyph()
        }
    }
}

@Composable
private fun V17QueueActions(
    isShuffleOn: Boolean,
    repeatMode: Int,
    isLocked: Boolean,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onSleepTimer: () -> Unit,
    onLock: () -> Unit,
) {
    val repeatLabel =
        stringResource(
            when (repeatMode) {
                1 -> Res.string.repeat_mode_one
                2 -> Res.string.repeat_mode_all
                else -> Res.string.repeat_mode_off
            },
        )
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = V17QueueTokens.Gutter),
    ) {
        V17ActionPill(
            selected = isShuffleOn,
            description = stringResource(Res.string.shuffle),
            onClick = onShuffle,
        ) {
            Icon(
                imageVector = V17AppleGlyphs.Shuffle,
                contentDescription = null,
                tint = if (isShuffleOn) Color.Black else Color.White,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.width(V17QueueTokens.PillGap))
        V17ActionPill(
            selected = repeatMode != 0,
            description = repeatLabel,
            onClick = onRepeat,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = V17AppleGlyphs.Repeat,
                    contentDescription = null,
                    tint = if (repeatMode != 0) Color.Black else Color.White,
                    modifier = Modifier.fillMaxSize(),
                )
                // BitChord labels the one-song state on the same loop rather
                // than drawing a second glyph.
                if (repeatMode == 1) {
                    Text(
                        text = "1",
                        color = if (repeatMode != 0) Color.Black else Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Spacer(Modifier.width(V17QueueTokens.PillGap))
        V17ActionPill(
            selected = false,
            description = stringResource(Res.string.sleep_timer),
            onClick = onSleepTimer,
        ) {
            Icon(
                imageVector = MetrolistIcons.Outlined.Bedtime,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.width(V17QueueTokens.PillGap))
        V17ActionPill(
            selected = isLocked,
            description = stringResource(if (isLocked) Res.string.unlock_queue else Res.string.lock_queue),
            onClick = onLock,
        ) {
            Icon(
                imageVector = if (isLocked) MetrolistIcons.Rounded.Lock else MetrolistIcons.Rounded.LockOpen,
                contentDescription = null,
                tint = if (isLocked) Color.Black else Color.White,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun V17QueueHeading(
    source: String?,
    count: Int,
    isEmpty: Boolean,
    isLocked: Boolean,
    onClear: () -> Unit,
    onLock: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = V17QueueTokens.Gutter, end = V17QueueTokens.Gutter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.v17_playing_next),
                color = Color.White,
                fontSize = 22.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                text =
                    source?.takeIf { it.isNotBlank() }?.let { stringResource(Res.string.v17_playing_from, it) }
                        ?: V17QueueTokens.countLabel(count),
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 15.sp,
                lineHeight = 19.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = stringResource(Res.string.clear),
            color = Color.White.copy(alpha = if (isEmpty) 0.3f else 0.72f),
            fontSize = 14.sp,
            modifier =
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = !isEmpty, onClick = onClear)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
        )
        Spacer(Modifier.width(6.dp))
        Box(
            modifier =
                Modifier
                    .size(V17QueueTokens.LockDisc)
                    .clip(CircleShape)
                    .background(if (isLocked) Color.White else Color.White.copy(alpha = 0.14f))
                    .clickable(onClick = onLock),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isLocked) MetrolistIcons.Rounded.Lock else MetrolistIcons.Rounded.LockOpen,
                contentDescription = stringResource(if (isLocked) Res.string.unlock_queue else Res.string.lock_queue),
                tint = if (isLocked) Color.Black else Color.White,
                modifier = Modifier.size(V17QueueTokens.LockGlyph),
            )
        }
    }
}

@Composable
private fun V17Disc(
    selected: Boolean,
    onClick: () -> Unit,
    glyph: @Composable () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(V17QueueTokens.Disc)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (selected) 0.34f else 0.18f))
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(V17QueueTokens.DiscGlyph), contentAlignment = Alignment.Center) {
            glyph()
        }
    }
}

@Composable
private fun V17QueueRow(
    track: QueueTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    unlocked: Boolean,
    dragHandle: Modifier,
    onPlay: () -> Unit,
    onLike: () -> Unit,
    onMore: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                // The playing row is a band across the window, not a boxed row.
                .background(Color.White.copy(alpha = if (isCurrent) 0.09f else 0f))
                .height(V17QueueTokens.RowHeight)
                .clickable(onClick = onPlay)
                .padding(horizontal = V17QueueTokens.Gutter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(V17QueueTokens.Thumb)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .then(if (unlocked && track.canRemove) dragHandle else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            if (isCurrent) {
                V17Equaliser(
                    animate = isPlaying,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            } else {
                AsyncImage(
                    url = track.thumbnailUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Spacer(Modifier.width(V17QueueTokens.ThumbGap))
        Column(Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = Color.White,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (track.isLiked) {
                    Text(text = "♥", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp)
                    Spacer(Modifier.width(4.dp))
                }
                if (track.isExplicit) {
                    Box(
                        modifier =
                            Modifier
                                .size(11.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = "E", color = Color.Black, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = track.artist + " • " + formatQueueDuration(track.duration),
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        // Convx puts a star beside the overflow dots on every row, and this queue
        // does the same: the like is one tap away instead of two.
        Box(
            modifier =
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onLike),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (track.isLiked) MetrolistIcons.Default.Star else MetrolistIcons.Outlined.Star,
                contentDescription = stringResource(Res.string.action_like),
                tint =
                    if (track.isLiked) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(V17QueueTokens.RowStarGlyph),
            )
        }
        Box(
            modifier =
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onMore),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MetrolistIcons.Rounded.MoreVert,
                contentDescription = stringResource(Res.string.queue),
                tint = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(V17QueueTokens.DotsGlyph),
            )
        }
    }
}

/** Three bars over the thumb of the row that is playing, still again when paused. */
@Composable
private fun V17Equaliser(
    animate: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "v17QueueEqualiser")
    val phase by
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
            label = "v17QueueEqualiserPhase",
        )
    val clock = if (animate) phase else 0f
    Canvas(modifier) {
        val bars = 3
        val gap = size.width / (bars * 3f)
        val barWidth = gap
        repeat(bars) { index ->
            val offset = (clock + index * 0.33f) % 1f
            val swell = 0.35f + 0.65f * (if (offset < 0.5f) offset * 2f else (1f - offset) * 2f)
            val barHeight = size.height * swell
            drawRoundRect(
                color = tint,
                topLeft = Offset(x = gap * (index * 2 + 0.5f) + barWidth, y = size.height - barHeight),
                size = Size(width = barWidth, height = barHeight),
                cornerRadius = CornerRadius(barWidth / 2f),
            )
        }
    }
}

/**
 * Convx's measurements, in dp, read off a 360 dp wide capture: the handle pill,
 * the 56 dp header, four 68 x 31 dp action pills at an 11.5 dp gap and 58.5 dp
 * rows of a 44 dp thumb. The 28.5 dp gutter is Convx's own; its player keeps a
 * 32 dp text margin, so the queue sits 3.5 dp further out than the sleeve.
 */
internal object V17QueueTokens {
    val Gutter = 28.5.dp
    val HandleTop = 64.dp
    val HandleWidth = 49.5.dp
    val HandleHeight = 4.5.dp
    val HeaderGap = 26.dp
    val HeaderArtwork = 56.dp
    val Disc = 31.dp
    val DiscGlyph = 16.dp
    val DotsGlyph = 13.dp
    val ActionsGap = 27.dp
    val PillWidth = 68.dp
    val PillHeight = 31.dp
    val PillGlyph = 20.dp
    val PillGap = 11.5.dp
    val HeadingGap = 22.dp
    val LockDisc = 32.5.dp
    val LockGlyph = 17.dp
    val RowHeight = 58.5.dp
    val Thumb = 44.dp
    val ThumbGap = 7.5.dp
    val RowStarGlyph = 18.dp
    const val LeadingItems = 1

    fun countLabel(count: Int): String = "$count " + if (count == 1) "track" else "tracks"
}
