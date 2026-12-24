package com.metrolist.android.ui.player

import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.metrolist.shared.settings.ConvxPlayerBackgroundStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Top and bottom of the Now Playing gradient, ARGB. */
internal data class NowPlayingGradient(val top: Int, val bottom: Int)

private val gradientCache = LruCache<String, NowPlayingGradient>(64)

/**
 * Artwork gradient, a vertical fade from the top-edge colour to the bottom-edge
 * colour with the bottom pulled toward black so the controls read.
 */
internal fun nowPlayingGradient(
    pixels: IntArray,
    w: Int,
    h: Int,
    hero: Boolean,
): NowPlayingGradient {
    require(w > 0 && h > 0 && w.toLong() * h <= pixels.size) { "Invalid artwork dimensions" }
    val band = (h * 0.15f).toInt().coerceAtLeast(1)
    val topEdge = averageRows(pixels, w, 0, band)
    val bottomEdge = averageRows(pixels, w, h - band, h)
    return if (hero) {
        NowPlayingGradient(
            shade(bottomEdge, maxValue = 0.47f, scale = 0.85f),
            shade(bottomEdge, maxValue = 0.28f, scale = 0.45f),
        )
    } else {
        NowPlayingGradient(
            shade(topEdge, maxValue = 0.47f, scale = 0.80f),
            shade(bottomEdge, maxValue = 0.28f, scale = 0.50f),
        )
    }
}

private fun averageRows(pixels: IntArray, w: Int, from: Int, to: Int): Int {
    var r = 0L
    var g = 0L
    var b = 0L
    for (y in from until to) for (x in 0 until w) {
        val c = pixels[y * w + x]
        r += (c shr 16) and 0xFF
        g += (c shr 8) and 0xFF
        b += c and 0xFF
    }
    val n = ((to - from) * w).coerceAtLeast(1)
    return (0xFF shl 24) or ((r / n).toInt() shl 16) or ((g / n).toInt() shl 8) or (b / n).toInt()
}

private fun shade(argb: Int, maxValue: Float, scale: Float): Int {
    val channels = intArrayOf((argb shr 16) and 255, (argb shr 8) and 255, argb and 255)
    val high = channels.max().toFloat()
    val low = channels.min().toFloat()
    val saturation = if (high == 0f) 0f else ((high - low) / high * 1.15f).coerceAtMost(1f)
    val value = (high * scale).coerceAtMost(maxValue * 255f)
    fun channel(index: Int): Int {
        val hueComponent = if (high == low) 0f else (channels[index] - low) / (high - low)
        return kotlin.math.round(value * (1f - saturation + saturation * hueComponent)).toInt().coerceIn(0, 255)
    }
    var red = channel(0)
    var green = channel(1)
    var blue = channel(2)
    fun linear(c: Int): Double {
        val normalized = c / 255.0
        return if (normalized <= 0.04045) normalized / 12.92 else Math.pow((normalized + 0.055) / 1.055, 2.4)
    }
    while (0.2126 * linear(red) + 0.7152 * linear(green) + 0.0722 * linear(blue) > 0.183) {
        red = (red * 0.98f).toInt()
        green = (green * 0.98f).toInt()
        blue = (blue * 0.98f).toInt()
    }
    return (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
}

@Composable
internal fun rememberNowPlayingGradient(
    artworkUrl: String?,
    hero: Boolean,
): androidx.compose.runtime.State<NowPlayingGradient?> {
    val context = LocalContext.current
    val key = artworkUrl?.let { "$it|$hero" }
    return produceState(key?.let { gradientCache.get(it) }, key) {
        if (key == null) {
            value = null
            return@produceState
        }
        gradientCache.get(key)?.let {
            value = it
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            val request =
                ImageRequest.Builder(context)
                    .data(artworkUrl)
                    .size(48)
                    .allowHardware(false)
                    .build()
            val bitmap =
                (SingletonImageLoader.get(context).execute(request) as? SuccessResult)
                    ?.image
                    ?.toBitmap() ?: return@withContext null
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            nowPlayingGradient(pixels, bitmap.width, bitmap.height, hero).also { gradientCache.put(key, it) }
        } ?: value
    }
}

/** Default stops for the user-defined gradient, used until one is saved. */
internal val DefaultGradientStops = listOf(Color(0xFF3A1C71), Color(0xFFD76D77), Color(0xFF0B0B0B))

internal fun gradientPresetColors(preset: String): List<Color> =
    when (preset) {
        "SUNSET" -> listOf(Color(0xFF3A1C71), Color(0xFFD76D77), Color(0xFF0B0B0B))
        "OCEAN" -> listOf(Color(0xFF0B2545), Color(0xFF1B6CA8), Color(0xFF06131F))
        "FOREST" -> listOf(Color(0xFF0B2B1D), Color(0xFF2E7D4F), Color(0xFF06130C))
        "TWILIGHT" -> listOf(Color(0xFF1B1B3A), Color(0xFF6A4C93), Color(0xFF0B0B14))
        else -> DefaultGradientStops
    }

/** Paints a multi-stop linear gradient tilted by [angleDeg] (0 = left-to-right, 90 = top-to-bottom). */
private fun Modifier.tiltedGradient(
    colors: List<Color>,
    angleDeg: Float,
): Modifier = drawBehind {
    if (colors.size < 2) {
        drawRect(colors.firstOrNull() ?: Color.Black)
        return@drawBehind
    }
    val radians = Math.toRadians(angleDeg.toDouble())
    val dx = cos(radians).toFloat()
    val dy = sin(radians).toFloat()
    val length = abs(size.width * dx) + abs(size.height * dy)
    val center = Offset(size.width / 2f, size.height / 2f)
    drawRect(
        Brush.linearGradient(
            colors = colors,
            start = Offset(center.x - dx * length / 2f, center.y - dy * length / 2f),
            end = Offset(center.x + dx * length / 2f, center.y + dy * length / 2f),
        ),
    )
}

@Composable
private fun rememberPhase(): Float {
    val transition = rememberInfiniteTransition(label = "convxBackdrop")
    val phase by
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Restart),
            label = "convxPhase",
        )
    return phase
}

@Composable
internal fun ConvxBackdrop(
    style: ConvxPlayerBackgroundStyle,
    artworkUrl: String?,
    hero: Boolean,
    staticColor: Int,
    gradientPreset: String,
    gradientAngle: Float,
    animated: Boolean,
    modifier: Modifier = Modifier,
) {
    val defaultBackground = MaterialTheme.colorScheme.background
    val usesArtworkGradient =
        style == ConvxPlayerBackgroundStyle.GRADIENT ||
            style == ConvxPlayerBackgroundStyle.GLOW_ANIMATED ||
            style == ConvxPlayerBackgroundStyle.APPLE_MUSIC ||
            style == ConvxPlayerBackgroundStyle.LIVE_MESH ||
            style == ConvxPlayerBackgroundStyle.FLUID_MESH
    val gradient by rememberNowPlayingGradient(artworkUrl.takeIf { usesArtworkGradient || style == ConvxPlayerBackgroundStyle.BLUR || style == ConvxPlayerBackgroundStyle.GLASS }, hero)
    val top by
        animateColorAsState(
            Color(gradient?.top ?: 0xFF2C2C2E.toInt()),
            tween(800),
            label = "convxTop",
        )
    val bottom by
        animateColorAsState(
            Color(gradient?.bottom ?: 0xFF121214.toInt()),
            tween(800),
            label = "convxBottom",
        )
    val phase = if (animated) rememberPhase() else 0f

    Box(modifier.fillMaxSize().clipToBounds()) {
        when (style) {
            ConvxPlayerBackgroundStyle.DEFAULT -> {
                Box(Modifier.fillMaxSize().drawBehind { drawRect(defaultBackground) })
            }
            ConvxPlayerBackgroundStyle.STATIC -> {
                Box(Modifier.fillMaxSize().drawBehind { drawRect(Color(staticColor)) })
            }
            ConvxPlayerBackgroundStyle.CUSTOM_GRADIENT -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .tiltedGradient(gradientPresetColors(gradientPreset), gradientAngle),
                )
            }
            ConvxPlayerBackgroundStyle.BLUR, ConvxPlayerBackgroundStyle.GLASS -> {
                if (!artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current).data(artworkUrl).size(256).build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().blur(48.dp),
                    )
                }
                Box(
                    Modifier.fillMaxSize().drawBehind {
                        drawRect(Color.Black.copy(alpha = if (style == ConvxPlayerBackgroundStyle.GLASS) 0.22f else 0.38f))
                        if (style == ConvxPlayerBackgroundStyle.GLASS) {
                            drawRect(
                                Brush.radialGradient(
                                    listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                                    center = Offset(size.width * 0.5f, size.height * 0.1f),
                                    radius = size.width * 1.1f,
                                ),
                            )
                        }
                    },
                )
            }
            ConvxPlayerBackgroundStyle.GLOW_ANIMATED -> {
                Box(
                    Modifier.fillMaxSize().drawBehind {
                        drawRect(Brush.verticalGradient(0f to top, 0.62f to top, 1f to bottom))
                        val cx = size.width * (0.32f + 0.2f * cos(phase).toFloat())
                        val cy = size.height * (0.22f + 0.08f * sin(phase).toFloat())
                        drawCircle(
                            Brush.radialGradient(
                                listOf(top.copy(alpha = 0.55f), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = size.width * 0.9f,
                            ),
                            radius = size.width * 0.9f,
                            center = Offset(cx, cy),
                        )
                        val cx2 = size.width * (0.72f - 0.18f * cos(phase).toFloat())
                        val cy2 = size.height * (0.75f + 0.1f * sin(phase).toFloat())
                        drawCircle(
                            Brush.radialGradient(
                                listOf(bottom.copy(alpha = 0.65f), Color.Transparent),
                                center = Offset(cx2, cy2),
                                radius = size.width * 0.8f,
                            ),
                            radius = size.width * 0.8f,
                            center = Offset(cx2, cy2),
                        )
                    },
                )
            }
            ConvxPlayerBackgroundStyle.LIVE_MESH, ConvxPlayerBackgroundStyle.FLUID_MESH -> {
                val angle = (phase * 180f / Math.PI.toFloat()) + if (style == ConvxPlayerBackgroundStyle.FLUID_MESH) 45f else 0f
                Box(
                    Modifier
                        .fillMaxSize()
                        .tiltedGradient(
                            listOf(top, bottom, top.copy(alpha = 0.9f)),
                            if (animated) angle else if (style == ConvxPlayerBackgroundStyle.FLUID_MESH) 45f else 0f,
                        ),
                )
            }
            ConvxPlayerBackgroundStyle.APPLE_MUSIC -> {
                Box(
                    Modifier.fillMaxSize().drawBehind {
                        drawRect(Brush.verticalGradient(0f to top, 0.55f to top, 1f to bottom))
                        drawRect(
                            Brush.radialGradient(
                                listOf(Color.White.copy(alpha = 0.10f), Color.Transparent),
                                center = Offset(size.width * 0.5f, size.height * 0.08f),
                                radius = size.width * 0.9f,
                            ),
                        )
                    },
                )
            }
            ConvxPlayerBackgroundStyle.GRADIENT -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .drawBehind {
                            drawRect(
                                if (hero) {
                                    Brush.verticalGradient(0f to top, 0.62f to top, 1f to bottom)
                                } else {
                                    Brush.verticalGradient(0f to top, 0.606f to top, 1f to bottom)
                                },
                            )
                        },
                )
            }
        }
    }
}

/** Ink colour for flat backgrounds: black over light stops, white over dark ones. */
internal fun flatInkColor(style: ConvxPlayerBackgroundStyle, staticColor: Int, gradientPreset: String): Color {
    val luminance =
        when (style) {
            ConvxPlayerBackgroundStyle.CUSTOM_GRADIENT -> gradientPresetColors(gradientPreset).map { it.luminance() }.average().toFloat()
            else -> Color(staticColor).luminance()
        }
    return if (luminance > 0.5f) Color.Black else Color.White
}
