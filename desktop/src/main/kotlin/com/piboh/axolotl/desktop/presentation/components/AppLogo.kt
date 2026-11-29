package com.piboh.axolotl.desktop.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import com.piboh.axolotl.desktop.generated.resources.Res
import com.piboh.axolotl.desktop.generated.resources.app_logo
import org.jetbrains.compose.resources.painterResource

/**
 * The official Axolotl Music mark.
 *
 * The raster source is the repository's official 1024 px icon, which already
 * carries a transparent circle around the mark, so it sits on any surface
 * without a white square behind it and keeps its detail at small sizes.
 * A caller controls the size; the logo is never tinted, because its blue-violet
 * ring is part of the brand.
 */
@Composable
fun AppLogo(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    Image(
        painter = painterResource(Res.drawable.app_logo),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(CircleShape),
    )
}
