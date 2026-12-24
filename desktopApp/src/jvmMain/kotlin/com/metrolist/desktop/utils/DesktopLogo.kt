package com.metrolist.desktop.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.res.painterResource
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.utils.XdgUtils
import org.jetbrains.skia.Data
import org.jetbrains.skia.Surface
import org.jetbrains.skia.svg.SVGDOM
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.min

/**
 * The desktop app logo. Each folder under `logos/` ships a PNG and, when
 * present, an SVG; scripts/gen_icons.py copies both into
 * `resources/logos/<N>/` and writes `logos.txt` for the Settings > Appearance
 * picker. The SVG is rendered with Skia at 512 px when available, the PNG is
 * the fallback. The window, taskbar and tray icons and the in-app logo read the
 * number stored in `Settings.shared.desktopLogo`.
 */
object DesktopLogo {
    private const val RENDER_PX = 512

    private val numbers: List<Int> by lazy {
        runCatching {
            resource("logos/logos.txt")
                ?.decodeToString()
                ?.lineSequence()
                ?.mapNotNull { it.trim().toIntOrNull() }
                ?.filter { it > 0 }
                ?.distinct()
                ?.sorted()
                ?.toList()
                .orEmpty()
        }.getOrDefault(emptyList()).ifEmpty { listOf(1) }
    }

    private val images = HashMap<Int, ImageBitmap?>()

    fun available(): List<Int> = numbers

    /** The logo to paint for [requested]: the requested one when shipped, else the first. */
    fun effective(requested: Int = Settings.shared.desktopLogo): Int =
        if (requested in numbers) requested else numbers.firstOrNull() ?: 1

    @Synchronized
    fun imageBitmap(number: Int): ImageBitmap? {
        val logo = effective(number)
        if (images.containsKey(logo)) return images[logo]
        val svg = loadSvg(logo)
        val loaded = svg ?: loadPng(logo)
        images[logo] = loaded
        AppLogger.info(
            "DesktopLogo",
            "Logo $logo loaded from " +
                when {
                    svg != null -> "logos/$logo/logo.svg (vector)"
                    loaded != null -> "logos/$logo/logo.png (raster fallback)"
                    else -> "no logo resource, packaged icon is used"
                },
        )
        return loaded
    }

    /** AWT image for the window and taskbar icon. */
    fun awtImage(number: Int): BufferedImage? =
        runCatching { imageBitmap(number)?.toAwtImage() }.getOrNull()

    /** PNG file backing the Windows AppUserModelId icon of [number]. */
    fun windowsIdentityIcon(number: Int): File? =
        runCatching {
            val image = awtImage(number) ?: return null
            val dir = File(XdgUtils.getXdgStateHome(), "logo").apply { mkdirs() }
            val file = File(dir, "logo-$number.png")
            ImageIO.write(image, "png", file)
            file.takeIf { it.isFile && it.length() > 0 }
        }.getOrNull()

    private fun loadSvg(number: Int): ImageBitmap? {
        val bytes = resource("logos/$number/logo.svg") ?: return null
        return runCatching {
            val data = Data.makeFromBytes(bytes)
            val dom = SVGDOM(data)
            try {
                val container = dom.containerSize
                val width = container.x.takeIf { it > 0f } ?: RENDER_PX.toFloat()
                val height = container.y.takeIf { it > 0f } ?: RENDER_PX.toFloat()
                Surface.makeRasterN32Premul(RENDER_PX, RENDER_PX).use { surface ->
                    val canvas = surface.canvas
                    canvas.clear(0)
                    val scale = min(RENDER_PX / width, RENDER_PX / height)
                    canvas.save()
                    canvas.translate((RENDER_PX - width * scale) / 2f, (RENDER_PX - height * scale) / 2f)
                    canvas.scale(scale, scale)
                    dom.render(canvas)
                    canvas.restore()
                    surface.makeImageSnapshot().toComposeImageBitmap()
                }
            } finally {
                dom.close()
                data.close()
            }
        }.getOrNull()
    }

    private fun loadPng(number: Int): ImageBitmap? {
        val bytes = resource("logos/$number/logo.png") ?: return null
        return runCatching { ImageIO.read(ByteArrayInputStream(bytes))?.toComposeImageBitmap() }.getOrNull()
    }

    private fun resource(path: String): ByteArray? =
        Thread.currentThread().contextClassLoader?.getResourceAsStream(path)?.use { it.readBytes() }
}

/** Painter for the logo picked in Settings > Appearance; falls back to the packaged icon. */
@Suppress("DEPRECATION")
@Composable
fun rememberDesktopLogoPainter(): Painter {
    val number = DesktopLogo.effective(Settings.shared.desktopLogo)
    val bitmap = remember(number) { DesktopLogo.imageBitmap(number) }
    val fallback = painterResource("logo.png")
    return remember(bitmap, fallback) { bitmap?.let { BitmapPainter(it) } ?: fallback }
}
