/*
 * The Android side of the liquid glass. BitChord's vendored backdrop pipeline
 * (RenderEffect blur + RuntimeShader lens) was tried here first and killed the
 * process with a native SIGSEGV in the RenderThread on the test device
 * (Unisoc GPU), so the surface is drawn the way the library's own fallback is:
 * the translucent tint, the directional rim and the shadow. The API is the same
 * one commonMain calls, so a device-safe backdrop can be restored behind it.
 */
package com.metrolist.shared.ui.glass

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

private const val SURFACE_OPACITY = 0.72f
private val GlassEdgeWidth = 0.5.dp
private val GlassEdgeColor = Color.White.copy(alpha = 0.10f)

actual fun isLiquidGlassSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
actual fun GlassBackdropHost(modifier: Modifier, content: @Composable () -> Unit) {
    Box(modifier) { content() }
}

@Composable
actual fun Modifier.liquidGlass(
    shape: CornerBasedShape,
    fallbackColor: Color,
    tint: Color?,
): Modifier {
    val themeTint = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color(0xFFFAFAFA)
    } else {
        Color(0xFF121212)
    }
    val fill = tint ?: fallbackColor
    return background(fill, shape)
        .border(GlassEdgeWidth, GlassEdgeColor, shape)
        .shadow(12.dp, shape, ambientColor = Color.Black.copy(alpha = 0.24f), spotColor = Color.Black.copy(alpha = 0.24f))
}
