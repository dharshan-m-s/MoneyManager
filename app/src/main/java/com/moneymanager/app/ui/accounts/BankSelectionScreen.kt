package com.moneymanager.app.ui.accounts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.moneymanager.app.ui.components.MmCard
import com.moneymanager.app.ui.components.MmEmptyState
import com.moneymanager.app.ui.components.MmIconBadge
import com.moneymanager.app.ui.components.MmSearchField
import com.moneymanager.app.ui.components.MoneyManagerTopBar
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType
import com.moneymanager.app.ui.components.revealOnAppear
import androidx.compose.foundation.lazy.itemsIndexed
import com.moneymanager.app.domain.model.InstitutionCatalog

data class BankInfo(val name: String, val iconRes: String = "")

private val POPULAR_BANKS = InstitutionCatalog.popularBanks.map { BankInfo(it.name) }

private val OTHER_BANKS = InstitutionCatalog.banks
    .filterNot { it.popular }
    .map { BankInfo(it.name) }

@Composable
fun BankSelectionScreen(
    onBack: () -> Unit,
    onBankSelected: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }

    val filteredPopular = remember(query) {
        POPULAR_BANKS.filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }
    }
    val filteredOther = remember(query) {
        OTHER_BANKS.filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }
    }

    Column(Modifier.fillMaxSize().background(MmColors.background)) {
        MoneyManagerTopBar(
            title = "Select bank",
            subtitle = "Choose the bank this account belongs to",
            onBack = onBack
        )

        Column(Modifier.padding(horizontal = MmSpacing.lg, vertical = MmSpacing.md)) {
            MmSearchField(
                value = query,
                onValueChange = { query = it },
                hint = "Search for a bank"
            )
        }

        if (filteredPopular.isEmpty() && filteredOther.isEmpty()) {
            MmEmptyState(
                icon = Icons.Filled.Search,
                title = "No bank matches \"$query\"",
                message = "Try a shorter name, or add the account without a bank match.",
                actionLabel = "Clear search",
                onAction = { query = "" }
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = MmSpacing.xxl)) {
                if (filteredPopular.isNotEmpty()) {
                    item(key = "popular-header") {
                        BankSectionHeader("Popular banks")
                    }
                    itemsIndexed(filteredPopular, key = { _, bank -> "p-${bank.name}" }) { index, bank ->
                        BankRow(
                            bank = bank,
                            onClick = { onBankSelected(bank.name) },
                            modifier = Modifier.revealOnAppear(index = index)
                        )
                    }
                }
                if (filteredOther.isNotEmpty()) {
                    item(key = "other-header") {
                        BankSectionHeader("Other banks")
                    }
                    itemsIndexed(filteredOther, key = { _, bank -> "o-${bank.name}" }) { index, bank ->
                        BankRow(
                            bank = bank,
                            onClick = { onBankSelected(bank.name) },
                            modifier = Modifier.revealOnAppear(index = index)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BankSectionHeader(title: String) {
    Text(
        title,
        style = MmType.label,
        color = MmColors.textSecondary,
        modifier = Modifier.padding(
            start = MmSpacing.screen,
            end = MmSpacing.screen,
            top = MmSpacing.lg,
            bottom = MmSpacing.sm
        )
    )
}

@Composable
private fun BankRow(bank: BankInfo, onClick: () -> Unit, modifier: Modifier = Modifier) {
    MmCard(
        modifier = modifier.padding(horizontal = MmSpacing.lg, vertical = MmSpacing.xs),
        onClick = onClick,
        contentPadding = PaddingValues(MmSpacing.md)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MmSpacing.md)
        ) {
            MmIconBadge(icon = Icons.Filled.AccountBalance, tint = MmColors.accent, size = 40.dp)
            Text(bank.name, style = MmType.body, color = MmColors.textPrimary, modifier = Modifier.weight(1f))
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MmColors.textTertiary)
        }
    }
}
