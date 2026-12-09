package com.moneymanager.app.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.moneymanager.app.ui.theme.MmColors

/**
 * The colour roles of a floating menu panel. These are deliberately independent of
 * the page's surface roles: a menu can float over artwork or a photographic backdrop,
 * where the page containers were never tuned for contrast.
 */
@Immutable
data class MmMenuColors(
    val dark: Boolean,
    val fill: Color,
    val rim: Color,
    val label: Color,
    val secondaryLabel: Color,
    val separator: Color,
    /** The rounded fill under the row a finger is on. */
    val pressed: Color,
)

private val DarkMenu = MmMenuColors(
    dark = true,
    fill = Color(0xFF1C1C1E),
    rim = Color.White.copy(alpha = 0.10f),
    label = Color.White.copy(alpha = 0.94f),
    secondaryLabel = Color.White.copy(alpha = 0.60f),
    separator = Color.White.copy(alpha = 0.10f),
    pressed = Color.White.copy(alpha = 0.10f),
)

private val LightMenu = MmMenuColors(
    dark = false,
    fill = Color(0xFFF6F6F7),
    rim = Color.Black.copy(alpha = 0.06f),
    label = Color(0xFF1A1A1A),
    secondaryLabel = Color(0xFF1A1A1A).copy(alpha = 0.55f),
    separator = Color.Black.copy(alpha = 0.09f),
    pressed = Color.Black.copy(alpha = 0.07f),
)

@Composable
fun mmMenuColors(): MmMenuColors =
    if (MaterialTheme.colors.isLight) LightMenu else DarkMenu

/** A large, softly curved silhouette shared by every menu surface. */
val MmMenuShape = RoundedCornerShape(30.dp)

/**
 * Shadow, slab and rim — the menu's material without its contents.
 *
 * [frost] draws the BitChord-style frosted slab, sampling the page recorded by the
 * floating chrome. Menus hosted in a separate window (an anchored popup) pass false
 * and get the same slab as a solid surface, because a popup window cannot safely draw
 * the main window's backdrop render node.
 */
@Composable
fun MmMenuPanel(
    modifier: Modifier = Modifier,
    width: Dp? = 260.dp,
    frost: Boolean = true,
    colors: MmMenuColors = mmMenuColors(),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = MmMenuShape
    Box(
        modifier = modifier
            .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth())
            // The panel is recorded into its own layer for the frost, which clips a
            // shadow drawn on the same node. Cast it from a plain wrapper instead.
            .shadow(
                elevation = 24.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.30f),
                spotColor = Color.Black.copy(alpha = 0.30f)
            )
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .then(
                    if (frost) {
                        Modifier.mmMenuFrost(shape)
                    } else {
                        Modifier.clip(shape).background(colors.fill)
                    }
                )
                .border(0.5.dp, colors.rim, shape)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                content = content
            )
        }
    }
}

/** The break between groups: a hairline inset from the panel's edges, with air either side. */
@Composable
fun MmMenuSeparator(colors: MmMenuColors = mmMenuColors()) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(17.dp)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.separator)
        )
    }
}

/**
 * One line of a menu: a fixed leading glyph column so labels align whether a row has
 * an icon or not, then the label, an optional description, an optional value and an
 * optional trailing control.
 *
 * Pressing paints a rounded fill under the row rather than a ripple.
 */
@Composable
fun MmMenuRow(
    label: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    description: String? = null,
    value: String? = null,
    selected: Boolean = false,
    destructive: Boolean = false,
    enabled: Boolean = true,
    iconTint: Color? = null,
    colors: MmMenuColors = mmMenuColors(),
    trailing: (@Composable () -> Unit)? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val view = LocalView.current
    val alpha = if (enabled) 1f else 0.4f
    val foreground = when {
        destructive -> MmColors.expense
        else -> colors.label
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (pressed && enabled) colors.pressed else Color.Transparent)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = enabled,
                        role = Role.Button
                    ) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                        } else {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                        onClick()
                    }
                } else Modifier
            )
            .heightIn(min = 44.dp)
            .padding(start = 12.dp, end = 14.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = (iconTint ?: foreground).copy(alpha = (iconTint ?: foreground).alpha * alpha),
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                color = foreground.copy(alpha = foreground.alpha * alpha),
                fontSize = 17.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.2).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (description != null) {
                Text(
                    text = description,
                    color = colors.secondaryLabel.copy(alpha = colors.secondaryLabel.alpha * alpha),
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (value != null) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = value,
                color = colors.secondaryLabel.copy(alpha = colors.secondaryLabel.alpha * alpha),
                fontSize = 15.sp,
                maxLines = 1
            )
        }
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.Filled.Check,
                contentDescription = "Selected",
                tint = MmColors.accent,
                modifier = Modifier.size(19.dp)
            )
        }
        trailing?.invoke()
    }
}

/**
 * A compact glyph-over-label tile used by the Add and More launchers. The whole tile
 * is the touch target, with a pressed fill and haptic on release.
 */
@Composable
fun MmMenuTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    colors: MmMenuColors = mmMenuColors()
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val view = LocalView.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                when {
                    selected -> MmColors.accent.copy(alpha = 0.14f)
                    pressed -> colors.pressed
                    colors.dark -> Color.White.copy(alpha = 0.06f)
                    else -> colors.fill.copy(alpha = 0.72f)
                }
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button
            ) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                } else {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(tint.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(9.dp))
        Text(
            label,
            style = MaterialTheme.typography.body2,
            fontWeight = FontWeight.SemiBold,
            color = colors.label,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

enum class MmMenuHorizontalAlignment { Start, Center, End }

/**
 * A menu hung off a trigger, aligned to the trigger's trailing edge and grown from the
 * corner nearest it. This replaces Material's default [androidx.compose.material.DropdownMenu]
 * with the same interaction language as the floating Add/More panels.
 */
@Composable
fun MmAnchoredMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    menuContent: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 252.dp,
    horizontalAlignment: MmMenuHorizontalAlignment = MmMenuHorizontalAlignment.End,
    trigger: @Composable () -> Unit
) {
    Box(modifier) { trigger() }

    if (!expanded) return

    val density = LocalDensity.current
    val provider = remember(horizontalAlignment, density) {
        MmMenuPositionProvider(
            horizontal = horizontalAlignment,
            marginPx = with(density) { 10.dp.roundToPx() },
            gapPx = with(density) { 6.dp.roundToPx() }
        )
    }
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val progress by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 720f),
        label = "mmMenuGrow"
    )
    Popup(
        popupPositionProvider = provider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(
            focusable = true,
            dismissOnClickOutside = true,
            dismissOnBackPress = true,
            clippingEnabled = false
        )
    ) {
        MmMenuPanel(
            width = width,
            frost = false,
            modifier = Modifier.graphicsLayer {
                alpha = (progress * 1.6f).coerceIn(0f, 1f)
                val scale = 0.90f + 0.10f * progress
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(
                    if (horizontalAlignment == MmMenuHorizontalAlignment.Start) 0f else 1f,
                    0.5f
                )
            },
            content = menuContent
        )
    }
}

private class MmMenuPositionProvider(
    private val horizontal: MmMenuHorizontalAlignment,
    private val marginPx: Int,
    private val gapPx: Int
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: androidx.compose.ui.unit.IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val popupWidth = popupContentSize.width
        val popupHeight = popupContentSize.height
        val anchorWidth = anchorBounds.width
        val anchorLeft = anchorBounds.left
        val anchorRight = anchorBounds.right
        val anchorTop = anchorBounds.top
        val anchorBottom = anchorBounds.bottom

        val startX = when (horizontal) {
            MmMenuHorizontalAlignment.Start -> anchorLeft
            MmMenuHorizontalAlignment.Center -> anchorLeft + (anchorWidth - popupWidth) / 2
            MmMenuHorizontalAlignment.End -> anchorRight - popupWidth
        }
        val maxX = (windowSize.width - popupWidth - marginPx).coerceAtLeast(marginPx)
        val x = startX.coerceIn(marginPx, maxX)

        val below = anchorBottom + gapPx
        val above = anchorTop - popupHeight - gapPx
        val y = when {
            below + popupHeight <= windowSize.height - marginPx -> below
            above >= marginPx -> above
            else -> (windowSize.height - popupHeight - marginPx).coerceAtLeast(marginPx)
        }
        return IntOffset(x, y)
    }
}
