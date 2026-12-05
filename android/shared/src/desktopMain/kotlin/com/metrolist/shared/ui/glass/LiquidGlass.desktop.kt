/*
 * The glass surface where the backdrop pass does not exist: the same rim and
 * tint, drawn without the blur and the lens.
 */
package com.metrolist.shared.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

actual fun isLiquidGlassSupported(): Boolean = false

@Composable
actual fun GlassBackdropHost(modifier: Modifier, content: @Composable () -> Unit) {
    Box(modifier) { content() }
}

@Composable
actual fun Modifier.liquidGlass(
    shape: CornerBasedShape,
    fallbackColor: Color,
    tint: Color?,
): Modifier =
    background(tint ?: fallbackColor, shape)
        .border(0.5.dp, Color.White.copy(alpha = 0.10f), shape)
