package com.moneymanager.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.moneymanager.app.ui.theme.MmColors

/**
 * A radio mark in the app's own language: a neutral hairline ring that takes the high-contrast ink
 * when chosen, with a neutral dot that springs into it. The whole 48dp box is the target, not just the 22dp mark, so it
 * behaves like the rest of the touch surfaces even inside a dense picker row.
 */
@Composable
fun MmRadioButton(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val ring by animateColorAsState(
        targetValue = when {
            !enabled -> MmColors.outline.copy(alpha = 0.5f)
            selected -> MmColors.textPrimary
            else -> MmColors.outline
        },
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 500f),
        label = "mmRadioRing"
    )
    val dot by animateFloatAsState(
        targetValue = if (selected && enabled) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 620f),
        label = "mmRadioDot"
    )
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .border(2.dp, ring, CircleShape)
                .background(
                    if (selected) MmColors.selection else Color.Transparent
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(10.dp)
                    .graphicsLayer {
                        scaleX = dot
                        scaleY = dot
                    }
                    .clip(CircleShape)
                    .background(if (enabled) MmColors.textPrimary else MmColors.textTertiary)
            )
        }
    }
}
