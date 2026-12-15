package com.moneymanager.app.ui.modern.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moneymanager.app.ui.components.MmLauncherCompactAction
import com.moneymanager.app.ui.components.MmLauncherNavRow
import com.moneymanager.app.ui.components.MmLauncherPrimaryAction
import com.moneymanager.app.ui.components.MmMenuPanel
import com.moneymanager.app.ui.components.MmMenuSectionLabel
import com.moneymanager.app.ui.components.MmMenuSeparator
import com.moneymanager.app.ui.components.mmMenuColors
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmType
import com.moneymanager.app.ui.navigation.Destination

private data class MoreGroup(val caption: String, val destinations: List<Destination>)

/**
 * More is a navigation surface, so destinations are grouped by what they do rather than packed
 * into a uniform tile grid. Section captions give the six secondary screens a map, while each
 * row keeps a full-width, unambiguous touch target.
 */
private val moreGroups = listOf(
    MoreGroup("Plan", listOf(Destination.Bills, Destination.Categories)),
    MoreGroup("Track", listOf(Destination.Cash, Destination.Income, Destination.Reimbursements)),
    MoreGroup("Preferences", listOf(Destination.Settings))
)

private fun moreHint(destination: Destination): String = when (destination) {
    Destination.Bills -> "Recurring payments"
    Destination.Categories -> "Organise and search"
    Destination.Cash -> "Everyday cash ledger"
    Destination.Income -> "Money coming in"
    Destination.Reimbursements -> "Money owed to you"
    Destination.Settings -> "Appearance and backups"
    else -> ""
}

internal data class AddAction(
    val label: String,
    val icon: ImageVector,
    val tint: Color
)

/**
 * Add is a task surface rather than a launcher grid: one dominant pair for the two primary
 * directions, a quiet pair for cash, and a clearly separated transfer utility. The hierarchy is
 * carried by composition and copy, not by making every tile larger.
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
    MmMenuPanel(modifier = modifier.widthIn(max = 380.dp), width = null, colors = colors) {
        Column(
            modifier = Modifier
                .heightIn(max = 440.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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

            MmLauncherPrimaryAction(
                label = actions.getOrNull(0)?.label ?: "Expense",
                hint = "Money out of an account",
                icon = actions.getOrNull(0)?.icon ?: Icons.AutoMirrored.Filled.TrendingDown,
                tint = actions.getOrNull(0)?.tint ?: MmColors.expense,
                onClick = { onSelect(0) },
                colors = colors
            )
            MmLauncherPrimaryAction(
                label = actions.getOrNull(1)?.label ?: "Income",
                hint = "Money into an account",
                icon = actions.getOrNull(1)?.icon ?: Icons.AutoMirrored.Filled.TrendingUp,
                tint = actions.getOrNull(1)?.tint ?: MmColors.income,
                onClick = { onSelect(1) },
                colors = colors
            )

            MmMenuSeparator(colors = colors)
            MmMenuSectionLabel("Cash quick entry", colors = colors)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(2, 3).forEach { index ->
                    actions.getOrNull(index)?.let { action ->
                        MmLauncherCompactAction(
                            label = action.label,
                            icon = action.icon,
                            tint = action.tint,
                            onClick = { onSelect(index) },
                            modifier = Modifier.weight(1f),
                            colors = colors
                        )
                    }
                }
            }

            MmMenuSeparator(colors = colors)
            actions.getOrNull(4)?.let { transfer ->
                MmLauncherNavRow(
                    label = transfer.label,
                    hint = "Between your accounts",
                    icon = transfer.icon,
                    tint = transfer.tint,
                    onClick = { onSelect(4) },
                    colors = colors
                )
            }
        }
    }
}

/**
 * The More menu shares the Add launcher's frosted material, press feedback and anchored motion,
 * but reads as a grouped navigation list with the open section marked.
 */
@Composable
internal fun ModernMorePopover(
    currentRoute: String,
    modifier: Modifier = Modifier,
    onSelect: (Destination) -> Unit
) {
    val colors = mmMenuColors()
    MmMenuPanel(modifier = modifier.widthIn(max = 360.dp), width = null, colors = colors) {
        Column(
            modifier = Modifier
                .heightIn(max = 440.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                Text("More", style = MmType.sectionTitle, color = colors.label)
                Text(
                    "Tools, planning and settings",
                    style = MmType.caption,
                    color = colors.secondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            moreGroups.forEachIndexed { groupIndex, group ->
                if (groupIndex > 0) MmMenuSeparator(colors = colors)
                MmMenuSectionLabel(group.caption, colors = colors)
                group.destinations.forEach { destination ->
                    MmLauncherNavRow(
                        label = destination.label,
                        hint = moreHint(destination),
                        icon = destination.icon,
                        tint = tintFor(destination),
                        onClick = { onSelect(destination) },
                        selected = destination.route == currentRoute,
                        colors = colors
                    )
                }
            }
        }
    }
}

@Composable
private fun tintFor(destination: Destination): Color = when (destination) {
    Destination.Bills -> MmColors.warning
    Destination.Cash -> MmColors.brand
    Destination.Income -> MmColors.income
    Destination.Categories -> MmColors.categoryPalette[6]
    Destination.Reimbursements -> MmColors.categoryPalette[7]
    Destination.Settings -> MmColors.textSecondary
    else -> MmColors.brand
}
