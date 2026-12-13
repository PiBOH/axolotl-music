/*
 * The liquid glass boundary. The real surface — backdrop capture, RenderEffect
 * blur and RuntimeShader refraction — is the Android actual in this module;
 * the other targets draw the same rim and tint without the backdrop pass.
 * Ported from BitChord (kushagrasinghx/BitChord, ui/components/LiquidGlass.kt),
 * credited in Licences_attributions.md.
 */
package com.metrolist.shared.ui.glass

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** Whether this platform can draw the backdrop-pass glass. */
expect fun isLiquidGlassSupported(): Boolean

/**
 * Records everything composed inside it so the glass surfaces above sample the
 * page they cover. Every app root wraps its content once.
 */
@Composable
expect fun GlassBackdropHost(modifier: Modifier = Modifier, content: @Composable () -> Unit)

/**
 * Renders this surface as liquid glass over [GlassBackdropHost]'s recording:
 * vibrancy, blur and lens refraction, a directional rim and a shadow. [tint] is
 * drawn over the glass; leave it null for the theme's own glass tint.
 *
 * A surface on a platform or an OS without the backdrop pass is filled with
 * [fallbackColor] and keeps the hairline, so a control never disappears.
 */
@Composable
expect fun Modifier.liquidGlass(
    shape: CornerBasedShape,
    fallbackColor: Color,
    tint: Color? = null,
): Modifier
