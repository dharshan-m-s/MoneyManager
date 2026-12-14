package com.moneymanager.app.ui.modern.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.moneymanager.app.ui.components.MmMenuPanel
import com.moneymanager.app.ui.components.MmMenuTile
import com.moneymanager.app.ui.components.mmMenuColors
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmType
import com.moneymanager.app.ui.navigation.Destination

private val moreDestinations = listOf(
    Destination.Bills,
    Destination.Cash,
    Destination.Income,
    Destination.Categories,
    Destination.Reimbursements,
    Destination.Settings
)

internal data class AddAction(
    val label: String,
    val icon: ImageVector,
    val tint: Color
)

/**
 * Add uses the same compact launcher as More: a two-column grid of one glyph and one
 * short label per tile, on the shared frosted menu material.
 */
@Composable
internal fun ModernAddActionSurface(
    actions: List<AddAction>,
    modifier: Modifier = Modifier,
    title: String = "Add",
    subtitle: String = "Record money in seconds",
    onSelect: (Int) -> Unit
) {
    val colors = mmMenuColors()
    // Wider, comfortable launcher (not cramped). Primary actions get prominence; Transfer is
    // a deliberate full-width utility row.
    MmMenuPanel(modifier = modifier.widthIn(max = 360.dp), width = null, colors = colors) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MmType.sectionTitle, color = colors.label)
                Text(subtitle, style = MmType.caption, color = colors.secondaryLabel)
            }
            // Primary: Expense / Income (prominent)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                actions.take(2).forEachIndexed { index, action ->
                    MmMenuTile(
                        label = action.label,
                        icon = action.icon,
                        tint = action.tint,
                        onClick = { onSelect(index) },
                        modifier = Modifier.weight(1f),
                        prominent = true,
                        subtitle = if (index == 0) "Money out" else "Money in",
                        colors = colors
                    )
                }
            }
            // Secondary: cash variants
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                actions.drop(2).take(2).forEachIndexed { i, action ->
                    val index = i + 2
                    MmMenuTile(
                        label = action.label,
                        icon = action.icon,
                        tint = action.tint,
                        onClick = { onSelect(index) },
                        modifier = Modifier.weight(1f),
                        colors = colors
                    )
                }
            }
            // Utility: transfer is a distinct action, full width for clarity.
            actions.getOrNull(4)?.let { transfer ->
                MmMenuTile(
                    label = transfer.label,
                    icon = transfer.icon,
                    tint = transfer.tint,
                    onClick = { onSelect(4) },
                    modifier = Modifier.fillMaxWidth(),
                    subtitle = "Between your accounts",
                    colors = colors
                )
            }
        }
    }
}

/**
 * The More menu belongs to the navigation side of the app: a compact grid of destinations
 * that are not first-class dock tabs. Different geometry and a different header from Add,
 * but the same frosted material, pressed fill and haptics.
 */
@Composable
internal fun ModernMorePopover(
    currentRoute: String,
    modifier: Modifier = Modifier,
    onSelect: (Destination) -> Unit
) {
    val colors = mmMenuColors()
    MmMenuPanel(modifier = modifier.widthIn(max = 340.dp), width = null, colors = colors) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("More", style = MmType.sectionTitle, color = colors.label)
                Text(
                    "Tools, planning and settings",
                    style = MmType.caption,
                    color = colors.secondaryLabel
                )
            }
            moreDestinations.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { destination ->
                        MmMenuTile(
                            label = destination.label,
                            icon = destination.icon,
                            tint = tintFor(destination),
                            onClick = { onSelect(destination) },
                            modifier = Modifier.weight(1f),
                            selected = destination.route == currentRoute,
                            colors = colors
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun tintFor(destination: Destination): Color = when (destination) {
    Destination.Bills -> MmColors.warning
    Destination.Cash -> MmColors.brand
    Destination.SpendSummary -> MmColors.transfer
    Destination.Categories -> MmColors.categoryPalette[6]
    Destination.Reimbursements -> MmColors.categoryPalette[7]
    Destination.Settings -> MmColors.textSecondary
    else -> MmColors.brand
}
