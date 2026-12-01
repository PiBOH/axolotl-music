package com.piboh.axolotl.desktop.presentation.screens.settings

import com.piboh.axolotl.desktop.generated.resources.Res
import com.piboh.axolotl.desktop.generated.resources.ic_automirrored_rounded_arrow_back
import com.piboh.axolotl.desktop.generated.resources.ic_rounded_chevron_right
import org.jetbrains.compose.resources.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * One labelled block of the settings root. The grouping is the Android settings
 * information architecture: a short label, then the categories that belong
 * together, ordered from the library outwards to the app itself.
 */
private data class SettingsHomeGroup(
    val label: String,
    val sections: List<SettingsSection>,
)

/**
 * The root order. Updates closes the data block instead of being a System row,
 * and System is appended last only once the About logo has unlocked it. The
 * 1.55-only pages are never rows here: each one is reached from the native
 * category it belongs to, so the two settings trees never duplicate an option.
 */
private fun settingsHomeGroups(showSystem: Boolean): List<SettingsHomeGroup> = buildList {
    add(
        SettingsHomeGroup(
            label = "YOUR LIBRARY",
            sections = listOf(
                SettingsSection.LIBRARY,
                SettingsSection.PLAYBACK,
                SettingsSection.EQUALIZER,
            ),
        ),
    )
    add(
        SettingsHomeGroup(
            label = "PERSONALIZATION",
            sections = listOf(
                SettingsSection.APPEARANCE,
                SettingsSection.SHORTCUTS,
            ),
        ),
    )
    add(
        SettingsHomeGroup(
            label = "CONNECTED SERVICES",
            sections = listOf(
                SettingsSection.ACCOUNTS,
                SettingsSection.DEVICE_SYNC,
            ),
        ),
    )
    add(
        SettingsHomeGroup(
            label = "DATA & UPDATES",
            sections = listOf(
                SettingsSection.BACKUP,
                SettingsSection.V155_UPDATES,
            ),
        ),
    )
    add(SettingsHomeGroup(label = "ABOUT", sections = listOf(SettingsSection.ABOUT)))
    if (showSystem) {
        add(SettingsHomeGroup(label = "SYSTEM", sections = listOf(SettingsSection.SYSTEM)))
    }
}

@Composable
fun SettingsOverviewMenu(
    onSelectSection: (SettingsSection) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Settings",
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    showSystem: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.surface.luminance() < 0.5f
    val groups = settingsHomeGroups(showSystem)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 24.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack, modifier = Modifier.padding(end = 8.dp)) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_automirrored_rounded_arrow_back),
                            contentDescription = "Back",
                            tint = colors.onSurface,
                        )
                    }
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // One item: the root is short, and composing every block up front keeps
        // the last rows reachable without a lazy pass (tests and keyboard use
        // scroll to them by name).
        item(key = "settings-home-groups") {
            Column(modifier = Modifier.fillMaxWidth()) {
                groups.forEach { group ->
                    SettingsHomeGroupBlock(
                        group = group,
                        isDark = isDark,
                        onSelectSection = onSelectSection,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsHomeGroupBlock(
    group: SettingsHomeGroup,
    isDark: Boolean,
    onSelectSection: (SettingsSection) -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = group.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = colors.primary,
            modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 6.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color.Transparent),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            group.sections.forEachIndexed { index, section ->
                SettingsHomeRow(
                    section = section,
                    isDark = isDark,
                    shape = getGroupShape(index, group.sections.size),
                    onClick = { onSelectSection(section) },
                )
            }
        }
    }
}

@Composable
private fun SettingsHomeRow(
    section: SettingsSection,
    isDark: Boolean,
    shape: Shape,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val customColors = getCategoryColors(section, isDark)

    Surface(
        onClick = onClick,
        shape = shape,
        color = colors.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(customColors.first)
            ) {
                Icon(
                    painter = painterResource(section.icon),
                    contentDescription = null,
                    tint = customColors.second,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = section.title,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1
                )
                Text(
                    text = section.subtitle,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface.copy(alpha = 0.65f),
                    maxLines = 2
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                painter = painterResource(Res.drawable.ic_rounded_chevron_right),
                contentDescription = null,
                tint = colors.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
