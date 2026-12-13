package com.moneymanager.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.domain.model.Institution
import com.moneymanager.app.domain.model.InstitutionCatalog
import com.moneymanager.app.domain.model.Money
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType

/** A field backed by the curated institution directory instead of a free-text bank field. */
@Composable
fun MmInstitutionPickerField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Choose an institution"
) {
    MmPickerField(
        label = label,
        value = value,
        onClick = onClick,
        modifier = modifier,
        placeholder = placeholder,
        leading = { MmBankLogo(value, Modifier.size(26.dp)) }
    )
}

/**
 * Searchable issuer sheet with real bundled logos. Banks, wallets, prepaid issuers and cards that
 * are in the directory are always choose-and-tap. "Others" is a permanent, explicit escape hatch
 * for an institution that is genuinely not listed; it opens a name field instead of filling the
 * form with free text by default.
 */
@Composable
fun MmInstitutionPickerSheet(
    title: String,
    institutions: List<Institution>,
    selectedName: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    allowCustom: Boolean = true
) {
    MmBottomSheet(title = title, onDismiss = onDismiss) {
        val queryState = rememberSaveable { mutableStateOf("") }
        val customNameState = rememberSaveable { mutableStateOf("") }
        val customModeState = rememberSaveable { mutableStateOf(false) }
        val value = queryState.value
        val filtered = remember(value, institutions) {
            val q = value.trim()
            if (q.isBlank()) institutions else institutions.filter {
                it.name.contains(q, ignoreCase = true) || it.aliases.any { alias -> alias.contains(q, ignoreCase = true) }
            }
        }
        val currentIsListed = remember(selectedName, institutions) {
            selectedName.isBlank() || institutions.any { it.matches(selectedName) }
        }

        MmSearchField(
            value = value,
            onValueChange = { queryState.value = it },
            hint = "Search by bank or issuer name",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(MmSpacing.sm))

        if (customModeState.value) {
            PickerSectionLabel("Other institution")
            MmTextField(
                value = customNameState.value,
                onValueChange = { customNameState.value = it },
                label = "Institution name",
                placeholder = "Enter the name exactly as you know it",
                supportingText = "Only use this when the institution is not listed above."
            )
            Spacer(Modifier.height(MmSpacing.md))
            MmPrimaryButton(
                text = "Use this name",
                onClick = {
                    val name = customNameState.value.trim()
                    if (name.isNotBlank()) {
                        onSelect(name)
                        onDismiss()
                    }
                },
                enabled = customNameState.value.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(MmSpacing.sm))
            PickerActionRow(onClick = { customModeState.value = false }) {
                Text(
                    "Back to directory",
                    style = MmType.body,
                    color = MmColors.textSecondary
                )
            }
        } else {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                if (value.isBlank() && !currentIsListed) {
                    item {
                        PickerSectionLabel("Current selection")
                        PickerActionRow(
                            selected = true,
                            onClick = { onSelect(selectedName); onDismiss() }
                        ) {
                            PickerRowContent(
                                name = selectedName,
                                subtitle = "Keep the name already on this account",
                                selected = true
                            )
                        }
                    }
                }

                val popular = if (value.isBlank()) filtered.filter { it.popular } else emptyList()
                if (popular.isNotEmpty()) {
                    item { PickerSectionLabel("Popular") }
                    items(popular, key = { "popular-${it.name}" }) { institution ->
                        InstitutionRow(institution, selectedName, onSelect, onDismiss)
                    }
                }

                val regular = if (value.isBlank()) filtered.filter { !it.popular } else filtered
                if (regular.isNotEmpty()) {
                    item {
                        PickerSectionLabel(if (value.isBlank()) "All institutions" else "Matching institutions")
                    }
                    items(regular, key = { "institution-${it.name}" }) { institution ->
                        InstitutionRow(institution, selectedName, onSelect, onDismiss)
                    }
                }

                if (regular.isEmpty() && popular.isEmpty() && !allowCustom) {
                    item {
                        Text(
                            "No institution matches \"$value\".",
                            style = MmType.caption,
                            color = MmColors.textSecondary,
                            modifier = Modifier.padding(vertical = MmSpacing.lg)
                        )
                    }
                }

                if (allowCustom) {
                    item {
                        PickerSectionLabel("Other")
                        PickerActionRow(
                            onClick = {
                                customNameState.value = value.trim()
                                customModeState.value = true
                            }
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = MmColors.accent)
                            Spacer(Modifier.width(MmSpacing.md))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Others",
                                    style = MmType.body.copy(fontWeight = FontWeight.SemiBold),
                                    color = MmColors.textPrimary
                                )
                                Text(
                                    if (value.isBlank()) "Use a bank or provider not listed above"
                                    else "Add \"${value.trim()}\" as written",
                                    style = MmType.caption,
                                    color = MmColors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InstitutionRow(
    institution: Institution,
    selectedName: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    PickerActionRow(
        selected = institution.matches(selectedName),
        onClick = { onSelect(institution.name); onDismiss() }
    ) {
        PickerRowContent(
            logoName = institution.name,
            name = institution.name,
            subtitle = InstitutionCatalog.kindLabel(institution),
            selected = institution.matches(selectedName)
        )
    }
}

/**
 * A picker option is a row, not a card. Nesting cards inside a sheet produced a stack of
 * floating plates that competed with the sheet itself; this keeps the sheet as the single
 * surface and lets selection colour and the check mark carry state.
 */
@Composable
private fun PickerActionRow(
    selected: Boolean = false,
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(mmSquircle(16.dp))
            .background(if (selected) MmColors.selection else Color.Transparent)
            .pressableClick(haptic = true, onClick = onClick)
            .padding(horizontal = MmSpacing.md, vertical = MmSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
private fun PickerRowContent(
    logoName: String? = null,
    name: String,
    subtitle: String,
    selected: Boolean,
    balance: Money? = null,
    hideAmounts: Boolean = false
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (logoName != null) {
            MmBankLogo(logoName, Modifier.size(40.dp))
            Spacer(Modifier.width(MmSpacing.md))
        }
        Column(Modifier.weight(1f)) {
            Text(
                name,
                style = MmType.body.copy(fontWeight = FontWeight.SemiBold),
                color = MmColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                style = MmType.caption,
                color = MmColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (balance != null) {
            Spacer(Modifier.width(MmSpacing.sm))
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.width(104.dp)
            ) {
                Text(
                    if (hideAmounts) "••••" else MoneyFormat.rupeesCompact(balance),
                    style = MmType.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = MmColors.textPrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Balance",
                    style = MmType.caption,
                    color = MmColors.textTertiary,
                    maxLines = 1
                )
            }
        }
        if (selected) {
            Spacer(Modifier.width(MmSpacing.sm))
            Icon(Icons.Filled.Check, contentDescription = "Selected", tint = MmColors.accent)
        }
    }
}

@Composable
private fun PickerSectionLabel(title: String) {
    Text(
        title,
        style = MmType.label,
        color = MmColors.textSecondary,
        modifier = Modifier.padding(top = MmSpacing.md, bottom = MmSpacing.xs)
    )
}

/** Human-readable bank + masked number used anywhere a user must distinguish accounts. */
fun accountPickerSubtitle(account: AccountEntity): String {
    val bank = account.institutionName.trim().ifBlank { "Bank account" }
    val reference = maskedAccountReference(account)
    return if (reference.isNullOrBlank()) bank else "$bank  ·  $reference"
}

/** Last four digits for a user-created account, with imported IDs as a safe fallback. */
fun maskedAccountReference(account: AccountEntity): String? = AccountNumberDisplay.forAccount(account)

/** Type followed by the institution and masked number, for generic account pickers. */
fun accountTypePickerSubtitle(account: AccountEntity): String {
    val type = account.accountType.name.replace('_', ' ').lowercase()
        .replaceFirstChar { it.uppercase() }
    return "$type  ·  ${accountPickerSubtitle(account)}"
}

@Composable
fun MmBankAccountPickerSheet(
    title: String,
    accounts: List<AccountEntity>,
    selectedAccountId: Long?,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit,
    standaloneLabel: String = "Continue without a bank account",
    allowCreateNew: Boolean = false,
    onCreateNew: () -> Unit = {},
    institutionFilter: String? = null,
    hideAmounts: Boolean = false
) {
    MmBottomSheet(
        title = title,
        subtitle = if (accounts.size > 7) "${accounts.size} accounts" else null,
        onDismiss = onDismiss
    ) {
        var query = rememberSaveable { mutableStateOf("") }
        val value = query.value
        val eligible = remember(value, accounts, institutionFilter, selectedAccountId) {
            val q = value.trim()
            accounts.filter { account ->
                val matchesBank = institutionFilter.isNullOrBlank() ||
                    InstitutionCatalog.sameFamily(account.institutionName, institutionFilter) ||
                    account.id == selectedAccountId
                val matchesQuery = q.isBlank() ||
                    account.nickname.contains(q, ignoreCase = true) ||
                    account.institutionName.contains(q, ignoreCase = true) ||
                    accountPickerSubtitle(account).contains(q, ignoreCase = true)
                matchesBank && matchesQuery
            }
        }

        if (accounts.size > 7) {
            MmSearchField(
                value = value,
                onValueChange = { query.value = it },
                hint = "Search by bank, name or last 4",
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(MmSpacing.sm))
        }

        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
            item {
                PickerActionRow(onClick = { onSelect(null); onDismiss() }) {
                    Icon(Icons.Filled.LinkOff, contentDescription = null, tint = MmColors.textSecondary)
                    Spacer(Modifier.width(MmSpacing.md))
                    Text(
                        standaloneLabel,
                        style = MmType.body,
                        color = MmColors.textPrimary
                    )
                }
            }

            if (allowCreateNew) {
                item {
                    PickerActionRow(onClick = { onCreateNew(); onDismiss() }) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = MmColors.accent)
                        Spacer(Modifier.width(MmSpacing.md))
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (institutionFilter.isNullOrBlank()) "Create a new bank account"
                                else "Create a new $institutionFilter account",
                                style = MmType.body.copy(fontWeight = FontWeight.SemiBold),
                                color = MmColors.textPrimary
                            )
                            Text(
                                "Added to this app only; no real bank connection is made",
                                style = MmType.caption,
                                color = MmColors.textSecondary
                            )
                        }
                    }
                }
            }

            if (eligible.isEmpty()) {
                item {
                    Text(
                        if (institutionFilter.isNullOrBlank()) "No bank accounts yet."
                        else "No $institutionFilter accounts yet.",
                        style = MmType.caption,
                        color = MmColors.textSecondary,
                        modifier = Modifier.padding(vertical = MmSpacing.lg)
                    )
                }
            } else {
                item { PickerSectionLabel("Existing bank accounts") }
                items(eligible, key = { it.id }) { account ->
                    PickerActionRow(
                        selected = account.id == selectedAccountId,
                        onClick = { onSelect(account.id); onDismiss() }
                    ) {
                        PickerRowContent(
                            logoName = account.institutionName.ifBlank { account.nickname },
                            name = account.nickname.ifBlank { account.institutionName },
                            subtitle = accountPickerSubtitle(account),
                            selected = account.id == selectedAccountId,
                            balance = Money(account.currentBalanceMinorUnits),
                            hideAmounts = hideAmounts
                        )
                    }
                }
            }
        }
    }
}

/**
 * Generic account sheet for transfers and transaction editing. Every row keeps the bundled
 * institution artwork next to the account name and the type/institution/masked-number subtitle.
 */
@Composable
fun MmAccountPickerSheet(
    title: String,
    accounts: List<AccountEntity>,
    selectedAccountId: Long?,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit,
    searchHint: String = "Search accounts",
    hideAmounts: Boolean = false
) {
    MmBottomSheet(
        title = title,
        subtitle = if (accounts.size > 7) "${accounts.size} accounts" else null,
        onDismiss = onDismiss
    ) {
        val queryState = rememberSaveable { mutableStateOf("") }
        val query = queryState.value
        val filtered = remember(query, accounts, hideAmounts) {
            val q = query.trim()
            if (q.isBlank()) accounts else accounts.filter { account ->
                buildList {
                    add(account.nickname)
                    add(account.institutionName)
                    add(accountTypePickerSubtitle(account))
                    if (!hideAmounts) {
                        add(MoneyFormat.rupeesCompact(Money(account.currentBalanceMinorUnits)))
                    }
                }.any { it.contains(q, ignoreCase = true) }
            }
        }
        if (accounts.size > 7) {
            MmSearchField(
                value = query,
                onValueChange = { queryState.value = it },
                hint = searchHint,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(MmSpacing.sm))
        }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
            if (filtered.isEmpty()) {
                item {
                    Text(
                        "No account matches \"$query\".",
                        style = MmType.caption,
                        color = MmColors.textSecondary,
                        modifier = Modifier.padding(vertical = MmSpacing.lg)
                    )
                }
            } else {
                items(filtered, key = { it.id }) { account ->
                    PickerActionRow(
                        selected = account.id == selectedAccountId,
                        onClick = { onSelect(account.id); onDismiss() }
                    ) {
                        PickerRowContent(
                            logoName = account.institutionName.ifBlank { account.nickname },
                            name = account.nickname.ifBlank { account.institutionName },
                            subtitle = accountTypePickerSubtitle(account),
                            selected = account.id == selectedAccountId,
                            balance = Money(account.currentBalanceMinorUnits),
                            hideAmounts = hideAmounts
                        )
                    }
                }
            }
        }
    }
}

/** Field value that includes the bank name, masked number and available balance when known. */
fun bankAccountPickerValue(account: AccountEntity?, hideAmounts: Boolean = false): String {
    if (account == null) return ""
    val balance = if (hideAmounts) {
        "••••"
    } else {
        MoneyFormat.rupeesCompact(Money(account.currentBalanceMinorUnits))
    }
    return "${account.nickname.ifBlank { "Bank account" }}  ·  ${accountPickerSubtitle(account)}" +
        "  ·  $balance"
}
