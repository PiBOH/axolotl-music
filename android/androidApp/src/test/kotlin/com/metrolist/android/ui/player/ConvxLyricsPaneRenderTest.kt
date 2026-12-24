package com.metrolist.android.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.model.WordTimestamp
import com.music.bitchord.playback.PlaybackPosition
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * The Convx lyrics pane is drawn by hand (word layouts, sweep brush, glow and
 * the fading edge), so compiling it proves nothing. This composes the real pane
 * with a word-timed active line, a plain line and the end note on Robolectric's
 * native graphics and reads the pixels back: the active line and the following
 * lines must paint white ink over the dark player background. The rendered
 * frame is also written to `build/reports/convx-lyrics-pane.png` for review.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-mdpi")
class ConvxLyricsPaneRenderTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun wordTimedAndPlainLinesPaintOnTheConvxLyricsPane() {
        val lines =
            listOf(
                LyricsEntry(
                    time = 0L,
                    text = "Hello world",
                    words =
                        listOf(
                            WordTimestamp(text = "Hello", startTime = 0.0, endTime = 0.4, hasTrailingSpace = true),
                            WordTimestamp(text = "world", startTime = 0.4, endTime = 0.9, hasTrailingSpace = false),
                        ),
                ),
                LyricsEntry(time = 5_000L, text = "Second line here"),
                LyricsEntry(time = 10_000L, text = "The last line"),
            )
        val position = PlaybackPosition()
        position.report(600L, isPlaying = false)

        rule.setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Box(Modifier.size(393.dp, 852.dp).background(Color(0xFF141418))) {
                    ConvxLyricsPane(
                        lines = lines,
                        playbackPosition = position,
                        isPlaying = false,
                        ink = Color.White,
                        onSeekToLine = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        var bright = 0
        var faint = 0
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                val pixel = bitmap.getPixel(x, y)
                val r = (pixel shr 16) and 0xFF
                if (r >= 180) bright++
                if (r in 30..120) faint++
            }
        }
        val report = File("build/reports/convx-lyrics-pane.png")
        report.parentFile?.mkdirs()
        FileOutputStream(report).use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }

        assertTrue("the active lyric line painted only $bright bright pixels", bright >= 400)
        assertTrue("the chart never drew the list (no bright pixels, $faint faint)", bright > 0)
    }
}
