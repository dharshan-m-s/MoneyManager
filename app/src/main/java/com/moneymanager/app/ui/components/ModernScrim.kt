package com.moneymanager.app.ui.components

import androidx.compose.animation.core.EaseInCubic
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.moneymanager.app.ui.theme.MmColors

/**
 * How many samples the floor's ramp is cut into. A two-stop gradient is interpolated
 * linearly in the shader, which is the wrong curve for a fade this tall and bands visibly
 * across a near-flat colour on an 8-bit display. Short spans between eased stops avoid it.
 */
private const val MmFloorStops = 16

/**
 * The floor the floating dock stands on: the page's own colour, feathered in from nothing
 * at the top to solid at the bottom.
 *
 * This is deliberately a flat gradient rather than another glass layer. A blur here would
 * have to sample the page scrolling underneath on every frame; the dock itself still carries
 * the glass, so the frosted reading survives where it is actually looked at. The long,
 * eased lead-in is what keeps the wash from ending on a visible line.
 */
@Composable
fun MmBottomFadeScrim(
    height: Dp,
    modifier: Modifier = Modifier,
    pageColor: Color = MmColors.background
) {
    val animatedHeight by animateDpAsState(
        targetValue = height,
        animationSpec = tween(durationMillis = 220),
        label = "mmDockFloorHeight"
    )
    val brush = remember(pageColor) {
        Brush.verticalGradient(
            colorStops = Array(MmFloorStops) { index ->
                val t = index / (MmFloorStops - 1f)
                t to pageColor.copy(alpha = EaseInCubic.transform(t))
            }
        )
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(animatedHeight)
            .background(brush)
    )
}

/**
 * A dead strip under the floating dock so a thumb that just misses the bar lands on
 * nothing rather than on a row scrolling past beneath it.
 *
 * Drawn after the page and before the dock and its overlays, so those still receive their
 * own touches. It swallows everything it is hit with, including the start of a scroll,
 * which is how a floating bar behaves on iOS as well.
 */
@Composable
fun MmFloatingBarsTapGuard(
    height: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent().changes.forEach { it.consume() }
                    }
                }
            }
    )
}
