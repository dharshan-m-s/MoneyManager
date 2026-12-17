package com.moneymanager.app.ui.modern.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.SyncAlt
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moneymanager.app.ui.components.MmLauncherGridTile
import com.moneymanager.app.ui.components.MmMenuPanel
import com.moneymanager.app.ui.components.mmMenuColors
import com.moneymanager.app.ui.navigation.Destination
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmType

internal data class AddAction(
    val label: String,
    val icon: ImageVector,
    val tint: Color
)

/**
 * Add popup: deliberate 2-column grid.
 * Row 1: Expense / Income (primary emphasis)
 * Row 2: Cash expense / Cash income (same geometry, quieter)
 * Row 3: Transfer (full-width utility)
 *
 * Action indices are preserved exactly: 0 expense, 1 income, 2 cash expense, 3 cash income, 4 transfer.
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
    MmMenuPanel(modifier = modifier.widthIn(max = 360.dp), width = null, colors = colors) {
        Column(
            modifier = Modifier
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                Text(title, style = MmType.sectionTitle, color = colors.label)
                Text(
                    subtitle,
                    style = MmType.caption,
                    color = colors.secondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MmLauncherGridTile(
                    label = actions.getOrNull(0)?.label ?: "Expense",
                    hint = "From account",
                    icon = actions.getOrNull(0)?.icon ?: Icons.AutoMirrored.Filled.TrendingDown,
                    tint = actions.getOrNull(0)?.tint ?: MmColors.expense,
                    onClick = { onSelect(0) },
                    modifier = Modifier.weight(1f),
                    prominent = true,
                    colors = colors
                )
                MmLauncherGridTile(
                    label = actions.getOrNull(1)?.label ?: "Income",
                    hint = "To account",
                    icon = actions.getOrNull(1)?.icon ?: Icons.AutoMirrored.Filled.TrendingUp,
                    tint = actions.getOrNull(1)?.tint ?: MmColors.income,
                    onClick = { onSelect(1) },
                    modifier = Modifier.weight(1f),
                    prominent = true,
                    colors = colors
                )
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(2, 3).forEach { index ->
                    val action = actions.getOrNull(index)
                    MmLauncherGridTile(
                        label = action?.label ?: if (index == 2) "Cash expense" else "Cash income",
                        hint = "Cash wallet",
                        icon = action?.icon ?: if (index == 2) Icons.AutoMirrored.Filled.TrendingDown else Icons.AutoMirrored.Filled.TrendingUp,
                        tint = action?.tint ?: if (index == 2) MmColors.expense else MmColors.income,
                        onClick = { onSelect(index) },
                        modifier = Modifier.weight(1f),
                        prominent = false,
                        colors = colors
                    )
                }
            }

            val transfer = actions.getOrNull(4)
            MmLauncherGridTile(
                label = transfer?.label ?: "Transfer",
                hint = "Move between your accounts",
                icon = transfer?.icon ?: Icons.Filled.SyncAlt,
                tint = transfer?.tint ?: MmColors.transfer,
                onClick = { onSelect(4) },
                modifier = Modifier.fillMaxWidth(),
                prominent = false,
                horizontal = true,
                colors = colors
            )
        }
    }
}

private data class MoreNavItem(
    val destination: Destination,
    val label: String,
    val hint: String,
    val tint: Color
)

/**
 * More popup: balanced 2-column, 3-row navigation grid.
 * Preserves existing destinations/callbacks; selected destination is clearly marked.
 */
@Composable
internal fun ModernMorePopover(
    currentRoute: String,
    modifier: Modifier = Modifier,
    onSelect: (Destination) -> Unit
) {
    val colors = mmMenuColors()
    val items = listOf(
        MoreNavItem(Destination.Bills, "Bills & EMIs", "Recurring payments", MmColors.warning),
        MoreNavItem(Destination.Categories, "Categories", "Organize spending", MmColors.categoryPalette[6]),
        MoreNavItem(Destination.Cash, "Cash", "Cash ledger", MmColors.brand),
        MoreNavItem(Destination.Income, "Income", "Money in", MmColors.income),
        MoreNavItem(Destination.Reimbursements, "Reimbursements", "Money owed", MmColors.categoryPalette[7]),
        MoreNavItem(Destination.Settings, "Settings", "App preferences", MmColors.textSecondary)
    )

    MmMenuPanel(modifier = modifier.widthIn(max = 360.dp), width = null, colors = colors) {
        Column(
            modifier = Modifier
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                Text("More", style = MmType.sectionTitle, color = colors.label)
                Text(
                    "Tools and preferences",
                    style = MmType.caption,
                    color = colors.secondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            items.chunked(2).forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach { item ->
                        MmLauncherGridTile(
                            label = item.label,
                            hint = item.hint,
                            icon = item.destination.icon,
                            tint = item.tint,
                            onClick = { onSelect(item.destination) },
                            modifier = Modifier.weight(1f),
                            selected = item.destination.route == currentRoute,
                            prominent = false,
                            horizontal = false,
                            colors = colors
                        )
                    }
                    if (rowItems.size == 1) {
                        androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
