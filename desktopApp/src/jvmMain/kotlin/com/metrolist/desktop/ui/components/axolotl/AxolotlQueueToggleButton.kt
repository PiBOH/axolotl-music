package com.metrolist.desktop.ui.components.axolotl

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.ui.icons.MetrolistIcons

/**
 * The frozen full player's queue toggle: the queue glyph, an optional label and
 * a badge with the queue size. The label is hidden on wide layouts.
 */
@Composable
fun AxolotlQueueToggleButton(
    visible: Boolean,
    isQueueOpen: Boolean,
    queueCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = false,
    shape: Shape = RoundedCornerShape(18.dp),
    height: Dp = 42.dp,
    containerColor: Color? = null,
    contentColor: Color? = null,
) {
    val colors = MaterialTheme.colorScheme
    AnimatedVisibility(
        visible = visible,
        enter =
            fadeIn(tween(180)) +
                scaleIn(initialScale = 0.85f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)) +
                expandHorizontally(animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)),
        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.85f, animationSpec = tween(150)) + shrinkHorizontally(animationSpec = tween(180)),
    ) {
        val defaultContainer = containerColor ?: colors.surfaceContainerHighest.copy(alpha = 0.6f)
        val defaultContent = contentColor ?: colors.onSurfaceVariant
        val animatedContainer by animateColorAsState(
            targetValue = if (isQueueOpen) colors.primaryContainer else defaultContainer,
            animationSpec = tween(180),
            label = "queueToggleContainer",
        )
        val animatedContent by animateColorAsState(
            targetValue = if (isQueueOpen) colors.onPrimaryContainer else defaultContent,
            animationSpec = tween(180),
            label = "queueToggleContent",
        )
        Row(
            modifier =
                modifier
                    .height(height)
                    .clip(shape)
                    .background(animatedContainer)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
                contentDescription = "Queue",
                tint = animatedContent,
                modifier = Modifier.size(20.dp),
            )
            if (showLabel) {
                Text(
                    text = "Queue",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = animatedContent,
                )
            }
            if (queueCount > 0) {
                Box(
                    modifier =
                        Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (isQueueOpen) colors.primary else colors.surfaceContainer)
                            .testTag("axolotl-queue-count"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (queueCount > 99) "99+" else queueCount.toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isQueueOpen) colors.onPrimary else colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
