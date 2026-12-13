package com.metrolist.shared.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Axolotl Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * The two Apple-style marks the v17 player draws in its action row: the lyrics
 * bubble with its quotation marks and the three-row queue list.
 *
 * They are adopted from BitChord's icon set at the owner's express request, so
 * they are the reference's own shapes rather than a redrawing of them; BitChord
 * is credited in `THIRD_PARTY_NOTICES.md`. Everything else the player draws is
 * ours.
 */
object V17AppleGlyphs {

    private val stroke = SolidColor(Color.Black)

    /** The queue: three rows of a bullet and a run. */
    val Queue: ImageVector by lazy {
        ImageVector.Builder(
            name = "v17_queue",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                for (y in listOf(6f, 12f, 18f)) {
                    moveTo(8f, y)
                    lineTo(21f, y)
                }
            }
            path(fill = stroke) {
                for (y in listOf(6f, 12f, 18f)) {
                    moveTo(4.35f, y)
                    arcToRelative(1.25f, 1.25f, 0f, true, true, -2.5f, 0f)
                    arcToRelative(1.25f, 1.25f, 0f, true, true, 2.5f, 0f)
                    close()
                }
            }
        }.build()
    }

    /** The lyrics: an outlined bubble with a tail and two quotation marks. */
    val LyricsQuote: ImageVector by lazy {
        ImageVector.Builder(
            name = "v17_lyrics_quote",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6f, 3.5f)
                lineTo(18f, 3.5f)
                quadTo(21f, 3.5f, 21f, 6.5f)
                lineTo(21f, 15f)
                quadTo(21f, 18f, 18f, 18f)
                lineTo(10f, 18f)
                lineTo(6f, 21f)
                lineTo(6f, 18f)
                quadTo(3f, 18f, 3f, 15f)
                lineTo(3f, 6.5f)
                quadTo(3f, 3.5f, 6f, 3.5f)
                close()
            }
            path(fill = stroke) {
                for (x in listOf(7.6f, 12.8f)) {
                    moveTo(x, 8f)
                    lineTo(x + 3f, 8f)
                    lineTo(x + 3f, 11.1f)
                    quadTo(x + 3f, 13.2f, x + 0.5f, 13.7f)
                    lineTo(x + 0.5f, 12.3f)
                    quadTo(x + 1.7f, 12f, x + 1.7f, 11f)
                    lineTo(x, 11f)
                    close()
                }
            }
        }.build()
    }

    /**
     * The shuffle: two strands crossing, the lower one broken around the
     * crossing, each with its arrow head. BitChord's own drawing.
     */
    val Shuffle: ImageVector by lazy {
        ImageVector.Builder(
            name = "v17_shuffle",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3.4f, 7.4f)
                lineTo(7f, 7.4f)
                lineTo(16.6f, 16.6f)
                lineTo(20.6f, 16.6f)
                moveTo(18.1f, 14.1f)
                lineTo(20.6f, 16.6f)
                lineTo(18.1f, 19.1f)
                moveTo(3.4f, 16.6f)
                lineTo(7f, 16.6f)
                lineTo(9.8f, 13.9f)
                moveTo(13.9f, 10.1f)
                lineTo(16.6f, 7.4f)
                lineTo(20.6f, 7.4f)
                moveTo(18.1f, 4.9f)
                lineTo(20.6f, 7.4f)
                lineTo(18.1f, 9.9f)
            }
        }.build()
    }

    /**
     * Play and pause, at Convx's own proportions, measured off a 720 x 1612
     * capture: the pause is two 12 x 36 dp bars 6.5 dp apart (29.5 dp of ink in
     * a 36 dp box) and the play is the triangle that fills the same box. The
     * corners are rounded by BitChord's own amount — its transport paths are
     * filled and stroked at 60 of a 960 viewport, which is a radius of about
     * 6% of a glyph's height, so the same 2 units are used here.
     */
    val Play: ImageVector by lazy {
        ImageVector.Builder(
            name = "v17_play",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = stroke,
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5f, 1.6f)
                lineTo(22.4f, 12f)
                lineTo(5f, 22.4f)
                close()
            }
        }.build()
    }

    val Pause: ImageVector by lazy {
        ImageVector.Builder(
            name = "v17_pause",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = stroke,
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                for (x in listOf(2.6f, 14.93f)) {
                    moveTo(x, 1f)
                    lineTo(x + 6f, 1f)
                    lineTo(x + 6f, 23f)
                    lineTo(x, 23f)
                    close()
                }
            }
        }.build()
    }

    /**
     * The two output marks BitChord itself draws, at Material's own geometry:
     * its rounded Bluetooth rune and its `phone_android` body. Copied verbatim
     * from the set it uses rather than redrawn, so the row and the reference
     * cannot disagree about the shape of a radio or a phone.
     */
    val Bluetooth: ImageVector by lazy {
        material24(
            name = "v17_bluetooth",
            pathData =
                "M17 7l-4.29-4.29c-.63-.63-1.71-.19-1.71.7v6.18L7.11 5.7c-.39-.39-1.02-.39-1.41 0" +
                    "-.39.39-.39 1.02 0 1.41L10.59 12 5.7 16.89c-.39.39-.39 1.02 0 1.41.39.39 1.02.39 1.41 0" +
                    "L11 14.41v6.18c0 .89 1.08 1.34 1.71.71L17 17c.39-.39.39-1.02 0-1.41L13.41 12 17 8.42" +
                    "c.39-.39.39-1.03 0-1.42zm-4-1.17l1.88 1.88L13 9.59V5.83zm1.88 10.46L13 18.17v-3.76l1.88 1.88z",
        )
    }

    val PhoneAndroid: ImageVector by lazy {
        material24(
            name = "v17_phone_android",
            pathData =
                "M16 1H8C6.34 1 5 2.34 5 4v16c0 1.66 1.34 3 3 3h8c1.66 0 3-1.34 3-3V4c0-1.66-1.34-3-3-3" +
                    "zm-2.5 20h-3c-.28 0-.5-.22-.5-.5s.22-.5.5-.5h3c.28 0 .5.22.5.5s-.22.5-.5.5zm3.5-3H7V4h10v14z",
        )
    }

    /** A filled mark on Material's 24-unit grid, which is how those two are drawn. */
    private fun material24(
        name: String,
        pathData: String,
    ): ImageVector =
        ImageVector
            .Builder(
                name = name,
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                addPath(
                    pathData = PathParser().parsePathString(pathData).toNodes(),
                    fill = stroke,
                )
            }.build()

    /** The chevron BitChord puts after the inline lyric line. */
    val Chevron: ImageVector by lazy {
        ImageVector.Builder(
            name = "v17_chevron",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9.4f, 6.4f)
                lineTo(15f, 12f)
                lineTo(9.4f, 17.6f)
            }
        }.build()
    }

    /**
     * The repeat: two straight runs joined by semicircles, the arrow heads flat
     * at the ends of the straights. BitChord's own drawing; its one-song state
     * carries a "1" label instead of a second glyph, as it does there.
     */
    val Repeat: ImageVector by lazy {
        ImageVector.Builder(
            name = "v17_repeat",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = stroke,
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(8.6f, 7.6f)
                lineTo(15.4f, 7.6f)
                arcToRelative(4.4f, 4.4f, 0f, isMoreThanHalf = false, isPositiveArc = true, 0f, 8.8f)
                lineTo(8.6f, 16.4f)
                arcToRelative(4.4f, 4.4f, 0f, isMoreThanHalf = false, isPositiveArc = true, 0f, -8.8f)
                close()
                moveTo(13.5f, 5.7f)
                lineTo(15.4f, 7.6f)
                lineTo(13.5f, 9.5f)
                moveTo(10.5f, 14.5f)
                lineTo(8.6f, 16.4f)
                lineTo(10.5f, 18.3f)
            }
        }.build()
    }
}
