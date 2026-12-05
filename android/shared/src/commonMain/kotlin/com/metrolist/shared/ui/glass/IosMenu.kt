/*
 * The iOS menu panel, ported from BitChord (kushagrasinghx/BitChord,
 * ui/components/IosMenu.kt) and credited in Licences_attributions.md. The
 * springs, the corner growth and the row metrics are the reference's; the
 * backdrop frost it took from haze/backdrop is this project's liquid glass, and
 * the popover is a Compose Popup so it opens over the player sheet.
 */
package com.metrolist.shared.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

/** The panel's own greys, rather than the theme's surface roles: it floats over artwork. */
@Immutable
data class IosMenuColors(
    val dark: Boolean,
    val fill: Color,
    val rim: Color,
    val label: Color,
    val secondaryLabel: Color,
    val separator: Color,
    val pressed: Color,
)

private val DarkMenu = IosMenuColors(
    dark = true,
    fill = Color(0xF21C1C1E),
    rim = Color.White.copy(alpha = 0.10f),
    label = Color.White.copy(alpha = 0.92f),
    secondaryLabel = Color.White.copy(alpha = 0.60f),
    separator = Color.White.copy(alpha = 0.10f),
    pressed = Color.White.copy(alpha = 0.10f),
)

private val LightMenu = IosMenuColors(
    dark = false,
    fill = Color(0xF2F6F6F7),
    rim = Color.Black.copy(alpha = 0.06f),
    label = Color(0xFF1A1A1A),
    secondaryLabel = Color(0xFF1A1A1A).copy(alpha = 0.55f),
    separator = Color.Black.copy(alpha = 0.09f),
    pressed = Color.Black.copy(alpha = 0.07f),
)

@Composable
fun iosMenuColors(): IosMenuColors =
    if (MaterialTheme.colorScheme.background.luminance() >= 0.5f) LightMenu else DarkMenu

/** The panel's silhouette: a large, continuously curved corner. */
val IosMenuShape: androidx.compose.foundation.shape.CornerBasedShape = ContinuousCornerShape(30.dp)

/** Wide enough for the longest action on one line or two. */
val IosMenuWidth = 256.dp

/** Shadow, slab and rim, on the shared liquid glass. */
@Composable
fun Modifier.iosMenuPanel(colors: IosMenuColors = iosMenuColors()): Modifier =
    this
        .shadow(
            elevation = 24.dp,
            shape = IosMenuShape,
            ambientColor = Color.Black.copy(alpha = 0.30f),
            spotColor = Color.Black.copy(alpha = 0.30f),
        )
        .clip(IosMenuShape)
        .liquidGlass(IosMenuShape, fallbackColor = colors.fill, tint = colors.fill)
        .border(0.5.dp, colors.rim, IosMenuShape)

/** The break between groups: a hairline inset from the panel's edges. */
@Composable
fun IosMenuSeparator(colors: IosMenuColors = iosMenuColors()) {
    Box(
        Modifier.fillMaxWidth().height(17.dp).padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.separator))
    }
}

/**
 * One line of the menu: the glyph in a fixed column so labels line up, then the
 * label and its optional dimmer line, and an optional value at the far end. A
 * press paints a rounded fill under the row rather than a ripple.
 */
@Composable
fun IosMenuRow(
    label: String,
    icon: ImageVector?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    description: String? = null,
    value: String? = null,
    iconTint: Color? = null,
    enabled: Boolean = true,
) {
    val colors = iosMenuColors()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val alpha = if (enabled) 1f else 0.4f
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clip(ContinuousCornerShape(14.dp))
            .background(if (pressed) colors.pressed else Color.Transparent)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = enabled,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )
            .heightIn(min = 44.dp)
            .padding(start = 12.dp, end = 14.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = (iconTint ?: colors.label).let { it.copy(alpha = it.alpha * alpha) },
                    modifier = Modifier.size(21.dp),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                color = colors.label.copy(alpha = colors.label.alpha * alpha),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 17.sp,
                    lineHeight = 21.sp,
                    letterSpacing = (-0.3).sp,
                ),
                fontWeight = FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (description != null) {
                Text(
                    text = description,
                    color = colors.secondaryLabel.copy(alpha = colors.secondaryLabel.alpha * alpha),
                    fontSize = 14.sp,
                    lineHeight = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (value != null) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = value,
                color = colors.secondaryLabel,
                fontSize = 15.sp,
                maxLines = 1,
            )
        }
    }
}

/**
 * A menu hung off a control, grown out of the corner nearest it: critically
 * damped (stiffness 600, no bounce) so it settles without overshooting, and out
 * on a 170 ms ease. Dismissed by a tap outside or Back; the caller owns [item],
 * which is non-null while the menu is wanted.
 */
@Composable
fun <T : Any> IosMenuPopover(
    item: T?,
    onDismiss: () -> Unit,
    alignment: Alignment = Alignment.BottomEnd,
    offset: IntOffset = IntOffset(-16, -24),
    content: @Composable (T) -> Unit,
) {
    if (item == null) return
    val progress = remember { Animatable(0f) }
    LaunchedEffect(item) {
        progress.snapTo(0f)
        progress.animateTo(
            1f,
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 600f),
        )
    }
    val colors = iosMenuColors()
    Popup(
        alignment = alignment,
        offset = offset,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = IosMenuWidth)
                .width(IosMenuWidth)
                .iosMenuPanel(colors)
                .graphicsLayer {
                    val p = progress.value.coerceIn(0f, 1f)
                    alpha = (p * 2.5f).coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(1f, 1f)
                    val scale = 0.3f + 0.7f * p
                    scaleX = scale
                    scaleY = scale
                }
                .padding(vertical = 8.dp),
        ) {
            content(item)
        }
    }
}
