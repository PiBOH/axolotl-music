/*
 * The Android side of the liquid glass: the vendored Kyant0/backdrop pipeline
 * (Apache-2.0) plus BitChord's glue, credited in Licences_attributions.md.
 */
package com.metrolist.shared.ui.glass

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.glass.backdrop.Backdrop
import com.metrolist.shared.ui.glass.backdrop.backdrops.layerBackdrop
import com.metrolist.shared.ui.glass.backdrop.backdrops.rememberLayerBackdrop
import com.metrolist.shared.ui.glass.backdrop.drawBackdrop
import com.metrolist.shared.ui.glass.backdrop.effects.blur
import com.metrolist.shared.ui.glass.backdrop.effects.colorControls
import com.metrolist.shared.ui.glass.backdrop.effects.lens
import com.metrolist.shared.ui.glass.backdrop.highlight.Highlight
import com.metrolist.shared.ui.glass.backdrop.internal.ShapeProvider
import com.metrolist.shared.ui.glass.backdrop.shadow.Shadow

/** The app UI every glass surface samples. */
val LocalAppBackdrop = staticCompositionLocalOf<Backdrop> { error("No AppBackdrop provided") }

private const val VIBRANCY = 1f
private const val BLUR_RADIUS_DP = 8f
private const val LENS_HEIGHT = 0.5f
private const val LENS_AMOUNT = 0.5f
private const val LENS_MAX_DP = 48f
private const val SURFACE_OPACITY = 0.4f
private const val GLASS_RESOLUTION_SCALE = 0.33f

private val GlassEdgeWidth = 0.5.dp
private val GlassEdgeColor = Color.White.copy(alpha = 0.10f)

actual fun isLiquidGlassSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
actual fun GlassBackdropHost(modifier: Modifier, content: @Composable () -> Unit) {
    // The app's own screens paint their surfaces, so the recording is what the
    // reader sees: no extra background is laid down under it.
    val backdrop = rememberLayerBackdrop()
    CompositionLocalProvider(LocalAppBackdrop provides backdrop) {
        Box(modifier.layerBackdrop(backdrop)) { content() }
    }
}

@Composable
actual fun Modifier.liquidGlass(
    shape: CornerBasedShape,
    fallbackColor: Color,
    tint: Color?,
): Modifier {
    if (!isLiquidGlassSupported()) {
        return background(fallbackColor, shape).border(GlassEdgeWidth, GlassEdgeColor, shape)
    }
    val backdrop = LocalAppBackdrop.current
    val density = LocalDensity.current
    val blurPx = with(density) { BLUR_RADIUS_DP.dp.toPx() } * GLASS_RESOLUTION_SCALE
    val lensHeightPx = with(density) { (LENS_HEIGHT * LENS_MAX_DP).dp.toPx() } * GLASS_RESOLUTION_SCALE
    val lensAmountPx = with(density) { (LENS_AMOUNT * LENS_MAX_DP).dp.toPx() } * GLASS_RESOLUTION_SCALE
    val themeTint = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color(0xFFFAFAFA)
    } else {
        Color(0xFF121212)
    }
    val surfaceTintColor = tint ?: themeTint.copy(alpha = SURFACE_OPACITY)
    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            colorControls(saturation = 1f + 0.5f * VIBRANCY)
            blur(blurPx)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                lens(
                    refractionHeight = lensHeightPx,
                    refractionAmount = lensAmountPx,
                    depthEffect = true,
                    chromaticAberration = true,
                )
            }
        },
        highlight = { Highlight.Default },
        shadow = { Shadow.Default },
        onDrawSurface = { drawRect(color = surfaceTintColor, size = size) },
        backdropScale = GLASS_RESOLUTION_SCALE,
    )
}
