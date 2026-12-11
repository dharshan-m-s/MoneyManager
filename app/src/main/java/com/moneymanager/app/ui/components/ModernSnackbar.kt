package com.moneymanager.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.SnackbarData
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType

/**
 * The app's transient message bar. Material's default snackbar is a flat dark slab with its own
 * corner radius and a stock text button; this re-skins it as one of the app's floating surfaces:
 * a continuous-corner plate, a hairline rim, and a quiet accent action that shares [MmTextButton]'s
 * press language. Announcements stay polite for TalkBack.
 */
@Composable
fun MmSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        MmSnackbar(data)
    }
}

@Composable
private fun MmSnackbar(data: SnackbarData) {
    val shape = mmSquircle(18.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MmSpacing.lg, vertical = MmSpacing.sm)
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = shape,
        color = MmColors.surfaceElevated,
        border = BorderStroke(0.7.dp, MmColors.outline.copy(alpha = 0.40f)),
        elevation = 8.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = data.message,
                style = MmType.body,
                color = MmColors.textPrimary,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f).padding(vertical = 10.dp)
            )
            val action = data.actionLabel
            if (action != null) {
                Spacer(Modifier.width(MmSpacing.xs))
                MmTextButton(
                    text = action,
                    onClick = {
                        data.performAction()
                        data.dismiss()
                    }
                )
            }
        }
    }
}
