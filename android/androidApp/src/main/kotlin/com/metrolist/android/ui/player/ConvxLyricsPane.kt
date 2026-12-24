package com.metrolist.android.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.v17_lyrics_end
import com.metrolist.shared.generated.resources.v17_lyrics_recenter
import com.metrolist.shared.model.LyricsEntry
import com.music.bitchord.playback.PlaybackPosition
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/**
 * Convx's lyrics page: the Flamingo karaoke renderer at its own measurements.
 * Every line is set at 30 sp extra bold on a 39 sp line, left aligned, on a
 * list that fades its edges and keeps the sung line in the middle. The active
 * line is white with a word-by-word sweep, a small swell and a halo; the other
 * lines sit at 14 %; word timings come from the entry's own words, and plain
 * lines light up whole. A drag pauses the follow and shows the recenter pill.
 */
private val ConvxLyricEasing = CubicBezierEasing(0.75f, 0f, 0.25f, 1f)
private val ConvxLyricScrollSpec = tween<Float>(550, easing = ConvxLyricEasing)

private const val ConvxLyricInactiveAlpha = 0.14f
private const val ConvxLyricUnsungAlpha = 0.18f
private const val ConvxLyricWordSweepSpread = 0.3f
private const val ConvxWordSwellBase = 0.04f
private const val ConvxWordSwellHeldGain = 0.04f
private const val ConvxWordSwellReleaseRatio = 0.42f
private const val ConvxHeldWordStartMs = 250f
private const val ConvxHeldWordFullMs = 1450f
private const val ConvxWordGlowRise = 0.15f
private const val ConvxWordGlowFade = 0.6f
private const val ConvxLyricInsetDp = 29

private val ConvxLyricTextStyle =
    TextStyle(
        fontSize = 30.sp,
        lineHeight = 39.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.05.sp,
        lineHeightStyle =
            LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.None,
            ),
        lineBreak =
            LineBreak(
                strategy = LineBreak.Strategy.Balanced,
                strictness = LineBreak.Strictness.Default,
                wordBreak = LineBreak.WordBreak.Default,
            ),
    )

private class ConvxLyricWord(
    val text: String,
    val hasTrailingSpace: Boolean,
    val startMs: Long,
    val endMs: Long,
)

private class ConvxLyricLine(
    val entry: LyricsEntry,
    val startMs: Long,
    val words: List<ConvxLyricWord>,
    val wordTimed: Boolean,
)

private class ConvxMeasuredWord(
    val word: ConvxLyricWord,
    val layout: TextLayoutResult,
)

private class ConvxMeasuredLine(
    val words: List<ConvxMeasuredWord>,
    val spaceWidthPx: Int,
)

private fun buildConvxLyrics(lines: List<LyricsEntry>): List<ConvxLyricLine> =
    lines.mapIndexed { _, entry ->
        val rawWords = entry.words.orEmpty()
        val main = rawWords.filterNot { it.isBackground }
        val sourceWords = if (main.isNotEmpty()) main else rawWords
        val words =
            sourceWords.mapNotNull { word ->
                val trimmed = word.text.trimEnd()
                if (trimmed.isEmpty()) return@mapNotNull null
                val start = (word.startTime * 1000.0).toLong().coerceAtLeast(entry.time)
                val end = (word.endTime * 1000.0).toLong().let { if (it > start) it else start + 50L }
                ConvxLyricWord(
                    text = trimmed,
                    hasTrailingSpace = word.hasTrailingSpace || word.text.endsWith(" "),
                    startMs = start,
                    endMs = end,
                )
            }
        ConvxLyricLine(
            entry = entry,
            startMs = entry.time,
            words = words,
            wordTimed = words.isNotEmpty(),
        )
    }

@Composable
private fun rememberConvxClock(position: PlaybackPosition, isPlaying: Boolean): State<Long> {
    val clock = remember { mutableLongStateOf(position.positionMs) }
    val advancing = isPlaying && position.isPlaying != false && position.advancing
    LaunchedEffect(position.positionMs, position.seeks, advancing) {
        val base = position.positionMs
        val sampledAt = position.sampledAtNanos
        clock.longValue =
            if (advancing && sampledAt > 0L) {
                base + ((System.nanoTime() - sampledAt) / 1_000_000L).coerceAtLeast(0L)
            } else {
                base
            }
        if (!advancing || sampledAt <= 0L) return@LaunchedEffect
        while (true) {
            withFrameNanos { frame ->
                clock.longValue = base + ((frame - sampledAt) / 1_000_000L).coerceAtLeast(0L)
            }
        }
    }
    return clock
}

private suspend fun LazyListState.centerConvxLine(index: Int, animated: Boolean) {
    if (index < 0) return
    snapshotFlow { layoutInfo.totalItemsCount }.first { it > 0 }
    if (index >= layoutInfo.totalItemsCount) return
    if (animated) {
        animateScrollToItem(index)
    } else {
        scrollToItem(index)
    }
    withFrameNanos { }
    val item =
        layoutInfo.visibleItemsInfo.firstOrNull { it.index == index } ?: run {
            withFrameNanos { }
            layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
        } ?: return
    val distance =
        item.offset + item.size / 2f -
            (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
    if (abs(distance) <= 1f) return
    if (animated) {
        animateScrollBy(distance, ConvxLyricScrollSpec)
    } else {
        scrollBy(distance)
    }
}

@Composable
fun ConvxLyricsPane(
    lines: List<LyricsEntry>,
    playbackPosition: PlaybackPosition,
    isPlaying: Boolean,
    ink: Color,
    onSeekToLine: (Long) -> Unit,
    modifier: Modifier = Modifier,
    clickToSeek: Boolean = true,
) {
    val displayLines = remember(lines) { buildConvxLyrics(lines) }
    val synced = remember(lines) { lines.any { it.time > 0L } }
    val clock = rememberConvxClock(playbackPosition, isPlaying)
    val initialIndex =
        remember(displayLines, synced) {
            if (synced) displayLines.indexOfLast { it.startMs <= playbackPosition.positionMs } else -1
        }
    val activeIndex = remember(displayLines) { mutableIntStateOf(initialIndex) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val autoScrollState = remember(displayLines) { mutableStateOf(true) }
    var positionedIndex by remember(displayLines) { mutableStateOf<Int?>(null) }
    var hasPositioned by remember(displayLines) { mutableStateOf(false) }
    val measurer = rememberTextMeasurer(cacheSize = 64)

    LaunchedEffect(displayLines, synced, clock) {
        if (!synced) {
            activeIndex.intValue = -1
            return@LaunchedEffect
        }
        snapshotFlow { clock.value }.collect { position ->
            val index = displayLines.indexOfLast { it.startMs <= position }
            if (activeIndex.intValue != index) activeIndex.intValue = index
        }
    }

    val autoScroll = autoScrollState.value
    LaunchedEffect(activeIndex.intValue, autoScroll, synced, displayLines) {
        if (!synced || displayLines.isEmpty()) return@LaunchedEffect
        val index = activeIndex.intValue
        if (!hasPositioned) {
            val target = if (index >= 0) index else 0
            positionedIndex = target
            listState.centerConvxLine(target, animated = false)
            hasPositioned = true
        } else if (autoScroll && index >= 0 && positionedIndex != index) {
            positionedIndex = index
            listState.centerConvxLine(index, animated = true)
        }
    }

    val nestedScroll =
        remember(displayLines) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (source == NestedScrollSource.UserInput && abs(available.y) > 0.5f) {
                        autoScrollState.value = false
                    }
                    return Offset.Zero
                }
            }
        }

    Box(modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val verticalPadding = maxHeight / 2
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(vertical = verticalPadding),
                modifier =
                    Modifier
                        .fillMaxSize()
                        .convxFadingEdge(64.dp)
                        .nestedScroll(nestedScroll),
            ) {
                itemsIndexed(
                    items = displayLines,
                    key = { index, line -> "$index-${line.startMs}-${line.entry.text.hashCode()}" },
                    contentType = { _, _ -> "convxLyricLine" },
                ) { index, line ->
                    val active = !synced || index == activeIndex.intValue
                    ConvxLyricRow(
                        line = line,
                        isActive = active,
                        synced = synced,
                        ink = ink,
                        clock = clock,
                        measurer = measurer,
                        wordSwell = true,
                        modifier =
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                if (synced) {
                                    autoScrollState.value = true
                                    if (clickToSeek) onSeekToLine(line.startMs)
                                    positionedIndex = index
                                    scope.launch { listState.centerConvxLine(index, animated = true) }
                                }
                            },
                    )
                }
                item(key = "convx_lyrics_end", contentType = "convxLyricEnd") {
                    Text(
                        text = stringResource(Res.string.v17_lyrics_end),
                        color = ink.copy(alpha = 0.5f),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = synced && !autoScrollState.value,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
        ) {
            FilledTonalButton(
                onClick = {
                    autoScrollState.value = true
                    val target = activeIndex.intValue.coerceAtLeast(0)
                    positionedIndex = target
                    scope.launch { listState.centerConvxLine(target, animated = true) }
                },
            ) {
                Text(text = stringResource(Res.string.v17_lyrics_recenter))
            }
        }
    }
}

@Composable
private fun ConvxLyricRow(
    line: ConvxLyricLine,
    isActive: Boolean,
    synced: Boolean,
    ink: Color,
    clock: State<Long>,
    measurer: TextMeasurer,
    wordSwell: Boolean,
    modifier: Modifier = Modifier,
) {
    val activeFraction by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec =
            tween(
                durationMillis = 350,
                delayMillis = if (isActive) 60 else 0,
                easing = ConvxLyricEasing,
            ),
        label = "convxLyricActive",
    )
    val rowModifier =
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = ConvxLyricInactiveAlpha + (1f - ConvxLyricInactiveAlpha) * activeFraction
                val s = 1f + 0.005f * activeFraction
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0f, 0.25f)
            }
            .padding(horizontal = ConvxLyricInsetDp.dp, vertical = 13.dp)
    if (synced && line.wordTimed) {
        ConvxKaraokeLine(
            line = line,
            isActive = isActive,
            ink = ink,
            clock = clock,
            measurer = measurer,
            wordSwell = wordSwell,
            modifier = rowModifier,
        )
    } else {
        Text(
            text = line.entry.text.ifEmpty { " " },
            style = ConvxLyricTextStyle,
            color = ink,
            modifier = rowModifier,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConvxKaraokeLine(
    line: ConvxLyricLine,
    isActive: Boolean,
    ink: Color,
    clock: State<Long>,
    measurer: TextMeasurer,
    wordSwell: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val wordStyle = remember { ConvxLyricTextStyle.copy(textAlign = TextAlign.Start) }
    val measuredLine =
        remember(line.words, measurer) {
            val spaceWidth = measurer.measure(" ", style = wordStyle, softWrap = false, maxLines = 1).size.width
            ConvxMeasuredLine(
                words =
                    line.words.map { word ->
                        ConvxMeasuredWord(
                            word = word,
                            layout = measurer.measure(word.text, style = wordStyle, softWrap = false, maxLines = 1),
                        )
                    },
                spaceWidthPx = spaceWidth,
            )
        }
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.Start,
        verticalArrangement = Arrangement.Top,
    ) {
        measuredLine.words.forEach { measured ->
            val word = measured.word
            val layout = measured.layout
            val widthPx = layout.size.width + if (word.hasTrailingSpace) measuredLine.spaceWidthPx else 0
            val widthDp = with(density) { widthPx.toDp() }
            val heightDp = with(density) { layout.size.height.toDp() }
            val durationMs = (word.endMs - word.startMs).coerceAtLeast(50L).toFloat()
            val spread = ConvxLyricWordSweepSpread / word.text.length.coerceAtLeast(1)
            Spacer(
                Modifier
                    .width(widthDp)
                    .height(heightDp)
                    .drawBehind {
                        val now = clock.value
                        val progress = if (isActive) (now - word.startMs).toFloat() / durationMs else 1f
                        val sweep =
                            convxSweepBrush(
                                percent = progress,
                                spread = spread,
                                sung = ink,
                                unsung = ink.copy(alpha = ConvxLyricUnsungAlpha),
                            )
                        val wordScale =
                            if (isActive && wordSwell) convxWordSwellScale(progress, durationMs) else 1f
                        val liftPx =
                            if (isActive) {
                                4.dp.toPx() * ConvxLyricEasing.transform(progress.coerceIn(0f, 1f))
                            } else {
                                0f
                            }
                        val shadow =
                            if (isActive) {
                                convxWordGlow(progress, ink, 4.dp.toPx(), durationMs)
                            } else {
                                null
                            }
                        withTransform({
                            scale(wordScale, wordScale, pivot = Offset(0f, size.height))
                        }) {
                            drawText(
                                textLayoutResult = layout,
                                topLeft = Offset(0f, -liftPx),
                                brush = sweep,
                                shadow = shadow,
                            )
                        }
                    },
            )
        }
    }
}

private fun Modifier.convxFadingEdge(edge: Dp): Modifier =
    this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val edgePx = edge.toPx()
            if (edgePx > 0f && size.height > 0f) {
                val fraction = (edgePx / size.height).coerceIn(0f, 0.5f)
                drawRect(
                    brush =
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            fraction to Color.Black,
                            (1f - fraction) to Color.Black,
                            1f to Color.Transparent,
                        ),
                    blendMode = BlendMode.DstIn,
                )
            }
        }

private fun convxSweepBrush(percent: Float, spread: Float, sung: Color, unsung: Color): Brush {
    if (percent >= 1f + spread) return SolidColor(sung)
    if (percent <= -spread) return SolidColor(unsung)
    return Brush.horizontalGradient(
        colorStops =
            arrayOf(
                0f to sung,
                (percent - spread).coerceIn(0f, 1f) to sung,
                (percent + spread).coerceIn(0f, 1f) to unsung,
            ),
    )
}

private fun convxHeldWordFraction(durationMs: Float): Float =
    ((durationMs - ConvxHeldWordStartMs) / (ConvxHeldWordFullMs - ConvxHeldWordStartMs)).coerceIn(0f, 1f)

private fun convxWordSwellScale(percent: Float, durationMs: Float): Float {
    val progress = percent.coerceAtLeast(0f)
    val envelope =
        if (progress <= 1f) {
            ConvxLyricEasing.transform(progress)
        } else {
            1f - ConvxLyricEasing.transform(((progress - 1f) / ConvxWordSwellReleaseRatio).coerceIn(0f, 1f))
        }
    val amount = ConvxWordSwellBase + ConvxWordSwellHeldGain * convxHeldWordFraction(durationMs)
    return 1f + amount * envelope
}

private fun convxWordGlow(percent: Float, color: Color, radiusPx: Float, durationMs: Float): Shadow? {
    if (percent <= 0f || percent >= 1f + ConvxWordGlowFade) return null
    val rise = (percent / ConvxWordGlowRise).coerceAtMost(1f)
    val fade = (1f - (percent - 1f) / ConvxWordGlowFade).coerceIn(0f, 1f)
    val strength = rise * fade
    val boost = 1f + 0.12f * convxHeldWordFraction(durationMs)
    return Shadow(
        color = color.copy(alpha = (color.alpha * strength * boost).coerceAtMost(1f)),
        offset = Offset.Zero,
        blurRadius = radiusPx * boost,
    )
}
