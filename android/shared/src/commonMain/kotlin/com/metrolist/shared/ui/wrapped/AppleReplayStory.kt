/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.wrapped

import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.metrolist.shared.db.HistoryBucket
import com.metrolist.shared.db.HistoryStatisticsSnapshot
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.app_name
import com.metrolist.shared.generated.resources.apple_replay_artist_meta
import com.metrolist.shared.generated.resources.apple_replay_artist_title
import com.metrolist.shared.generated.resources.apple_replay_caption
import com.metrolist.shared.generated.resources.apple_replay_close
import com.metrolist.shared.generated.resources.apple_replay_day_caption
import com.metrolist.shared.generated.resources.apple_replay_day_minutes
import com.metrolist.shared.generated.resources.apple_replay_day_title
import com.metrolist.shared.generated.resources.apple_replay_explore_title
import com.metrolist.shared.generated.resources.apple_replay_explore_unit_songs
import com.metrolist.shared.generated.resources.apple_replay_hour_caption
import com.metrolist.shared.generated.resources.apple_replay_hour_label_day
import com.metrolist.shared.generated.resources.apple_replay_hour_label_evening
import com.metrolist.shared.generated.resources.apple_replay_hour_label_morning
import com.metrolist.shared.generated.resources.apple_replay_hour_label_night
import com.metrolist.shared.generated.resources.apple_replay_hour_headline
import com.metrolist.shared.generated.resources.apple_replay_intro_title
import com.metrolist.shared.generated.resources.apple_replay_summary_title
import com.metrolist.shared.generated.resources.apple_replay_minutes
import com.metrolist.shared.generated.resources.apple_replay_minutes_caption
import com.metrolist.shared.generated.resources.apple_replay_minutes_title
import com.metrolist.shared.generated.resources.apple_replay_minutes_unit
import com.metrolist.shared.generated.resources.apple_replay_mostly
import com.metrolist.shared.generated.resources.apple_replay_summary_artists
import com.metrolist.shared.generated.resources.apple_replay_summary_tracks
import com.metrolist.shared.generated.resources.apple_replay_title
import com.metrolist.shared.generated.resources.apple_replay_track_plays
import com.metrolist.shared.generated.resources.apple_replay_track_title
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.statistics.StatisticsFormatter
import com.metrolist.shared.ui.statistics.rememberStatisticsFormatter
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The Apple-Replay shaped story, card for card after the reference: the year
 * card over a tilted mosaic of the year's covers, the minutes with their rings,
 * the busiest day over the year's dot grid, the hour clock with its label, the
 * artist and the song with their arcs, the exploration count and the summary
 * with two ranked columns.
 *
 * It advances when the screen is tapped — the left third goes back, the rest
 * moves on, and the last tap closes it, as the reference does — and it reads the
 * same yearly snapshot as the chaptered Wrapped, so the two styles always tell
 * the same numbers.
 */
@Composable
internal fun AppleReplayStory(
    year: Int,
    snapshot: HistoryStatisticsSnapshot,
    onClose: () -> Unit,
    daily: List<HistoryBucket> = emptyList(),
    hourly: List<HistoryBucket> = emptyList(),
) {
    val formatter = rememberStatisticsFormatter()
    val cards = replayCards(year, snapshot, daily, hourly, formatter)
    var index by rememberSaveable { mutableIntStateOf(0) }
    val current = cards[index.coerceIn(0, cards.lastIndex)]

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(current.palette))) {
        ReplayConfetti(current.palette.first(), seed = current.kind.ordinal + 3)
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 52.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                cards.indices.forEach { segment ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.30f)),
                    ) {
                        if (segment <= index) {
                            Box(Modifier.fillMaxSize().background(Color.White))
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.apple_replay_title, year % 100),
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.weight(1f))
                Icon(
                    imageVector = MetrolistIcons.Outlined.Equalizer,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(14.dp))
                Text(
                    text = stringResource(Res.string.app_name),
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier =
                        Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onClose,
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Outlined.Close,
                        contentDescription = stringResource(Res.string.apple_replay_close),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            androidx.compose.animation.AnimatedContent(
                modifier = Modifier.weight(1f),
                targetState = current.kind,
                transitionSpec = {
                    androidx.compose.animation.fadeIn(
                        androidx.compose.animation.core.tween(240),
                    ) togetherWith androidx.compose.animation.fadeOut(
                        androidx.compose.animation.core.tween(140),
                    )
                },
                label = "replayCard",
            ) { kind ->
                ReplayCardBody(cards.first { it.kind == kind }, formatter)
            }
        }

        // Tap zones: the left third goes back, the rest moves on, as the reference does.
        Row(Modifier.fillMaxSize().padding(top = 92.dp)) {
            Box(
                Modifier
                    .weight(0.32f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { if (index > 0) index -= 1 },
            )
            Box(
                Modifier
                    .weight(0.68f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { if (index < cards.lastIndex) index += 1 else onClose() },
            )
        }
    }
}

private enum class ReplayKind { Intro, Minutes, Day, Hour, Artist, Track, Explore, Summary }

private data class ReplayCard(
    val kind: ReplayKind,
    val palette: List<Color>,
    val headline: String = "",
    val big: String = "",
    val unit: String = "",
    val caption: String = "",
    val meta: String = "",
    val secondary: String = "",
    val artwork: String? = null,
    val mosaic: List<String> = emptyList(),
    val dayOfYear: Int? = null,
    val hour: Int? = null,
    val topArtists: List<String> = emptyList(),
    val topTracks: List<String> = emptyList(),
)

@Composable
private fun replayCards(
    year: Int,
    snapshot: HistoryStatisticsSnapshot,
    daily: List<HistoryBucket>,
    hourly: List<HistoryBucket>,
    formatter: StatisticsFormatter,
): List<ReplayCard> {
    val cards = mutableListOf<ReplayCard>()
    val topTrack = snapshot.songs.maxByOrNull { it.playCount }
    val topArtist = snapshot.artists.maxByOrNull { it.playCount }
    val busiestDayEntry = (daily.ifEmpty { snapshot.daily }).filter { it.playCount > 0 }.maxByOrNull { it.playCount }
    val busiestDay =
        busiestDayEntry
            ?.bucket
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val busiestDayPlays = busiestDayEntry?.playCount ?: 0
    val goldenHour = (hourly.ifEmpty { snapshot.hourly }).maxByOrNull { it.playCount }
    val totalMinutes = snapshot.totals.playTimeMs / 60_000L
    val totalHours = totalMinutes / 60L
    val mosaic = snapshot.songs.mapNotNull { it.thumbnailUrl }.distinct().take(12)

    cards +=
        ReplayCard(
            kind = ReplayKind.Intro,
            palette = listOf(Color(0xFF3A0F2A), Color(0xFF7A1F45), Color(0xFF2A0A1C)),
            headline = stringResource(Res.string.apple_replay_intro_title, year),
            big = year.toString(),
            caption = stringResource(Res.string.apple_replay_caption),
            artwork = topTrack?.thumbnailUrl,
            mosaic = mosaic,
        )
    cards +=
        ReplayCard(
            kind = ReplayKind.Minutes,
            palette = listOf(Color(0xFF2A0D0A), Color(0xFF7A3312), Color(0xFF1F0806)),
            headline = stringResource(Res.string.apple_replay_minutes_title),
            big = formatter.number(totalMinutes),
            unit = stringResource(Res.string.apple_replay_minutes_unit),
            caption = stringResource(Res.string.apple_replay_minutes_caption, formatter.number(totalHours)),
        )
    if (busiestDay != null) {
        cards +=
            ReplayCard(
                kind = ReplayKind.Day,
                palette = listOf(Color(0xFF2C2405), Color(0xFF7E6A12), Color(0xFF1E1704)),
                headline = stringResource(Res.string.apple_replay_day_title),
                big = "${formatter.number(busiestDay.dayOfMonth.toLong())} ${formatter.month(busiestDay)}",
                caption = stringResource(Res.string.apple_replay_day_minutes, formatter.number(busiestDayPlays.toLong())),
                meta = topTrack?.title.orEmpty(),
                artwork = topTrack?.thumbnailUrl,
                dayOfYear = busiestDay.dayOfYear,
            )
    }
    if (goldenHour != null) {
        val hour = goldenHour.bucket.toIntOrNull() ?: 0
        cards +=
            ReplayCard(
                kind = ReplayKind.Hour,
                palette = listOf(Color(0xFF10230A), Color(0xFF3F7A16), Color(0xFF0B1606)),
                headline = stringResource(Res.string.apple_replay_hour_headline),
                big = formatter.hour(hour),
                caption = stringResource(Res.string.apple_replay_hour_caption),
                secondary =
                    stringResource(
                        when (hour) {
                            in 5..11 -> Res.string.apple_replay_hour_label_morning
                            in 12..17 -> Res.string.apple_replay_hour_label_day
                            in 18..21 -> Res.string.apple_replay_hour_label_evening
                            else -> Res.string.apple_replay_hour_label_night
                        },
                    ),
                hour = hour,
            )
    }
    if (topArtist != null) {
        cards +=
            ReplayCard(
                kind = ReplayKind.Artist,
                palette = listOf(Color(0xFF06201D), Color(0xFF0F5F55), Color(0xFF04120F)),
                headline = stringResource(Res.string.apple_replay_artist_title),
                big = topArtist.name,
                caption = stringResource(Res.string.apple_replay_artist_meta, formatter.number(topArtist.playCount.toLong())),
                artwork = topArtist.thumbnailUrl,
            )
    }
    if (topTrack != null) {
        cards +=
            ReplayCard(
                kind = ReplayKind.Track,
                palette = listOf(Color(0xFF0A0D33), Color(0xFF2D2F8C), Color(0xFF060820)),
                headline = stringResource(Res.string.apple_replay_track_title),
                big = topTrack.title,
                caption = topTrack.artists,
                meta = stringResource(Res.string.apple_replay_track_plays, formatter.number(topTrack.playCount.toLong())),
                artwork = topTrack.thumbnailUrl,
            )
    }
    cards +=
        ReplayCard(
            kind = ReplayKind.Explore,
            palette = listOf(Color(0xFF1A2A06), Color(0xFF5A7A12), Color(0xFF0F1903)),
            headline = stringResource(Res.string.apple_replay_explore_title),
            big = formatter.number(snapshot.songs.size.toLong()),
            unit = stringResource(Res.string.apple_replay_explore_unit_songs),
            caption = stringResource(Res.string.apple_replay_caption),
        )
    cards +=
        ReplayCard(
            kind = ReplayKind.Summary,
            palette = listOf(Color(0xFF07281A), Color(0xFF12703F), Color(0xFF041A10)),
            headline = stringResource(Res.string.apple_replay_summary_title, year),
            big = formatter.number(totalMinutes),
            caption = stringResource(Res.string.apple_replay_minutes),
            artwork = topArtist?.thumbnailUrl ?: topTrack?.thumbnailUrl,
            topArtists = snapshot.artists.sortedByDescending { it.playCount }.take(3).map { it.name },
            topTracks = snapshot.songs.sortedByDescending { it.playCount }.take(3).map { it.title },
        )
    return cards
}

@Composable
private fun ReplayCardBody(card: ReplayCard, formatter: StatisticsFormatter) {
    when (card.kind) {
        ReplayKind.Intro -> IntroCard(card)
        ReplayKind.Minutes -> MinutesCard(card)
        ReplayKind.Day -> DayCard(card)
        ReplayKind.Hour -> HourCard(card)
        ReplayKind.Artist -> ArtistCard(card)
        ReplayKind.Track -> TrackCard(card)
        ReplayKind.Explore -> ExploreCard(card)
        ReplayKind.Summary -> SummaryCard(card, formatter)
    }
}

@Composable
private fun IntroCard(card: ReplayCard) {
    Box(Modifier.fillMaxSize()) {
        // The reference lays the year's covers in a tilted band behind the card.
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .offset(y = 26.dp)
                    .rotate(-12f),
        ) {
            repeat(3) { rowIndex ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                    repeat(5) { columnIndex ->
                        val url = card.mosaic.getOrNull((rowIndex * 5 + columnIndex) % card.mosaic.size.coerceAtLeast(1))
                        Box(
                            Modifier
                                .size(112.dp)
                                .background(Color.White.copy(alpha = 0.12f)),
                        ) {
                            if (url != null) {
                                AsyncImage(
                                    model = url,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))
        Box(
            Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent),
                    ),
                ),
        )
        Column(Modifier.fillMaxSize()) {
            Text(
                text = card.headline,
                color = Color.White,
                fontSize = 22.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.weight(0.5f))
            Text(
                text = card.big,
                color = Color.White,
                fontSize = 96.sp,
                lineHeight = 96.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.weight(0.7f))
            Text(
                text = card.caption,
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 17.sp,
                lineHeight = 22.sp,
            )
        }
    }
}

@Composable
private fun MinutesCard(card: ReplayCard) {
    Column(Modifier.fillMaxSize()) {
        Text(
            text = card.headline,
            color = Color.White,
            fontSize = 24.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.weight(0.35f))
        Box(
            modifier = Modifier.fillMaxWidth().height(200.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            ReplayRings(count = 3, color = Color.White.copy(alpha = 0.22f))
            Column {
                Text(
                    text = card.big,
                    color = Color.White,
                    fontSize = 80.sp,
                    lineHeight = 80.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = card.unit,
                    color = Color(0xFFFFB36B),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.weight(0.55f))
        Text(
            text = card.caption,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 17.sp,
            lineHeight = 22.sp,
        )
    }
}

@Composable
private fun DayCard(card: ReplayCard) {
    Column(Modifier.fillMaxSize()) {
        Text(
            text = card.headline,
            color = Color.White,
            fontSize = 24.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = card.big,
            color = Color(0xFFD8F27A),
            fontSize = 46.sp,
            lineHeight = 52.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(16.dp))
        ReplayDotGrid(highlight = card.dayOfYear)
        Spacer(Modifier.height(18.dp))
        Text(
            text = card.caption,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (card.artwork != null) {
                AsyncImage(
                    model = card.artwork,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(6.dp)),
                )
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = stringResource(Res.string.apple_replay_mostly, card.meta),
                color = Color.White,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun HourCard(card: ReplayCard) {
    Column(Modifier.fillMaxSize()) {
        Text(
            text = card.headline,
            color = Color.White,
            fontSize = 24.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.weight(0.25f))
        Box(
            modifier = Modifier.fillMaxWidth().height(230.dp),
            contentAlignment = Alignment.Center,
        ) {
            ReplayClock(hour = card.hour ?: 0, accent = Color(0xFF9FE870))
            Text(
                text = card.big,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.weight(0.3f))
        Text(
            text = card.secondary,
            color = Color(0xFF9FE870),
            fontSize = 40.sp,
            lineHeight = 44.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = card.caption,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 17.sp,
            lineHeight = 22.sp,
        )
        Spacer(Modifier.weight(0.5f))
    }
}

@Composable
private fun ArtistCard(card: ReplayCard) {
    Column(Modifier.fillMaxSize()) {
        Text(
            text = card.headline,
            color = Color.White,
            fontSize = 24.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.weight(0.2f))
        Box(
            modifier = Modifier.fillMaxWidth().height(320.dp),
            contentAlignment = Alignment.Center,
        ) {
            ReplayArcs(color = Color.White.copy(alpha = 0.28f))
            Box(
                modifier =
                    Modifier
                        .size(250.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f)),
            ) {
                if (card.artwork != null) {
                    AsyncImage(
                        model = card.artwork,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = card.big,
            color = Color.White,
            fontSize = 40.sp,
            lineHeight = 44.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = card.caption,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 17.sp,
        )
        Spacer(Modifier.weight(0.4f))
    }
}

@Composable
private fun TrackCard(card: ReplayCard) {
    Column(Modifier.fillMaxSize()) {
        Text(
            text = card.headline,
            color = Color.White,
            fontSize = 24.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier.fillMaxWidth().height(300.dp),
            contentAlignment = Alignment.Center,
        ) {
            ReplayArcs(color = Color.White.copy(alpha = 0.26f))
            Box(
                modifier =
                    Modifier
                        .size(260.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White.copy(alpha = 0.12f)),
            ) {
                if (card.artwork != null) {
                    AsyncImage(
                        model = card.artwork,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = card.big,
            color = Color.White,
            fontSize = 34.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = card.caption,
            color = Color(0xFFB9A8FF),
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = card.meta,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 16.sp,
        )
        Spacer(Modifier.weight(0.3f))
    }
}

@Composable
private fun ExploreCard(card: ReplayCard) {
    Column(Modifier.fillMaxSize()) {
        Text(
            text = card.headline,
            color = Color.White,
            fontSize = 24.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.weight(0.3f))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = card.big,
                color = Color(0xFFC8F07A),
                fontSize = 92.sp,
                lineHeight = 92.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = card.unit,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp),
            )
        }
        Spacer(Modifier.weight(0.7f))
    }
}

@Composable
private fun SummaryColumn(title: String, entries: List<String>, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            text = title,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(8.dp))
        entries.forEachIndexed { position, entry ->
            Row(Modifier.padding(vertical = 3.dp)) {
                Text(
                    text = (position + 1).toString(),
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 15.sp,
                    modifier = Modifier.width(18.dp),
                )
                Text(
                    text = entry,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SummaryCard(card: ReplayCard, formatter: StatisticsFormatter) {
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (card.artwork != null) {
                AsyncImage(
                    model = card.artwork,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(92.dp).clip(CircleShape),
                )
                Spacer(Modifier.width(16.dp))
            }
            Text(
                text = card.headline,
                color = Color.White,
                fontSize = 32.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(28.dp))
        Row(Modifier.fillMaxWidth()) {
            SummaryColumn(
                title = stringResource(Res.string.apple_replay_summary_artists),
                entries = card.topArtists,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(18.dp))
            SummaryColumn(
                title = stringResource(Res.string.apple_replay_summary_tracks),
                entries = card.topTracks,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.weight(1f))
        Text(
            text = card.big,
            color = Color.White,
            fontSize = 72.sp,
            lineHeight = 74.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = card.caption,
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 17.sp,
        )
    }
}

/* ---------- decorations, drawn here so the story carries no assets ---------- */

@Composable
private fun ReplayConfetti(paletteSeed: Color, seed: Int) {
    val dots = remember(seed) {
        var state = seed * 7919 + 104729
        fun next(): Float {
            state = (state * 1103515245 + 12345) and 0x7fffffff
            return (state % 10_000) / 10_000f
        }
        List(46) {
            ConfettiDot(
                x = next(),
                y = next(),
                size = 3f + next() * 6f,
                angle = next() * 90f,
                alpha = 0.35f + next() * 0.5f,
            )
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        dots.forEach { dot ->
            val center = Offset(dot.x * size.width, dot.y * size.height)
            drawRoundRect(
                color = Color.White.copy(alpha = dot.alpha * 0.8f),
                topLeft = Offset(center.x - dot.size / 2f, center.y - dot.size / 2f),
                size = Size(dot.size, dot.size),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(dot.size / 3f),
            )
        }
    }
}

private data class ConfettiDot(
    val x: Float,
    val y: Float,
    val size: Float,
    val angle: Float,
    val alpha: Float,
)

@Composable
private fun ReplayRings(count: Int, color: Color) {
    Canvas(Modifier.fillMaxWidth().height(200.dp)) {
        val radius = size.height * 0.46f
        repeat(count) { ring ->
            val r = radius - ring * 26.dp.toPx()
            drawArc(
                color = color,
                startAngle = -110f + ring * 14f,
                sweepAngle = 250f - ring * 20f,
                useCenter = false,
                topLeft = Offset(size.width * 0.06f - r, size.height / 2f - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = 1.6.dp.toPx()),
            )
        }
    }
}

@Composable
private fun ReplayDotGrid(highlight: Int?) {
    val monthLabels = listOf("G", "F", "M", "A", "M", "G", "L", "A", "S", "O", "N", "D")
    val highlightRow = highlight?.let { day -> (day - 1) / 31 }
    Canvas(Modifier.fillMaxWidth().height(210.dp)) {
        val labelWidth = 14.dp.toPx()
        val rowHeight = size.height / 12f
        val columns = 31
        val cell = (size.width - labelWidth) / columns
        repeat(12) { row ->
            repeat(columns) { column ->
                if (column % 2 == 0) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = if (row == highlightRow) 0.42f else 0.16f),
                        topLeft = Offset(labelWidth + column * cell, row * rowHeight + rowHeight / 2f - 2.dp.toPx()),
                        size = Size(cell * 0.8f, 4.dp.toPx()),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReplayClock(hour: Int, accent: Color) {
    Canvas(Modifier.size(230.dp)) {
        val radius = size.minDimension / 2f * 0.78f
        val center = Offset(size.width / 2f, size.height / 2f)
        repeat(36) { tick ->
            val angle = (tick * 10f - 90f) * PI.toFloat() / 180f
            val outer = Offset(center.x + cos(angle) * radius, center.y + sin(angle) * radius)
            val inner =
                Offset(
                    center.x + cos(angle) * (radius - if (tick % 3 == 0) 16.dp.toPx() else 8.dp.toPx()),
                    center.y + sin(angle) * (radius - if (tick % 3 == 0) 16.dp.toPx() else 8.dp.toPx()),
                )
            drawLine(Color.White.copy(alpha = 0.45f), inner, outer, strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
        }
        val handAngle = ((hour % 12) * 30f - 90f) * PI.toFloat() / 180f
        val handEnd =
            Offset(
                center.x + cos(handAngle) * radius * 0.72f,
                center.y + sin(handAngle) * radius * 0.72f,
            )
        drawLine(accent, center, handEnd, strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(Color.White, 5.dp.toPx(), center)
    }
}

@Composable
private fun ReplayArcs(color: Color) {
    Canvas(Modifier.fillMaxSize()) {
        val radius = size.minDimension * 0.47f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawArc(
            color = color,
            startAngle = 160f,
            sweepAngle = 220f,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = 1.4.dp.toPx()),
        )
        drawArc(
            color = color.copy(alpha = 0.6f),
            startAngle = -30f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(center.x - radius * 1.12f, center.y - radius * 1.12f),
            size = Size(radius * 2.24f, radius * 2.24f),
            style = Stroke(width = 1.2.dp.toPx()),
        )
    }
}
