package com.piboh.axolotl.desktop.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalAppDarkTheme = staticCompositionLocalOf { false }

val DarkColorScheme = darkColorScheme(
    primary = AxolotlPurplePrimary,
    secondary = AxolotlPink,
    tertiary = AxolotlOrange,
    background = AxolotlPurpleDark,
    surface = AxolotlSurface,
    surfaceVariant = Color(0xFF382A54),
    onPrimary = Color(0xFF2A0054),
    onSecondary = Color(0xFF4A0025),
    onTertiary = Color(0xFF4E1600),
    onBackground = AxolotlWhite,
    onSurface = AxolotlLightPurple,
    onSurfaceVariant = Color(0xFFCBC4D8),
    error = Color(0xFFFF5252),
    onError = AxolotlWhite
)

val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = AxolotlWhite,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = AxolotlPink,
    onSecondary = AxolotlWhite,
    secondaryContainer = AxolotlPink.copy(alpha = 0.15f),
    onSecondaryContainer = AxolotlPink.copy(alpha = 0.85f),
    tertiary = AxolotlOrange,
    onTertiary = AxolotlBlack,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutline.copy(alpha = 0.6f),
    surfaceTint = LightPrimary,
    error = Color(0xFFD32F2F),
    onError = AxolotlWhite
)

@Composable
fun AxolotlTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorSchemeOverride: ColorScheme? = null,
    content: @Composable () -> Unit
) {
    val finalColorScheme = colorSchemeOverride ?: if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalAppDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = finalColorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content
        )
    }
}
