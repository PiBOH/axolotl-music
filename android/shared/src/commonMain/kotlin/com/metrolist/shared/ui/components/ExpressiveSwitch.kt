/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.components

import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * The settings switch, Material 3's own.
 *
 * This stays the one name every settings row already calls, so the switch a row
 * gets is decided here and nowhere else. It is [Switch] as the theme draws it —
 * the expressive track and thumb, the theme's colours, the platform's touch
 * target and state motion — instead of a hand-drawn capsule that ignores the
 * palette. A null [onCheckedChange] makes it a read-out and the row owns the tap.
 */
@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
    )
}
