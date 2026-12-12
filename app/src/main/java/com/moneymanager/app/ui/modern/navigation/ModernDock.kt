package com.moneymanager.app.ui.modern.navigation

import android.view.HapticFeedbackConstants
import com.moneymanager.app.ui.components.mmSquircle
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneymanager.app.ui.components.mmGlassHighlight
import com.moneymanager.app.ui.components.mmLiquidGlass
import com.moneymanager.app.ui.components.pressableClick
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType
import com.moneymanager.app.ui.navigation.Destination
import kotlin.math.abs

/** Which floating menu, if any, is open above the dock. Exactly one can be open at a time. */
internal enum class DockOverlay { NONE, ADD, MORE }

internal enum class DockTab(
    val label: String,
    val icon: ImageVector,
    val route: String?
) {
    HOME("Home", Icons.Filled.Home, Destination.Dashboard.route),
    TRANSACTIONS("Activity", Icons.AutoMirrored.Filled.ReceiptLong, Destination.Transactions.route),
    ACCOUNTS("Accounts", Icons.Filled.AccountBalance, Destination.Accounts.route),
    MORE("More", Icons.Filled.GridView, null)
}

/**
 * Floating glass navigation. The backdrop is recorded by ModernRoot from the actual NavHost
 * page; this component renders the material and owns presentation/interaction state.
 */
@Composable
internal fun ModernDock(
    currentRoute: String,
    overlay: DockOverlay,
    onNavigate: (String) -> Unit,
    onToggleAdd: () -> Unit,
    onToggleMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedSlot = when {
        currentRoute == DockTab.TRANSACTIONS.route -> 1
        currentRoute == DockTab.ACCOUNTS.route -> 3
        currentRoute in setOf(
            Destination.Bills.route,
            Destination.Cash.route,
            Destination.Income.route,
            Destination.SpendSummary.route,
            Destination.Budget.route,
            Destination.Categories.route,
            Destination.Reimbursements.route,
            Destination.PersonalLoan.route,
            Destination.Settings.route
        ) || overlay == DockOverlay.MORE -> 4
        else -> 0
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = MmSpacing.lg, vertical = MmSpacing.sm)
            .height(80.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .mmLiquidGlass(cornerRadius = 36.dp)
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val unit = maxWidth / 4.8f
                // The four visible tabs sit at these centres inside the weighted row: two
                // leading tabs, the add gap, then the two trailing tabs.
                val slotCenters = remember(unit) {
                    listOf(0.5f, 1.5f, 3.3f, 4.3f).map { unit * it }
                }
                val selectedTabIndex = when (selectedSlot) {
                    1 -> 1
                    3 -> 2
                    4 -> 3
                    else -> 0
                }
                val selectedCenter = slotCenters[selectedTabIndex]
                var dragOffset by remember { mutableStateOf(0.dp) }
                LaunchedEffect(selectedTabIndex) { dragOffset = 0.dp }
                val desiredCenter = (selectedCenter + dragOffset)
                    .coerceIn(slotCenters.first(), slotCenters.last())
                val indicatorTarget = (desiredCenter - 30.dp).coerceAtLeast(0.dp)
                val indicatorX by animateDpAsState(
                    targetValue = indicatorTarget,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
                    label = "dockSelectionPosition"
                )
                // The pill draws out a little while it is travelling, then gathers back to its
                // resting shape. Both the offset and the squash read the spring in the layout
                // and draw phases rather than in composition: reading them here recomposed the
                // whole tab row — four icons, four labels and the glass surface — on every
                // frame of the animation, which is what made a tab change feel slow.
                val stepPx = with(LocalDensity.current) { unit.toPx() }.coerceAtLeast(1f)
                val view = LocalView.current
                val density = LocalDensity.current
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset { IntOffset(indicatorX.roundToPx(), 0) }
                        .size(width = 62.dp, height = 58.dp)
                        .graphicsLayer {
                            val travelLag = (
                                kotlin.math.abs(indicatorTarget.value - indicatorX.value) /
                                    stepPx
                                ).coerceIn(0f, 1f)
                            scaleX = 1f + travelLag * 0.22f
                            scaleY = 1f - travelLag * 0.10f
                        }
                        // A second, smaller lens lets the selected item refract the page
                        // independently of the dock's broader frosted surface.
                        .clip(mmSquircle(27.dp))
                        .background(MmColors.selection)
                        .border(0.6.dp, MmColors.brand.copy(alpha = 0.20f), mmSquircle(27.dp))
                        .mmGlassHighlight(cornerRadius = 27.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp)
                        // The bar is also a scrubber: dragging across it hands the selection to
                        // the tab under the finger. The pill lags behind by design, so it reads
                        // as one thing being drawn across rather than four separate taps.
                        .pointerInput(overlay, selectedTabIndex, unit) {
                            if (overlay != DockOverlay.NONE) return@pointerInput
                            fun nearest(center: androidx.compose.ui.unit.Dp): Int =
                                slotCenters.indices.minBy { index ->
                                    abs((slotCenters[index] - center).value)
                                }
                            var ticked = selectedTabIndex
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    ticked = selectedTabIndex
                                    dragOffset = 0.dp
                                },
                                onDragCancel = { dragOffset = 0.dp },
                                onDragEnd = {
                                    val target = nearest(
                                        (selectedCenter + dragOffset)
                                            .coerceIn(slotCenters.first(), slotCenters.last())
                                    )
                                    dragOffset = 0.dp
                                    if (target != selectedTabIndex) {
                                        when (target) {
                                            0 -> onNavigate(DockTab.HOME.route!!)
                                            1 -> onNavigate(DockTab.TRANSACTIONS.route!!)
                                            2 -> onNavigate(DockTab.ACCOUNTS.route!!)
                                            else -> onToggleMore()
                                        }
                                    }
                                },
                                onHorizontalDrag = { change, delta ->
                                    change.consume()
                                    val next = (selectedCenter + dragOffset + with(density) { delta.toDp() })
                                        .coerceIn(slotCenters.first(), slotCenters.last())
                                    dragOffset = next - selectedCenter
                                    val nearestIndex = nearest(next)
                                    if (nearestIndex != ticked) {
                                        view.performHapticFeedback(
                                            HapticFeedbackConstants.CLOCK_TICK
                                        )
                                        ticked = nearestIndex
                                    }
                                }
                            )
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DockItem(DockTab.HOME, selectedSlot == 0, Modifier.weight(1f)) {
                        onNavigate(DockTab.HOME.route!!)
                    }
                    DockItem(DockTab.TRANSACTIONS, selectedSlot == 1, Modifier.weight(1f)) {
                        onNavigate(DockTab.TRANSACTIONS.route!!)
                    }
                    Box(Modifier.weight(0.8f).fillMaxHeight())
                    DockItem(DockTab.ACCOUNTS, selectedSlot == 3, Modifier.weight(1f)) {
                        onNavigate(DockTab.ACCOUNTS.route!!)
                    }
                    DockItem(DockTab.MORE, selectedSlot == 4, Modifier.weight(1f), onToggleMore)
                }
            }
        }

        AddOrb(
            expanded = overlay == DockOverlay.ADD,
            onClick = onToggleAdd,
            modifier = Modifier.align(Alignment.TopCenter).offset(y = (-13).dp)
        )
    }
}

@Composable
private fun AddOrb(
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "dockAdd"
    )
    val scale by animateFloatAsState(
        targetValue = if (expanded) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
        label = "dockAddScale"
    )
    Box(
        modifier = modifier
            .size(52.dp)
            .testTag("dock.add")
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(MmColors.addOrbFill)
            .mmGlassHighlight(cornerRadius = 27.dp)
            .pressableClick(haptic = true, onClick = onClick)
            .semantics {
                contentDescription = if (expanded) "Close add menu" else "Add transaction"
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Filled.Add,
            contentDescription = null,
            tint = MmColors.onAddOrb,
            modifier = Modifier.size(27.dp).graphicsLayer { rotationZ = rotation }
        )
    }
}

@Composable
private fun DockItem(
    tab: DockTab,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tint by animateColorAsState(
        targetValue = if (selected) MmColors.brand else MmColors.textTertiary,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 500f),
        label = "dockTint"
    )
    val iconScale = remember { Animatable(1f) }
    val iconRotation = remember { Animatable(0f) }
    LaunchedEffect(selected) {
        if (selected) {
            // A tiny squash, overshoot and settle gives the selected symbol a tactile arrival.
            iconScale.snapTo(0.88f)
            iconRotation.snapTo(-7f)
            iconScale.animateTo(
                targetValue = 1.16f,
                animationSpec = spring(dampingRatio = 0.48f, stiffness = 620f)
            )
            iconRotation.animateTo(
                targetValue = 4f,
                animationSpec = spring(dampingRatio = 0.42f, stiffness = 560f)
            )
            iconScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 560f)
            )
            iconRotation.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 620f)
            )
        } else {
            iconScale.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 520f))
            iconRotation.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 600f))
        }
    }
    Column(
        modifier = modifier
            .fillMaxHeight()
            .testTag("dock.${tab.name.lowercase()}")
            .padding(horizontal = 2.dp, vertical = 5.dp)
            .clip(mmSquircle(24.dp))
            .pressableClick(haptic = true, onClick = onClick)
            .semantics {
                contentDescription = if (selected) "${tab.label}, selected" else tab.label
            }
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            tab.icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp).graphicsLayer {
                scaleX = iconScale.value
                scaleY = iconScale.value
                rotationZ = iconRotation.value
            }
        )
        Text(
            tab.label,
            color = tint,
            style = MmType.caption.copy(fontSize = 11.sp, lineHeight = 14.sp),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 3.dp)
        )
    }
}
