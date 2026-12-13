package com.moneymanager.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing

/**
 * One action inside a held context menu. A plain data holder so call sites can build the list
 * without reaching into layout code.
 */
@Immutable
data class MmHeldAction(
    val label: String,
    val icon: ImageVector? = null,
    val description: String? = null,
    val destructive: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)

/**
 * The action menu a held list item lifts into, in the shape BitChord uses for its songs: the page
 * falls back behind a scrim, the item comes forward onto a floating plate, and its actions hang
 * underneath it.
 *
 * This is a deliberately independent implementation of that interaction, not a copy of the
 * reference source. The preview is supplied by the caller so the item is drawn in the app's own
 * language; the menu reuses [MmMenuPanel]/[MmMenuRow] so held actions and launcher menus share one
 * material. Tapping the scrim, pressing Back or choosing an action closes it.
 */
@Composable
fun MmHeldContextMenu(
    visible: Boolean,
    onDismiss: () -> Unit,
    preview: @Composable () -> Unit,
    actions: List<MmHeldAction>
) {
    // Hold the dialog composed until its exit spring has settled, so dismissing reads as the
    // plate settling back rather than the window vanishing.
    var keepComposed by remember { mutableStateOf(visible) }
    LaunchedEffect(visible) { if (visible) keepComposed = true }
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (visible) {
            spring(dampingRatio = 0.76f, stiffness = 420f)
        } else {
            tween(durationMillis = 180)
        },
        label = "mmHeldMenu"
    )
    LaunchedEffect(progress) {
        if (!visible && progress <= 0.01f) keepComposed = false
    }
    if (!keepComposed) return

    val colors = mmMenuColors()
    val scrim = if (colors.dark) Color.Black.copy(alpha = 0.48f) else Color.Black.copy(alpha = 0.22f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(scrim.copy(alpha = scrim.alpha * progress))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 340.dp)
                    .padding(horizontal = MmSpacing.xl)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .graphicsLayer {
                        val scale = 0.88f + 0.12f * progress
                        scaleX = scale
                        scaleY = scale
                        translationY = (1f - progress) * 22.dp.toPx()
                        alpha = (progress * 1.6f).coerceIn(0f, 1f)
                    },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // The picked-up item. Its plate is the same surface as the page cards so the
                // lift reads as the card rising off the list, not as a new surface appearing.
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 22.dp,
                            shape = MmSquircleShape(24.dp),
                            clip = false
                        ),
                    shape = MmSquircleShape(24.dp),
                    color = MmColors.surface,
                    border = BorderStroke(0.6.dp, MmColors.outline.copy(alpha = 0.45f)),
                    elevation = 0.dp
                ) {
                    Box(Modifier.padding(MmSpacing.card)) { preview() }
                }

                MmMenuPanel(width = null, frost = false, colors = colors) {
                    // Keep ordinary actions together and push destructive ones to their own
                    // group below a separator. This is the one place a mis-tap is expensive,
                    // so colour alone is not the only signal.
                    val (ordinary, destructive) = actions.partition { !it.destructive }
                    ordinary.forEach { action ->
                        MmMenuRow(
                            label = action.label,
                            icon = action.icon,
                            description = action.description,
                            enabled = action.enabled,
                            colors = colors,
                            onClick = action.onClick
                        )
                    }
                    if (ordinary.isNotEmpty() && destructive.isNotEmpty()) {
                        MmMenuSeparator(colors = colors)
                    }
                    destructive.forEach { action ->
                        MmMenuRow(
                            label = action.label,
                            icon = action.icon,
                            description = action.description,
                            destructive = true,
                            enabled = action.enabled,
                            colors = colors,
                            onClick = action.onClick
                        )
                    }
                }
            }
        }
    }
}
