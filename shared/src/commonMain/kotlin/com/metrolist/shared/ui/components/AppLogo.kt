/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.painter.Painter
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.logo
import org.jetbrains.compose.resources.painterResource

/** The logo painted by the platform; the desktop app supplies the one picked in Appearance. */
val LocalAppLogo = staticCompositionLocalOf<Painter?> { null }

@Composable
fun appLogoPainter(): Painter = LocalAppLogo.current ?: painterResource(Res.drawable.logo)
