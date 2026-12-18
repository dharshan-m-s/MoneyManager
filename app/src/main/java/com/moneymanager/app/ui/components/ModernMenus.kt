package com.moneymanager.app.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.moneymanager.app.ui.theme.LocalMmAmoledEnabled
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmType
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt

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
    fill = Color(0xFF1B2022),
    rim = Color.White.copy(alpha = 0.06f),
    label = Color(0xFFF1F3F2),
    secondaryLabel = Color(0xFFA5AEAE),
    separator = Color(0xFF30383A),
    pressed = Color.White.copy(alpha = 0.07f),
)

private val LightMenu = MmMenuColors(
    dark = false,
    fill = Color(0xFFFFFFFF),
    rim = Color.Black.copy(alpha = 0.07f),
    label = Color(0xFF202729),
    secondaryLabel = Color(0xFF6C7475),
    separator = Color(0xFFE5E8E5),
    pressed = Color(0xFFF0F1EE),
)

/**
 * The solid-panel variant for a pure-black page. The standard charcoal slab reads as a grey
 * sheet against AMOLED, so the fill drops toward the page and the white lift that marks a
 * pressed row is softened with it.
 */
private val AmoledMenu = DarkMenu.copy(
    fill = Color(0xFF0D1011),
    rim = Color.White.copy(alpha = 0.04f),
    pressed = Color.White.copy(alpha = 0.06f),
)

@Composable
fun mmMenuColors(): MmMenuColors = when {
    MaterialTheme.colors.isLight -> LightMenu
    LocalMmAmoledEnabled.current -> AmoledMenu
    else -> DarkMenu
}

/** A large, softly curved silhouette shared by every menu surface. */
val MmMenuShape: CornerBasedShape = mmSquircle(30.dp)

/** The pressed fill under a menu row's finger. */
private val MenuRowShape: CornerBasedShape = mmSquircle(14.dp)

/** The plate behind a launcher tile's glyph. */
private val MenuTileShape: CornerBasedShape = mmSquircle(16.dp)
private val MenuTileGlyphShape: CornerBasedShape = mmSquircle(11.dp)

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

/**
 * A quiet group caption inside a menu, used when a list has natural families (date, amount,
 * name) but every row should stay a full-width, easily scanned action.
 */
@Composable
fun MmMenuSectionLabel(
    text: String,
    colors: MmMenuColors = mmMenuColors()
) {
    Text(
        text.uppercase(),
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.9.sp,
        color = colors.secondaryLabel.copy(alpha = 0.82f),
        modifier = Modifier.padding(start = 26.dp, end = 18.dp, top = 7.dp, bottom = 3.dp)
    )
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
            .clip(MenuRowShape)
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
 * Launcher tile used by the Add and More menus.
 *
 * [prominent] gives primary actions (Expense/Income) more visual weight without making the
 * whole launcher huge. The glyph tint carries meaning; the plate stays neutral.
 */
@Composable
fun MmMenuTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    prominent: Boolean = false,
    subtitle: String? = null,
    colors: MmMenuColors = mmMenuColors()
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val view = LocalView.current
    val plateColor = when {
        selected -> MmColors.selection
        prominent -> tint.copy(alpha = if (colors.dark) 0.18f else 0.10f)
        colors.dark -> Color.White.copy(alpha = 0.06f)
        else -> MmColors.surfaceContainer
    }
    val minHeight = if (prominent) 76.dp else 64.dp
    val iconBox = if (prominent) 38.dp else 32.dp
    val iconSize = if (prominent) 20.dp else 18.dp
    Row(
        modifier = modifier
            .heightIn(min = minHeight)
            .clip(MenuTileShape)
            .background(
                when {
                    selected -> MmColors.selection
                    pressed -> colors.pressed
                    prominent -> tint.copy(alpha = if (colors.dark) 0.10f else 0.06f)
                    colors.dark -> Color.White.copy(alpha = 0.045f)
                    else -> MmColors.surfaceContainer.copy(alpha = 0.88f)
                }
            )
            .border(
                width = if (selected || prominent) 0.8.dp else 0.5.dp,
                color = when {
                    selected -> MmColors.brand.copy(alpha = 0.28f)
                    prominent -> tint.copy(alpha = 0.18f)
                    else -> colors.rim.copy(alpha = 0.7f)
                },
                shape = MenuTileShape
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
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(iconBox)
                .clip(MenuTileGlyphShape)
                .background(plateColor)
                .border(0.6.dp, tint.copy(alpha = if (prominent) 0.20f else 0.14f), MenuTileGlyphShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                label,
                fontSize = if (prominent) 14.sp else 13.sp,
                lineHeight = if (prominent) 18.sp else 17.sp,
                fontWeight = if (selected || prominent) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MmColors.brand else colors.label,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    color = colors.secondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Composed launcher primitives.
 *
 * These are intentionally not variations of [MmMenuTile]: Add is a small task surface with a
 * dominant pair of actions, a quiet cash pair and a separate transfer utility, while More is a
 * grouped navigation surface. Sharing the frosted panel and press material keeps them part of
 * the same family without forcing unrelated actions into identical tiles.
 */
@Composable
private fun mmLauncherPress(onClick: () -> Unit): Pair<Boolean, Modifier> {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val view = LocalView.current
    val handler = rememberUpdatedState(onClick)
    val press = Modifier.clickable(
        interactionSource = interaction,
        indication = null,
        role = Role.Button
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        handler.value()
    }
    return pressed to press
}

/** The dominant action in Add: a wide, semantic row with a short explanation. */
@Composable
fun MmLauncherPrimaryAction(
    label: String,
    hint: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: MmMenuColors = mmMenuColors()
) {
    val (pressed, press) = mmLauncherPress(onClick)
    val fill = when {
        pressed -> colors.pressed
        colors.dark -> tint.copy(alpha = 0.12f)
        else -> tint.copy(alpha = 0.07f)
    }
    Row(
        modifier = modifier
            .heightIn(min = 78.dp)
            .then(press)
            .clip(MenuTileShape)
            .background(fill)
            .border(0.8.dp, tint.copy(alpha = 0.20f), MenuTileShape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(MenuTileGlyphShape)
                .background(tint.copy(alpha = if (colors.dark) 0.20f else 0.12f))
                .border(0.6.dp, tint.copy(alpha = 0.22f), MenuTileGlyphShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                label,
                fontSize = 16.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                hint,
                style = MmType.caption,
                color = colors.secondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = colors.secondaryLabel,
            modifier = Modifier.size(18.dp)
        )
    }
}

/** A quiet secondary action, used for the two cash variants. */
@Composable
fun MmLauncherCompactAction(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: MmMenuColors = mmMenuColors()
) {
    val (pressed, press) = mmLauncherPress(onClick)
    val fill = when {
        pressed -> colors.pressed
        colors.dark -> Color.White.copy(alpha = 0.045f)
        else -> MmColors.surfaceContainer.copy(alpha = 0.88f)
    }
    Row(
        modifier = modifier
            .heightIn(min = 54.dp)
            .then(press)
            .clip(MenuTileShape)
            .background(fill)
            .border(0.5.dp, colors.rim.copy(alpha = 0.7f), MenuTileShape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        Text(
            label,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.Medium,
            color = colors.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Shared grid tile for launcher-style popovers (Add/More). Keeps equal geometry and a
 * consistent icon/title layout while allowing emphasis/selection variants.
 */
@Composable
fun MmLauncherGridTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    prominent: Boolean = false,
    selected: Boolean = false,
    horizontal: Boolean = true,
    colors: MmMenuColors = mmMenuColors()
) {
    val (pressed, press) = mmLauncherPress(onClick)
    val minHeight = when {
        prominent -> 74.dp
        horizontal -> 54.dp
        else -> 76.dp
    }
    // Subtle tactile layering: tinted resting surface, slightly deeper pressed state, one hairline rim.
    val fill = when {
        pressed -> if (prominent) tint.copy(alpha = if (colors.dark) 0.20f else 0.12f) else colors.pressed
        selected -> MmColors.selection
        prominent -> tint.copy(alpha = if (colors.dark) 0.13f else 0.08f)
        colors.dark -> Color.White.copy(alpha = 0.055f)
        else -> MmColors.surfaceContainer.copy(alpha = 0.94f)
    }
    val borderColor = when {
        selected -> MmColors.brand.copy(alpha = 0.30f)
        pressed -> tint.copy(alpha = 0.22f)
        prominent -> tint.copy(alpha = 0.18f)
        else -> colors.rim.copy(alpha = 0.78f)
    }
    val iconBox = if (prominent) 38.dp else 30.dp
    val iconSize = if (prominent) 20.dp else 17.dp

    val tileIcon: @Composable () -> Unit = {
        Box(
            Modifier
                .size(iconBox)
                .clip(MenuTileGlyphShape)
                .background(tint.copy(alpha = if (prominent) (if (colors.dark) 0.20f else 0.12f) else (if (colors.dark) 0.16f else 0.10f)))
                .border(0.6.dp, tint.copy(alpha = if (prominent) 0.22f else 0.14f), MenuTileGlyphShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
        }
    }
    val tileText: @Composable (Modifier) -> Unit = { textModifier ->
        Column(
            modifier = textModifier,
            verticalArrangement = Arrangement.spacedBy(if (hint == null) 0.dp else 2.dp),
            horizontalAlignment = if (horizontal) Alignment.Start else Alignment.CenterHorizontally
        ) {
            Text(
                label,
                fontSize = if (prominent) 15.sp else 13.sp,
                lineHeight = if (prominent) 19.sp else 17.sp,
                fontWeight = if (prominent || selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MmColors.brand else colors.label,
                maxLines = if (horizontal) 1 else 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (horizontal) TextAlign.Start else TextAlign.Center
            )
            if (hint != null) {
                Text(
                    hint,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    color = colors.secondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = if (horizontal) TextAlign.Start else TextAlign.Center
                )
            }
        }
    }

    val shape = MenuTileShape
    if (horizontal) {
        Row(
            modifier = modifier
                .heightIn(min = minHeight)
                .then(press)
                .clip(shape)
                .background(fill)
                .border(0.7.dp, borderColor, shape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            tileIcon()
            tileText(Modifier.weight(1f))
            if (selected) {
                Icon(Icons.Filled.Check, contentDescription = "Open", tint = MmColors.brand, modifier = Modifier.size(16.dp))
            }
        }
    } else {
        Column(
            modifier = modifier
                .heightIn(min = minHeight)
                .then(press)
                .clip(shape)
                .background(fill)
                .border(0.7.dp, borderColor, shape)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
        ) {
            tileIcon()
            tileText(Modifier.fillMaxWidth())
        }
    }
}

/**
 * A full-width row used by the Add transfer utility and by every More destination.
 * [selected] marks the open section; [hint] adds context without a second competing tile.
 */
@Composable
fun MmLauncherNavRow(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    selected: Boolean = false,
    colors: MmMenuColors = mmMenuColors()
) {
    val (pressed, press) = mmLauncherPress(onClick)
    val fill = when {
        pressed -> colors.pressed
        selected -> MmColors.selection
        else -> Color.Transparent
    }
    Row(
        modifier = modifier
            .heightIn(min = 52.dp)
            .then(press)
            .clip(MenuRowShape)
            .background(fill)
            .border(
                if (selected) 0.8.dp else 0.dp,
                if (selected) MmColors.brand.copy(alpha = 0.24f) else Color.Transparent,
                MenuRowShape
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier
                .size(32.dp)
                .clip(MenuTileGlyphShape)
                .background(tint.copy(alpha = if (colors.dark) 0.16f else 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                label,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MmColors.brand else colors.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (hint != null) {
                Text(
                    hint,
                    style = MmType.caption,
                    color = colors.secondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (selected) {
            Icon(
                Icons.Filled.Check,
                contentDescription = "Open",
                tint = MmColors.brand,
                modifier = Modifier.size(17.dp)
            )
        } else {
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = colors.secondaryLabel,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

enum class MmMenuHorizontalAlignment { Start, Center, End }

/**
 * A live menu produced by [MmAnchoredMenu]. The entry is owned by [MmAnchoredMenuHostState]
 * and rendered in the app's main window, which is what lets the panel sample the real page
 * backdrop through [mmMenuFrost]. A separate popup window cannot read that render layer.
 */
@Stable
class MmAnchoredMenuEntry internal constructor(
    val id: Int,
    initialAnchor: Rect,
    val width: Dp,
    val alignment: MmMenuHorizontalAlignment,
    private val onDismissRequested: () -> Unit
) {
    internal var anchor by mutableStateOf(initialAnchor)
    internal var content: @Composable ColumnScope.() -> Unit by mutableStateOf({})
    var visible by mutableStateOf(true)
        internal set
    private var notified = false

    /** Plays the exit animation; [notify] is false when the caller already closed the menu. */
    internal fun close(notify: Boolean) {
        if (notify && !notified) {
            notified = true
            onDismissRequested()
        }
        visible = false
    }
}

/**
 * Registry for in-window anchored menus. ModernRoot owns one instance and renders
 * [MmAnchoredMenuHostLayer] above the page and the floating dock, inside the glass backdrop
 * provider. Screens do not need to know any of this: [MmAnchoredMenu] finds the host through
 * [LocalMmAnchoredMenuHost] and falls back to an anchored Popup only when no host exists.
 */
@Stable
class MmAnchoredMenuHostState {
    internal val entries = mutableStateListOf<MmAnchoredMenuEntry>()
    private var nextId = 0

    internal fun show(
        anchor: Rect,
        width: Dp,
        alignment: MmMenuHorizontalAlignment,
        onDismiss: () -> Unit
    ): MmAnchoredMenuEntry {
        // Only one menu can be open at a time; closing an older one without notifying its
        // owner prevents a stale `expanded` flag from fighting the new menu.
        entries.toList().forEach { it.close(notify = false) }
        val entry = MmAnchoredMenuEntry(nextId++, anchor, width, alignment, onDismiss)
        entries.add(entry)
        return entry
    }

    internal fun close(id: Int, notify: Boolean) {
        entries.firstOrNull { it.id == id }?.close(notify)
    }

    internal fun remove(id: Int) {
        entries.removeAll { it.id == id }
    }

    internal fun updateAnchor(id: Int, anchor: Rect) {
        entries.firstOrNull { it.id == id }?.anchor = anchor
    }

    /** Dismisses every open menu, e.g. when the user navigates away. */
    fun dismissAll() {
        entries.toList().forEach { it.close(notify = true) }
    }
}

val LocalMmAnchoredMenuHost = staticCompositionLocalOf<MmAnchoredMenuHostState?> { null }

private val nextMenuId = AtomicInteger(0)

/**
 * Draws every registered anchored menu above the host's content. Place this once in the
 * root, inside the same composition that provides the live glass backdrop.
 */
@Composable
fun MmAnchoredMenuHostLayer(
    state: MmAnchoredMenuHostState,
    modifier: Modifier = Modifier
) {
    val entries = state.entries
    val active = entries.lastOrNull { it.visible }
    BackHandler(enabled = active != null) { active?.close(notify = true) }
    if (entries.isEmpty()) return

    var origin by remember { mutableStateOf(Offset.Zero) }
    val insets = androidx.compose.foundation.layout.WindowInsets.safeDrawing.asPaddingValues()
    val topInset = insets.calculateTopPadding()
    val bottomInset = insets.calculateBottomPadding()
    Box(
        modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInWindow() }
    ) {
        entries.toList().forEach { entry ->
            key(entry.id) {
                MmAnchoredMenuOverlay(
                    entry = entry,
                    hostOrigin = origin,
                    topInset = topInset,
                    bottomInset = bottomInset,
                    onFinished = { state.remove(entry.id) }
                )
            }
        }
    }
}

@Composable
private fun BoxScope.MmAnchoredMenuOverlay(
    entry: MmAnchoredMenuEntry,
    hostOrigin: Offset,
    topInset: Dp,
    bottomInset: Dp,
    onFinished: () -> Unit
) {
    val progress by animateFloatAsState(
        targetValue = if (entry.visible) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 640f),
        label = "mmMenuGrow"
    )
    LaunchedEffect(entry.visible) {
        if (!entry.visible) {
            delay(220)
            onFinished()
        }
    }
    val colors = mmMenuColors()
    // A small popup does not need to push the whole page back. A whisper of dimming anchors
    // it without the heavy full-screen scrim that made every sort tap feel like a modal.
    val scrimAlpha = if (colors.dark) 0.12f else 0.045f

    Layout(
        modifier = Modifier.fillMaxSize(),
        content = {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = progress.coerceIn(0f, 1f) }
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    // A plain pointer handler rather than clickable: the dismiss layer must not
                    // become a TalkBack stop of its own. Back and the menu rows remain the
                    // accessible ways in and out.
                    .pointerInput(entry.id) {
                        detectTapGestures { entry.close(notify = true) }
                    }
            )
            Box(Modifier.semantics { paneTitle = "Menu" }) {
                MmMenuPanel(width = entry.width, frost = true, colors = colors) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        entry.content(this)
                    }
                }
            }
        }
    ) { measurables, constraints ->
        val widthPx = constraints.maxWidth
        val heightPx = constraints.maxHeight
        val marginPx = 12.dp.roundToPx()
        val gapPx = 6.dp.roundToPx()
        val topLimit = (topInset.toPx() + 10.dp.toPx()).roundToInt().coerceAtLeast(marginPx)
        val bottomLimit = (heightPx - bottomInset.toPx() - 10.dp.toPx())
            .roundToInt()
            .coerceAtLeast(marginPx + 1)
        val scrim = measurables[0].measure(Constraints.fixed(widthPx, heightPx))
        val panel = measurables[1].measure(
            Constraints(
                minWidth = 0,
                maxWidth = (widthPx - marginPx * 2).coerceAtLeast(0),
                minHeight = 0,
                maxHeight = (bottomLimit - topLimit).coerceAtLeast(0)
            )
        )
        // Anchor bounds are captured in window coordinates; the host may be inset from the
        // window origin, so translate them into this layer's coordinate space.
        val anchor = entry.anchor.translate(-hostOrigin.x, -hostOrigin.y)
        val hasAnchor = !(anchor == Rect.Zero || anchor.width <= 0f || anchor.height <= 0f)
        val rawX = when (entry.alignment) {
            MmMenuHorizontalAlignment.Start -> anchor.left
            MmMenuHorizontalAlignment.Center -> anchor.center.x - panel.width / 2f
            MmMenuHorizontalAlignment.End -> anchor.right - panel.width
        }
        val lowest = (widthPx - marginPx - panel.width).coerceAtLeast(marginPx)
        val x = if (hasAnchor) rawX.roundToInt().coerceIn(marginPx, lowest)
        else (widthPx - panel.width) / 2
        val hangsDown = !hasAnchor || anchor.center.y < topLimit + (bottomLimit - topLimit) / 2f
        val y = when {
            !hasAnchor -> topLimit
            hangsDown -> (anchor.bottom.toInt() + gapPx).coerceIn(topLimit, bottomLimit - panel.height)
            else -> (anchor.top.toInt() - gapPx - panel.height).coerceIn(topLimit, bottomLimit - panel.height)
        }
        val originX = when (entry.alignment) {
            MmMenuHorizontalAlignment.Start -> 0f
            MmMenuHorizontalAlignment.Center -> 0.5f
            MmMenuHorizontalAlignment.End -> 1f
        }
        layout(widthPx, heightPx) {
            scrim.place(0, 0)
            panel.placeWithLayer(x, y) {
                alpha = progress.coerceIn(0f, 1f)
                val scale = 0.88f + 0.12f * progress
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(originX, if (hangsDown) 0f else 1f)
            }
        }
    }
}

/**
 * A menu hung off a trigger, grown out of the corner nearest that trigger.
 *
 * The normal implementation is an in-window overlay owned by ModernRoot: the panel stays in
 * the main window, so it can sample the live page backdrop for its frost, follows the trigger
 * while the page scrolls, and dismisses on an outside tap or Back. The overlay is not a new
 * accessibility window, so the trigger and the page remain in the same focus order.
 *
 * A screen composed outside that root (a preview, a test harness, a legacy activity) falls back
 * to an anchored Popup with the same geometry, growth and dismissal model. That popup uses the
 * solid menu slab because a second window cannot read the main window's backdrop layer.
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
    val host = LocalMmAnchoredMenuHost.current
    var anchor by remember { mutableStateOf(Rect.Zero) }
    val latestContent = rememberUpdatedState(menuContent)
    val latestDismiss = rememberUpdatedState(onDismiss)
    val entry = remember { mutableStateOf<MmAnchoredMenuEntry?>(null) }
    val id = remember { nextMenuId.getAndIncrement() }

    Box(
        modifier.onGloballyPositioned { coordinates ->
            val bounds = coordinates.boundsInWindow()
            if (bounds != anchor) {
                anchor = bounds
                entry.value?.anchor = bounds
            }
        }
    ) { trigger() }

    if (host == null) {
        LegacyPopupAnchoredMenu(
            expanded = expanded,
            onDismiss = onDismiss,
            width = width,
            horizontalAlignment = horizontalAlignment,
            menuContent = menuContent
        )
        return
    }

    SideEffect {
        if (expanded) {
            val open = entry.value
            if (open == null) {
                val created = host.show(anchor, width, horizontalAlignment) {
                    latestDismiss.value()
                }
                created.content = { latestContent.value(this) }
                entry.value = created
            }
        } else {
            entry.value?.let {
                host.close(it.id, notify = false)
                entry.value = null
            }
        }
    }
    DisposableEffect(host, id) {
        onDispose { host.remove(id) }
    }
}

/**
 * Fallback used only when no in-window host is available. It keeps the original Popup
 * geometry and behaviour, but deliberately asks for the solid slab: the frost cannot cross
 * a window boundary safely.
 */
@Composable
private fun LegacyPopupAnchoredMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    width: Dp,
    horizontalAlignment: MmMenuHorizontalAlignment,
    menuContent: @Composable ColumnScope.() -> Unit
) {
    val anchor = remember { MmMenuAnchor() }
    val provider = remember {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: androidx.compose.ui.unit.IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                anchor.bounds = anchorBounds
                anchor.window = windowSize
                return IntOffset.Zero
            }
        }
    }
    val progress by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 640f),
        label = "mmMenuGrow"
    )
    if (!expanded && progress <= 0.01f) return
    val colors = mmMenuColors()
    val scrimAlpha = if (colors.dark) 0.20f else 0.10f

    Popup(
        popupPositionProvider = provider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(
            focusable = true,
            dismissOnClickOutside = false,
            dismissOnBackPress = true,
            clippingEnabled = false
        )
    ) {
        Layout(
            modifier = Modifier.fillMaxSize(),
            content = {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = progress.coerceIn(0f, 1f) }
                        .background(Color.Black.copy(alpha = scrimAlpha))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss
                        )
                )
                Box(
                    Modifier.semantics { paneTitle = "Menu" }.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                ) {
                    MmMenuPanel(width = width, frost = false, colors = colors) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        ) { menuContent() }
                    }
                }
            }
        ) { measurables, constraints ->
            val widthPx = constraints.maxWidth
            val heightPx = constraints.maxHeight
            val marginPx = 14.dp.roundToPx()
            val gapPx = 6.dp.roundToPx()
            val scrim = measurables[0].measure(Constraints.fixed(widthPx, heightPx))
            val panel = measurables[1].measure(
                Constraints(
                    minWidth = 0,
                    maxWidth = (widthPx - marginPx * 2).coerceAtLeast(0),
                    minHeight = 0,
                    maxHeight = (heightPx - marginPx * 2).coerceAtLeast(0)
                )
            )
            val bounds = anchor.bounds
            val rawX = when (horizontalAlignment) {
                MmMenuHorizontalAlignment.Start -> bounds.left.toFloat()
                MmMenuHorizontalAlignment.Center -> bounds.center.x.toFloat() - panel.width / 2f
                MmMenuHorizontalAlignment.End -> bounds.right.toFloat() - panel.width
            }
            val x = rawX.roundToInt().coerceIn(
                marginPx,
                (widthPx - marginPx - panel.width).coerceAtLeast(marginPx)
            )
            val lowest = (heightPx - marginPx - panel.height).coerceAtLeast(marginPx)
            val hangsDown = bounds.center.y.toFloat() < heightPx / 2f
            val y = when {
                bounds == androidx.compose.ui.unit.IntRect.Zero -> marginPx
                hangsDown -> (bounds.bottom + gapPx).coerceIn(marginPx, lowest)
                else -> (bounds.top - gapPx - panel.height).coerceIn(marginPx, lowest)
            }
            layout(widthPx, heightPx) {
                scrim.place(0, 0)
                panel.placeWithLayer(x, y) {
                    alpha = (progress * 1.8f).coerceIn(0f, 1f)
                    val scale = 0.86f + 0.14f * progress
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(1f, if (hangsDown) 0f else 1f)
                }
            }
        }
    }
}

/** The window-space rectangle of the trigger, captured by the popup's position provider. */
private class MmMenuAnchor {
    var bounds: androidx.compose.ui.unit.IntRect = androidx.compose.ui.unit.IntRect.Zero
    var window: IntSize = IntSize.Zero
}
