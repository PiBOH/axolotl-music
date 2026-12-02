package com.metrolist.android.icons

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.metrolist.android.R
import com.metrolist.android.utils.AppIcon
import com.metrolist.shared.model.BuiltinPlaylist
import com.metrolist.shared.ui.components.AutoPlaylistThumbnail
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.icons.MetrolistIconsBrand
import com.metrolist.shared.ui.icons.SongStatusIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.lang.reflect.Modifier as ReflectModifier

/**
 * An icon that resolves is not an icon that paints. `icon_audit.py` proves every
 * name the app asks for points at a real asset; this test draws the glyphs the
 * settings root, About, Device Sync and the builtin playlists use and reads the
 * pixels back, so a transparent tint, an `alpha = 0f` layer, a zero-sized box or
 * a vector shifted out of its viewport fails the build instead of shipping an
 * empty row.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "mdpi")
class IconRenderCheckTest {
    private val cell = 48
    private val columns = 10

    class RenderHostActivity : ComponentActivity()

    @Test
    fun everyGlyphTheSettingsAboutAndDeviceSyncSurfacesUsePaints() {
        val glyphs = glyphs()
        assertTrue("only ${glyphs.size} glyphs found", glyphs.size >= 240)
        listOf(
            "settings" to MetrolistIcons.Outlined.Settings,
            "device sync" to MetrolistIcons.Outlined.Devices,
            "github credit" to MetrolistIconsBrand.Github,
            "about developer" to MetrolistIcons.Outlined.Person,
        ).forEach { (label, vector) ->
            assertTrue("$label is no longer among the generated glyphs", glyphs.any { it.second === vector })
        }

        val bitmap =
            draw(columns * cell, (glyphs.size + columns - 1) / columns * cell) {
                Column {
                    glyphs.chunked(columns).forEach { row ->
                        Row {
                            row.forEach { (_, vector) ->
                                Box(Modifier.size(cell.dp), contentAlignment = Alignment.Center) {
                                    Icon(vector, null, tint = Color.Black, modifier = Modifier.size(24.dp))
                                }
                            }
                            repeat(columns - row.size) { Spacer(Modifier.size(cell.dp)) }
                        }
                    }
                }
            }
        val blank = glyphs.indices.filterNot { bitmap.glyphPaints(it) }.map { "${glyphs[it].first}=${bitmap.ink(it)}" }
        assertEquals("glyphs that draw nothing", emptyList<String>(), blank)
    }

    /** The two surfaces that draw an `androidApp` resource instead of a vector:
     *  the Android Auto category row and the launcher-icon picker previews. */
    @Test
    fun settingsHostAndPickerIconsPaint() {
        val drawables =
            buildList {
                add("android auto" to R.drawable.ic_android_auto)
                AppIcon.entries.forEach { add("app icon ${it.name.lowercase()}" to it.previewRes) }
            }.distinctBy { it.second }
        val bitmap =
            draw(drawables.size * cell, cell) {
                Row {
                    drawables.forEach { (_, res) ->
                        Box(Modifier.size(cell.dp), contentAlignment = Alignment.Center) {
                            Icon(painterResource(res), null, tint = Color.Black, modifier = Modifier.size(24.dp))
                        }
                    }
                }
            }
        val blank = drawables.filterIndexed { index, _ -> !bitmap.glyphPaints(index) }.map { it.first }
        assertEquals("resource icons that draw nothing", emptyList<String>(), blank)
    }

    @Test
    fun builtinPlaylistCoversPaint() {
        val identifiers = BuiltinPlaylist.entries.map { it.icon }.distinct()
        assertEquals(8, identifiers.size)
        val bitmap =
            draw(identifiers.size * cell, cell) {
                Row {
                    identifiers.forEach { identifier ->
                        Box(Modifier.size(cell.dp), contentAlignment = Alignment.Center) {
                            AutoPlaylistThumbnail(identifier, Modifier.fillMaxSize())
                        }
                    }
                }
            }
        val blank = identifiers.filterIndexed { index, _ -> !bitmap.coverPaints(index) }
        assertEquals("playlist covers that draw nothing", emptyList<String>(), blank)
    }

    /** The check bites: the three classic invisibilities must be reported blank. */
    @Test
    fun theCheckRejectsWhatItIsMeantToCatch() {
        val vector = MetrolistIcons.Outlined.Settings
        val broken =
            listOf<Pair<String, @Composable () -> Unit>>(
                "transparent tint" to { Icon(vector, null, tint = Color.Transparent, modifier = Modifier.size(24.dp)) },
                "alpha 0" to { Icon(vector, null, tint = Color.Black, modifier = Modifier.size(24.dp).alpha(0f)) },
                "zero size" to { Icon(vector, null, tint = Color.Black, modifier = Modifier.size(0.dp)) },
            )
        broken.forEach { (label, content) ->
            val bitmap = draw(cell, cell) { Box(Modifier.size(cell.dp)) { content() } }
            assertFalse("$label was not reported as blank", bitmap.glyphPaints(0))
        }
    }

    private fun glyphs(): List<Pair<String, ImageVector>> =
        listOf(
            MetrolistIcons,
            MetrolistIcons.Outlined,
            MetrolistIcons.Filled,
            MetrolistIcons.Rounded,
            MetrolistIcons.AutoMirrored.Outlined,
            MetrolistIconsBrand,
            SongStatusIcons,
        ).flatMap { holder -> imageVectors(holder, holder.javaClass.simpleName) }

    /** Kotlin `object` properties are static fields with public getters, so the
     *  sweep reads the getters: every `ImageVector` on the holder and on the
     *  nested objects (`Outlined`, `Filled`, `Rounded`, `AutoMirrored`). */
    private fun imageVectors(
        holder: Any,
        prefix: String,
    ): List<Pair<String, ImageVector>> =
        holder.javaClass.methods
            .filter { ReflectModifier.isPublic(it.modifiers) && it.parameterCount == 0 && it.name.startsWith("get") }
            .flatMap { method ->
                val name = method.name.removePrefix("get")
                when {
                    method.returnType == ImageVector::class.java ->
                        listOf("$prefix.$name" to method.invoke(holder) as ImageVector)
                    method.returnType.name.startsWith("com.metrolist.shared.ui.icons") ->
                        imageVectors(method.invoke(holder)!!, "$prefix.$name")
                    else -> emptyList()
                }
            }

    private fun draw(
        widthDp: Int,
        heightDp: Int,
        content: @Composable () -> Unit,
    ): Bitmap {
        val activity = Robolectric.buildActivity(RenderHostActivity::class.java).setup().get()
        val view =
            ComposeView(activity).apply {
                setContent {
                    Box(Modifier.size(widthDp.dp, heightDp.dp).background(Color.White)) { content() }
                }
            }
        activity.setContentView(view)
        val bitmap = Bitmap.createBitmap(widthDp, heightDp, Bitmap.Config.ARGB_8888)
        val width = View.MeasureSpec.makeMeasureSpec(widthDp, View.MeasureSpec.EXACTLY)
        val height = View.MeasureSpec.makeMeasureSpec(heightDp, View.MeasureSpec.EXACTLY)
        repeat(2) {
            view.measure(width, height)
            view.layout(0, 0, widthDp, heightDp)
            ShadowLooper.idleMainLooper()
            view.draw(Canvas(bitmap))
        }
        return bitmap
    }

    /** Pixels of the cell at [index] that are not the white background. */
    private fun Bitmap.ink(index: Int): Int {
        val left = (index % columns) * cell
        val top = (index / columns) * cell
        var ink = 0
        for (y in top until top + cell) {
            for (x in left until left + cell) {
                if (getPixel(x, y) != WHITE) ink++
            }
        }
        return ink
    }

    /**
     * A glyph paints when it puts real ink on the cell: at least 8 pixels and
     * less than three quarters of it. Eight is what a 24 dp rule or chevron
     * covers at mdpi, so a thin mark passes and an empty one is exactly zero.
     */
    private fun Bitmap.glyphPaints(index: Int): Boolean = ink(index) in 8..(cell * cell * 3 / 4)

    /** An artwork cover fills its cell with many colours; a blank one has one. */
    private fun Bitmap.coverPaints(index: Int): Boolean {
        val left = (index % columns) * cell
        val top = (index / columns) * cell
        val colours = HashSet<Int>()
        for (y in top until top + cell) {
            for (x in left until left + cell) {
                colours += getPixel(x, y)
            }
        }
        return colours.size >= 8
    }

    private companion object {
        const val WHITE = 0xFFFFFFFF.toInt()
    }
}
