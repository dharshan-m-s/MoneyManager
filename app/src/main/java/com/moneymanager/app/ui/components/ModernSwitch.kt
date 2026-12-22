package com.moneymanager.app.ui.components

import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.moneymanager.app.ui.theme.MmColors

/**
 * A tactile, iOS-style switch: a capsule track with a white pill thumb that stretches
 * toward the direction it is travelling while pressed.
 *
 * The interaction model mirrors the reference application rather than Material's
 * [androidx.compose.material.Switch]:
 *  - independent spring specifications for thumb travel and press stretch;
 *  - a 48dp minimum touch target around a compact 64dp x 28dp track;
 *  - RTL-aware travel and stretch origin;
 *  - haptics only when the value actually changes, not on the first composition;
 *  - a full disabled treatment.
 *
 * The enabled track uses the original v3.1.3 bright-green pair, tuned separately for light and
 * dark mode; the disabled track is neutral, and the thumb stays white in both appearances.
 */
@Composable
fun MmIosSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val context = LocalContext.current
    val view = LocalView.current
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) <= 0f
        }.getOrDefault(false)
    }
    val thumbSpec: AnimationSpec<Float> = if (reducedMotion) {
        snap()
    } else {
        spring(dampingRatio = 0.78f, stiffness = 700f)
    }
    val stretchSpec: AnimationSpec<Float> = if (reducedMotion) {
        snap()
    } else {
        spring(dampingRatio = 0.70f, stiffness = 900f)
    }
    val trackSpec: AnimationSpec<Color> = if (reducedMotion) {
        snap()
    } else {
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 640f)
    }

    val position by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = thumbSpec,
        label = "mmSwitchThumb"
    )
    val stretch by animateFloatAsState(
        targetValue = if (pressed && enabled) 1.16f else 1f,
        animationSpec = stretchSpec,
        label = "mmSwitchStretch"
    )
    val track by animateColorAsState(
        targetValue = when {
            checked -> MmColors.switchEnabled
            else -> MmColors.switchTrackOff
        },
        animationSpec = trackSpec,
        label = "mmSwitchTrack"
    )

    // Skip the initial composition so a switch scrolling into view stays quiet.
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(checked) {
        if (settled && enabled) {
            val feedback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.KEYBOARD_TAP
            }
            view.performHapticFeedback(feedback)
        }
        settled = true
    }

    val interactive = onCheckedChange != null
    Box(
        modifier = modifier
            .then(
                if (interactive) {
                    Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .toggleable(
                            value = checked,
                            enabled = enabled,
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Switch,
                            onValueChange = { onCheckedChange.invoke(it) }
                        )
                        .then(
                            if (contentDescription != null) {
                                Modifier.semantics { this.contentDescription = contentDescription }
                            } else Modifier
                        )
                } else Modifier
            )
            .graphicsLayer { alpha = if (enabled) 1f else 0.42f },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(TrackWidth, TrackHeight)
                .clip(CircleShape)
                .background(track),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                Modifier
                    .graphicsLayer {
                        val travel = (TrackWidth - ThumbWidth - ThumbPadding * 2).toPx()
                        val x = ThumbPadding.toPx() + travel * position
                        translationX = if (ltr) x else -x
                        // Grow from the edge the thumb is leaving, so the stretch reads
                        // as reaching toward the other side.
                        transformOrigin = TransformOrigin(if (checked == ltr) 1f else 0f, 0.5f)
                        scaleX = stretch
                    }
                    .size(ThumbWidth, ThumbHeight)
                    .shadow(2.dp, CircleShape)
                    .background(Color.White, CircleShape)
            )
        }
    }
}

private val TrackWidth = 64.dp
private val TrackHeight = 28.dp
private val ThumbWidth = 40.dp
private val ThumbHeight = 24.dp
private val ThumbPadding = 2.dp
