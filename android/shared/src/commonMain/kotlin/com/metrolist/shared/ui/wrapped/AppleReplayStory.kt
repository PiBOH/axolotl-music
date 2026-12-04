/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.wrapped

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.metrolist.shared.db.HistoryStatisticsSnapshot
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.statistics.rememberStatisticsFormatter
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.app_name
import com.metrolist.shared.generated.resources.apple_replay_artist_title
import com.metrolist.shared.generated.resources.apple_replay_caption
import com.metrolist.shared.generated.resources.apple_replay_close
import com.metrolist.shared.generated.resources.apple_replay_day_caption
import com.metrolist.shared.generated.resources.apple_replay_day_title
import com.metrolist.shared.generated.resources.apple_replay_explore_artists
import com.metrolist.shared.generated.resources.apple_replay_explore_title
import com.metrolist.shared.generated.resources.apple_replay_explore_tracks
import com.metrolist.shared.generated.resources.apple_replay_hour_caption
import com.metrolist.shared.generated.resources.apple_replay_hour_headline
import com.metrolist.shared.generated.resources.apple_replay_hour_title
import com.metrolist.shared.generated.resources.apple_replay_minutes
import com.metrolist.shared.generated.resources.apple_replay_summary_title
import com.metrolist.shared.generated.resources.apple_replay_title
import com.metrolist.shared.generated.resources.apple_replay_intro_title
import com.metrolist.shared.generated.resources.apple_replay_track_title

/**
 * The Apple-Replay shaped story: one full-screen card per fact, eight segments
 * at the top, a tap on either half to move, and a timed advance like a story
 * player. Drawn from the same yearly snapshot the chaptered Wrapped reads, so
 * the two styles always tell the same numbers.
 */
@Composable
internal fun AppleReplayStory(
    year: Int,
    snapshot: HistoryStatisticsSnapshot,
    onClose: () -> Unit,
) {
    val formatter = rememberStatisticsFormatter()
    val cards = replayCards(year, snapshot, formatter)
    var index by rememberSaveable { mutableIntStateOf(0) }
    val progress = remember { Animatable(0f) }
    val current = cards[index.coerceIn(0, cards.lastIndex)]

    LaunchedEffect(index) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 9_000, easing = LinearEasing))
        if (index < cards.lastIndex) {
            index += 1
        } else {
            onClose()
        }
    }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(current.palette))) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                // The story draws behind the system bars, and the host does not
                // forward the navigation inset, so keep the last line clear of it.
                .padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 64.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                cards.indices.forEach { segment ->
                    val fraction =
                        when {
                            segment < index -> 1f
                            segment > index -> 0f
                            else -> progress.value
                        }
                    Box(
                        Modifier
                            .weight(1f)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.28f)),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(fraction)
                                .fillMaxHeight()
                                .background(Color.White),
                        )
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
                Text(
                    text = stringResource(Res.string.app_name),
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier =
                        Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Outlined.Close,
                        contentDescription = stringResource(Res.string.apple_replay_close),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
            ReplayCardBody(current, formatter)
        }

        // Tap zones: the left third goes back, the rest moves on, as a story does.
        Row(Modifier.fillMaxSize().padding(top = 96.dp)) {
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

private enum class ReplayKind { Intro, Day, Hour, Artist, Track, Explore, Summary }

private data class ReplayCard(
    val kind: ReplayKind,
    val palette: List<Color>,
    val headline: String = "",
    val big: String = "",
    val caption: String = "",
    val meta: String = "",
    val artwork: String? = null,
)

@Composable
private fun replayCards(
    year: Int,
    snapshot: HistoryStatisticsSnapshot,
    formatter: com.metrolist.shared.ui.statistics.StatisticsFormatter,
): List<ReplayCard> {
    val cards = mutableListOf<ReplayCard>()
    val topTrack = snapshot.songs.maxByOrNull { it.playCount }
    val topArtist = snapshot.artists.maxByOrNull { it.playCount }
    val busiestDay =
        snapshot.daily
            .filter { it.playCount > 0 }
            .maxByOrNull { it.playCount }
            ?.bucket
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val busiestDayPlays = snapshot.daily.filter { it.playCount > 0 }.maxByOrNull { it.playCount }?.playCount ?: 0
    val goldenHour = snapshot.hourly.maxByOrNull { it.playCount }

    cards +=
        ReplayCard(
            kind = ReplayKind.Intro,
            palette = listOf(Color(0xFF2A0F28), Color(0xFF6C1F52), Color(0xFF2A0F28)),
            headline = stringResource(Res.string.apple_replay_intro_title, year),
            big = year.toString(),
            caption = stringResource(Res.string.apple_replay_caption),
            artwork = topTrack?.thumbnailUrl,
        )
    if (busiestDay != null) {
        cards +=
            ReplayCard(
                kind = ReplayKind.Day,
                palette = listOf(Color(0xFF231607), Color(0xFF6C5310), Color(0xFF231607)),
                headline = stringResource(Res.string.apple_replay_day_title),
                big = formatter.date(busiestDay),
                caption = stringResource(Res.string.apple_replay_day_caption, busiestDayPlays.toString()),
                meta = topTrack?.title.orEmpty(),
                artwork = topTrack?.thumbnailUrl,
            )
    }
    if (goldenHour != null) {
        val hour = goldenHour.bucket.toIntOrNull() ?: 0
        cards +=
            ReplayCard(
                kind = ReplayKind.Hour,
                palette = listOf(Color(0xFF0D2410), Color(0xFF2F6B24), Color(0xFF0D2410)),
                headline = stringResource(Res.string.apple_replay_hour_title, formatter.hour(hour)),
                big = formatter.hour(hour),
                caption = stringResource(Res.string.apple_replay_hour_caption),
            )
    }
    if (topArtist != null) {
        cards +=
            ReplayCard(
                kind = ReplayKind.Artist,
                palette = listOf(Color(0xFF07211F), Color(0xFF0F5A55), Color(0xFF07211F)),
                headline = stringResource(Res.string.apple_replay_artist_title),
                big = topArtist.name,
                caption = formatter.number(topArtist.playCount.toLong()),
                artwork = topArtist.thumbnailUrl,
            )
    }
    if (topTrack != null) {
        cards +=
            ReplayCard(
                kind = ReplayKind.Track,
                palette = listOf(Color(0xFF0C0F2A), Color(0xFF2B2C74), Color(0xFF0C0F2A)),
                headline = stringResource(Res.string.apple_replay_track_title),
                big = topTrack.title,
                caption = topTrack.artists,
                artwork = topTrack.thumbnailUrl,
            )
    }
    cards +=
        ReplayCard(
            kind = ReplayKind.Explore,
            palette = listOf(Color(0xFF18240B), Color(0xFF4E6B14), Color(0xFF18240B)),
            headline = stringResource(Res.string.apple_replay_explore_title),
            big = stringResource(Res.string.apple_replay_explore_tracks, snapshot.songs.size.toString()),
            caption = stringResource(Res.string.apple_replay_explore_artists, snapshot.artists.size.toString()),
        )
    cards +=
        ReplayCard(
            kind = ReplayKind.Summary,
            palette = listOf(Color(0xFF0A2418), Color(0xFF12663F), Color(0xFF0A2418)),
            headline = stringResource(Res.string.apple_replay_summary_title, year),
            big = formatter.number(snapshot.totals.playTimeMs / 60_000L),
            caption = stringResource(Res.string.apple_replay_minutes),
            artwork = topArtist?.thumbnailUrl,
        )
    return cards
}

@Composable
private fun ReplayCardBody(
    card: ReplayCard,
    formatter: com.metrolist.shared.ui.statistics.StatisticsFormatter,
) {
    when (card.kind) {
        ReplayKind.Intro -> IntroCard(card)
        ReplayKind.Day -> TextCard(card, accent = Color(0xFFF2E27A))
        ReplayKind.Hour -> HourCard(card)
        ReplayKind.Artist -> RevealCard(card, rounded = true)
        ReplayKind.Track -> RevealCard(card, rounded = false)
        ReplayKind.Explore -> TextCard(card, accent = Color(0xFFC8F07A))
        ReplayKind.Summary -> SummaryCard(card, formatter)
    }
}

@Composable
private fun IntroCard(card: ReplayCard) {
    Column(Modifier.fillMaxSize()) {
        Text(
            text = card.headline,
            color = Color.White,
            fontSize = 34.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.weight(0.55f))
        Text(
            text = card.big,
            color = Color.White,
            fontSize = 104.sp,
            lineHeight = 104.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = card.caption,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 20.sp,
            lineHeight = 26.sp,
        )
    }
}

@Composable
private fun TextCard(card: ReplayCard, accent: Color) {
    Column(Modifier.fillMaxSize()) {
        Text(
            text = card.headline,
            color = Color.White,
            fontSize = 30.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.weight(0.45f))
        Text(
            text = card.big,
            color = accent,
            fontSize = 64.sp,
            lineHeight = 70.sp,
            fontWeight = FontWeight.Bold,
        )
        if (card.meta.isNotBlank()) {
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (card.artwork != null) {
                    AsyncImage(
                        model = card.artwork,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)),
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Text(
                    text = card.meta,
                    color = Color.White,
                    fontSize = 18.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Text(
            text = card.caption,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 18.sp,
        )
    }
}

@Composable
private fun HourCard(card: ReplayCard) {
    Column(Modifier.fillMaxSize()) {
        Text(
            text = card.headline,
            color = Color.White,
            fontSize = 30.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.weight(0.4f))
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = card.big,
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(26.dp))
        Text(
            text = stringResource(Res.string.apple_replay_hour_headline),
            color = Color(0xFF9FE870),
            fontSize = 40.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = card.caption,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 18.sp,
        )
    }
}

@Composable
private fun RevealCard(card: ReplayCard, rounded: Boolean) {
    Column(Modifier.fillMaxSize()) {
        Text(
            text = card.headline,
            color = Color.White,
            fontSize = 30.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.weight(0.35f))
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .clip(if (rounded) CircleShape else RoundedCornerShape(26.dp))
                    .background(Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            if (card.artwork != null) {
                AsyncImage(
                    model = card.artwork,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text("?", color = Color.White.copy(alpha = 0.6f), fontSize = 72.sp)
            }
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = card.big,
            color = Color.White,
            fontSize = 30.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = card.caption,
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 17.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SummaryCard(
    card: ReplayCard,
    formatter: com.metrolist.shared.ui.statistics.StatisticsFormatter,
) {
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
                fontSize = 34.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Bold,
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

