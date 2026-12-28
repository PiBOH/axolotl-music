package com.metrolist.android.ui.player

import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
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
import com.music.bitchord.ui.player.MeshGradientBackground
import com.music.bitchord.ui.player.rememberArtworkColors
import com.music.bitchord.ui.player.rememberFullArtworkBlurImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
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

/** Six drifting colour blobs over near-black, the Convx glow backdrop. */
@Composable
private fun ConvxGlowBackdrop(
    paletteColors: List<Color>,
    animated: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors =
        remember(paletteColors) {
            paletteColors.ifEmpty { listOf(Color(0xFF2C2C2E), Color(0xFF1A1A1C), Color.Black) }
        }
    val progress: State<Float> =
        if (animated) {
            val transition = rememberInfiniteTransition(label = "convxGlow")
            transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(20000, easing = LinearEasing), RepeatMode.Restart),
                label = "convxGlowProgress",
            )
        } else {
            remember { mutableFloatStateOf(0f) }
        }
    Box(
        modifier.fillMaxSize().drawBehind {
            val p = progress.value
            val width = size.width
            val height = size.height

            fun rotatedColorAt(index: Int): Color {
                val n = colors.size
                val idx = index.toFloat() + p * n
                val a = floor(idx).toInt() % n
                val b = (a + 1) % n
                val frac = idx - floor(idx)
                return lerp(colors[a], colors[b], frac)
            }

            fun oscillate(min: Float, max: Float, phase: Float): Float {
                val v = sin(2f * PI.toFloat() * (p + phase))
                return min + (max - min) * ((v + 1f) * 0.5f)
            }

            fun blob(
                color: Color,
                cx: Float,
                cy: Float,
                radius: Float,
                centerAlpha: Float,
                midAlpha: Float,
            ) = Brush.radialGradient(
                colors = listOf(color.copy(alpha = centerAlpha), color.copy(alpha = midAlpha), Color.Transparent),
                center = Offset(width * cx, height * cy),
                radius = width * radius,
            )

            drawRect(color = Color(0xFF050505))
            drawRect(
                brush =
                    blob(
                        rotatedColorAt(0),
                        oscillate(0.0f, 1.0f, 0.00f),
                        oscillate(0.0f, 0.5f, 0.07f),
                        oscillate(0.8f, 1.6f, 0.12f),
                        0.85f,
                        0.5f,
                    ),
            )
            drawRect(
                brush =
                    blob(
                        rotatedColorAt(1),
                        oscillate(1.0f, 0.0f, 0.2f),
                        oscillate(0.5f, 1.0f, 0.25f),
                        oscillate(0.7f, 1.5f, 0.18f),
                        0.8f,
                        0.45f,
                    ),
            )
            drawRect(
                brush =
                    blob(
                        rotatedColorAt(2),
                        oscillate(0.2f, 0.8f, 0.33f),
                        oscillate(0.8f, 0.2f, 0.36f),
                        oscillate(0.6f, 1.4f, 0.29f),
                        0.75f,
                        0.4f,
                    ),
            )
            drawRect(
                brush =
                    blob(
                        rotatedColorAt(3),
                        oscillate(0.3f, 0.7f, 0.44f),
                        oscillate(0.2f, 0.8f, 0.41f),
                        oscillate(0.9f, 1.7f, 0.47f),
                        0.7f,
                        0.35f,
                    ),
            )
            drawRect(
                brush =
                    blob(
                        rotatedColorAt(4),
                        oscillate(0.4f, 0.6f, 0.55f),
                        oscillate(0.0f, 1.0f, 0.51f),
                        oscillate(0.7f, 1.5f, 0.58f),
                        0.65f,
                        0.3f,
                    ),
            )
            drawRect(
                brush =
                    blob(
                        rotatedColorAt(5),
                        oscillate(0.0f, 1.0f, 0.66f),
                        oscillate(0.5f, 0.7f, 0.62f),
                        oscillate(0.8f, 1.8f, 0.69f),
                        0.6f,
                        0.25f,
                    ),
            )
        },
    )
}

/** Three counter-rotating blurred copies of the cover, melted into a live mesh. */
@Composable
private fun ConvxLiveMeshBackdrop(
    image: ImageBitmap?,
    fallbackTop: Color,
    fallbackBottom: Color,
    animated: Boolean,
    modifier: Modifier = Modifier,
) {
    val anchorRotation: State<Float>
    val fastRotation: State<Float>
    val slowRotation: State<Float>
    if (animated) {
        val transition = rememberInfiniteTransition(label = "convxLiveMesh")
        anchorRotation =
            transition.animateFloat(
                initialValue = 0f,
                targetValue = -360f,
                animationSpec = infiniteRepeatable(tween(80000, easing = LinearEasing), RepeatMode.Restart),
                label = "convxAnchorRotation",
            )
        fastRotation =
            transition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(40000, easing = LinearEasing), RepeatMode.Restart),
                label = "convxFastRotation",
            )
        slowRotation =
            transition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(60000, easing = LinearEasing), RepeatMode.Restart),
                label = "convxSlowRotation",
            )
    } else {
        val zero = remember { mutableFloatStateOf(0f) }
        anchorRotation = zero
        fastRotation = zero
        slowRotation = zero
    }
    val colorFilter = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.8f) }) }
    Box(
        modifier
            .fillMaxSize()
            .clipToBounds()
            .graphicsLayer {
                scaleX = 1.7f
                scaleY = 1.7f
            }
            .blur(24.dp),
    ) {
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize().graphicsLayer { rotationZ = anchorRotation.value },
            )
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopStart,
                colorFilter = colorFilter,
                modifier =
                    Modifier.fillMaxSize().graphicsLayer {
                        rotationZ = fastRotation.value
                        alpha = 0.6f
                    },
            )
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.BottomEnd,
                colorFilter = colorFilter,
                modifier =
                    Modifier.fillMaxSize().graphicsLayer {
                        rotationZ = slowRotation.value
                        alpha = 0.5f
                    },
            )
        } else {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(fallbackTop, fallbackBottom))))
        }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.2f)))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.25f)))))
    }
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
                val palette = rememberArtworkColors(artworkUrl)
                ConvxGlowBackdrop(
                    paletteColors = palette.colors,
                    animated = animated,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            ConvxPlayerBackgroundStyle.LIVE_MESH -> {
                val blurredCover = rememberFullArtworkBlurImage(imageUrl = artworkUrl)
                ConvxLiveMeshBackdrop(
                    image = blurredCover,
                    fallbackTop = top,
                    fallbackBottom = bottom,
                    animated = animated,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            ConvxPlayerBackgroundStyle.FLUID_MESH -> {
                val palette = rememberArtworkColors(artworkUrl)
                MeshGradientBackground(
                    palette = palette,
                    modifier = Modifier.fillMaxSize(),
                    trackKey = artworkUrl,
                )
            }
            ConvxPlayerBackgroundStyle.GRADIENT, ConvxPlayerBackgroundStyle.APPLE_MUSIC -> {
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

/** Surface behind a cover or row thumbnail, adapted to the selected backdrop. */
@Composable
internal fun convxArtworkSurface(style: ConvxPlayerBackgroundStyle, ink: Color): Color =
    when (style) {
        ConvxPlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.surfaceVariant
        ConvxPlayerBackgroundStyle.STATIC, ConvxPlayerBackgroundStyle.CUSTOM_GRADIENT -> ink.copy(alpha = 0.2f)
        else -> Color.White.copy(alpha = 0.2f)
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
