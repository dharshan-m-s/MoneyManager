package com.moneymanager.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.moneymanager.app.ui.theme.MmColors

/** One UI 9 FAB shape: rounded square with generous, confident rounding. */
private val MmFabShape = mmSquircle(18.dp)

/**
 * The app's primary floating action. A continuous-corner emerald-teal surface with a soft glow
 * and the same press scale as other touch controls, distinct from the neutral primary buttons.
 */
@Composable
fun MmFab(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    containerColor: Color = MmColors.addOrbFill,
    contentColor: Color = MmColors.onAddOrb,
    size: Dp = 56.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val corner = size * 0.36f
    Box(
        modifier = modifier
            .pressScale(interactionSource)
            .size(size)
            .background(containerColor, MmFabShape)
            .mmGlassHighlight(cornerRadius = corner)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = contentColor)
    }
}

/**
 * A soft light under the FAB. It makes the primary action read as the brightest object on the
 * screen without adding a second accent colour or a heavy shadow.
 */
@Composable
private fun MmFabGlow(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(88.dp)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        MmColors.addOrbFill.copy(alpha = 0.22f),
                        Color.Transparent
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) { content() }
}

/**
 * FAB for the Cash screen. Opens the Add Transaction screen with the cash entry point.
 * The icon sits on the fixed emerald-teal fill, so [MmColors.onAddOrb] keeps it legible in both themes.
 */
@Composable
fun CashFab(
    onAddCashTransaction: () -> Unit,
    modifier: Modifier = Modifier
) {
    MmFabGlow {
        MmFab(
            onClick = onAddCashTransaction,
            icon = Icons.Filled.Add,
            contentDescription = "Add cash transaction",
            modifier = modifier
        )
    }
}

/**
 * FAB for the Bills & EMIs screen. Unlike the income/expense "+" FABs on the dashboard and
 * cash screens, the reference MoneyView app gives the Bills screen its OWN bottom button that
 * adds a bill/biller - pressing it opens the "Bill & EMI Type" picker before the biller form.
 */
@Composable
fun AddBillerFab(
    onAddBiller: () -> Unit,
    modifier: Modifier = Modifier
) {
    MmFabGlow {
        MmFab(
            onClick = onAddBiller,
            icon = Icons.Filled.Add,
            contentDescription = "Add bill",
            modifier = modifier
        )
    }
}

/**
 * FAB for Accounts screens - opens bank selection.
 */
@Composable
fun AccountsFab(
    onAddAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    MmFabGlow {
        MmFab(
            onClick = onAddAccount,
            icon = Icons.Filled.Add,
            contentDescription = "Add account",
            modifier = modifier
        )
    }
}
