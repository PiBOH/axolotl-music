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
import com.metrolist.shared.generated.resources.logo2
import com.metrolist.shared.settings.Settings
import org.jetbrains.compose.resources.painterResource

/**
 * The in-app logo, chosen together with the launcher icon from
 * `Settings.shared.appIcon` (ORIGINAL = `logos/1`, NEW = `logos/2`).
 * A platform may override it through [LocalAppLogo].
 */
val LocalAppLogo = staticCompositionLocalOf<Painter?> { null }

@Composable
fun appLogoPainter(): Painter =
    LocalAppLogo.current ?: if (Settings.shared.appIcon == "NEW") {
        painterResource(Res.drawable.logo2)
    } else {
        painterResource(Res.drawable.logo)
    }
