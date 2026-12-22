package com.moneymanager.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType

/**
 * The single dialog material used by the app: a softly rounded surface that settles in
 * with a critically damped scale, a clear title/body hierarchy and action pills that match
 * the rest of the floating controls.
 *
 * Business behaviour stays at the call site — this only replaces the stock Material dialog
 * presentation.
 */
@Composable
fun MmDialog(
    onDismissRequest: () -> Unit,
    title: String,
    message: String? = null,
    confirmLabel: String = "OK",
    onConfirm: (() -> Unit)? = null,
    dismissLabel: String? = "Cancel",
    destructive: Boolean = false,
    icon: ImageVector? = null,
    confirmEnabled: Boolean = true,
    dismissEnabled: Boolean = true,
    confirmLoading: Boolean = false,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val progress by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 620f),
        label = "mmDialogGrow"
    )
    val shape = MmSquircleShape(28.dp)

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val scrim = if (MaterialTheme.colors.isLight) 0.20f else 0.44f
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrim * progress))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                )
                .imePadding()
                .padding(horizontal = 26.dp, vertical = MmSpacing.xl),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    // Consume taps on the plate so only the scrim dismisses.
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .graphicsLayer {
                        alpha = (progress * 1.8f).coerceIn(0f, 1f)
                        val scale = 0.94f + 0.06f * progress
                        scaleX = scale
                        scaleY = scale
                    },
                shape = shape,
                color = MmColors.surface,
                border = BorderStroke(0.7.dp, MmColors.outline.copy(alpha = 0.50f)),
                elevation = 0.dp
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(MmSpacing.xl)
                ) {
                    if (icon != null) {
                        MmIconBadge(
                            icon = icon,
                            tint = if (destructive) MmColors.destructive else MmColors.accent,
                            size = 44.dp
                        )
                        Spacer(Modifier.height(MmSpacing.md))
                    }
                    Text(title, style = MmType.sectionTitle, color = MmColors.textPrimary)
                    if (!message.isNullOrBlank()) {
                        Spacer(Modifier.height(MmSpacing.sm))
                        Text(message, style = MmType.body, color = MmColors.textSecondary)
                    }
                    content?.invoke(this)
                    Spacer(Modifier.height(MmSpacing.xl))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (dismissLabel != null) {
                            DialogAction(
                                label = dismissLabel,
                                primary = false,
                                destructive = false,
                                enabled = dismissEnabled,
                                onClick = onDismissRequest
                            )
                            Spacer(Modifier.width(MmSpacing.sm))
                        }
                        if (onConfirm != null) {
                            DialogAction(
                                label = confirmLabel,
                                primary = true,
                                destructive = destructive,
                                enabled = confirmEnabled,
                                loading = confirmLoading,
                                onClick = onConfirm
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogAction(
    label: String,
    primary: Boolean,
    destructive: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    loading: Boolean = false
) {
    val fill = when {
        destructive -> MmColors.destructive
        primary -> MmColors.accentFill
        else -> Color.Transparent
    }
    val content = when {
        primary || destructive -> MmColors.onAccent
        else -> MmColors.textSecondary
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = fill.copy(alpha = if (enabled) fill.alpha else fill.alpha * 0.45f),
        border = if (primary || destructive) null else BorderStroke(0.8.dp, MmColors.outline.copy(alpha = 0.60f)),
        elevation = 0.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .then(
                    if (enabled && !loading) {
                        Modifier.pressableClick(haptic = true, onClick = onClick)
                    } else Modifier
                )
                .padding(horizontal = 18.dp, vertical = 11.dp)
        ) {
            if (loading) {
                MmLoadingIndicator(
                    strokeWidth = 2.dp,
                    color = content,
                    size = 16.dp
                )
            } else {
                Text(
                    text = label,
                    style = MmType.label,
                    color = content.copy(alpha = if (enabled) content.alpha else content.alpha * 0.55f),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
