package com.piboh.axolotl.desktop.presentation.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

import com.piboh.axolotl.desktop.presentation.components.IntroSplash

/**
 * The window's one root: the startup intro or the shell, never both.
 *
 * [IntroSplash] is a full-size `clickable` surface, so it must not sit over a
 * live shell — controls underneath would be invisible but hit-testable and the
 * click that dismisses the intro would be a click they silently lose.
 */
@Composable
fun AppRoot(
    showIntro: Boolean,
    introStyle: String,
    introBackground: String,
    shell: @Composable () -> Unit
) {
    var introFinished by remember { mutableStateOf(false) }
    if (showIntro && !introFinished) {
        IntroSplash(
            style = introStyle,
            background = introBackground,
            onFinished = { introFinished = true }
        )
    } else {
        shell()
    }
}
