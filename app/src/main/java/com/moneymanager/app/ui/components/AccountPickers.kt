package com.moneymanager.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.domain.model.AccountTypeMetadataCodec
import com.moneymanager.app.domain.model.Institution
import com.moneymanager.app.domain.model.InstitutionCatalog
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
 * Searchable issuer sheet with real bundled logos. Custom entry is available only as an explicit
 * last resort; common banks such as SBI are always selected from the directory.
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
        var query = rememberSaveable { mutableStateOf("") }
        val value = query.value
        val filtered = remember(value, institutions) {
            val q = value.trim()
            if (q.isBlank()) institutions else institutions.filter {
                it.name.contains(q, ignoreCase = true) || it.aliases.any { alias -> alias.contains(q, ignoreCase = true) }
            }
        }
        val exactMatch = remember(value, institutions) {
            val q = value.trim()
            q.isNotBlank() && institutions.any { it.matches(q) }
        }
        val currentIsListed = remember(selectedName, institutions) {
            selectedName.isBlank() || institutions.any { it.matches(selectedName) }
        }

        MmSearchField(
            value = value,
            onValueChange = { query.value = it },
            hint = "Search by bank or issuer name",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(MmSpacing.sm))

        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
            if (value.isBlank() && !currentIsListed) {
                item {
                    PickerSectionLabel("Current selection")
                    MmCard(
                        modifier = Modifier.fillMaxWidth().padding(vertical = MmSpacing.xs),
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

            if (allowCustom && value.isNotBlank() && !exactMatch) {
                item {
                    PickerSectionLabel("Not in the directory")
                    MmCard(
                        modifier = Modifier.fillMaxWidth().padding(vertical = MmSpacing.xs),
                        onClick = { onSelect(value.trim()); onDismiss() }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = MmColors.accent)
                            Spacer(Modifier.width(MmSpacing.md))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Use \"${value.trim()}\"",
                                    style = MmType.body.copy(fontWeight = FontWeight.SemiBold),
                                    color = MmColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "Only choose this when the institution is not listed above",
                                    style = MmType.caption,
                                    color = MmColors.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty() && (!allowCustom || value.isBlank())) {
                item {
                    Text(
                        "No institution matches \"$value\".",
                        style = MmType.caption,
                        color = MmColors.textSecondary,
                        modifier = Modifier.padding(vertical = MmSpacing.lg)
                    )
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
    MmCard(
        modifier = Modifier.fillMaxWidth().padding(vertical = MmSpacing.xs),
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

@Composable
private fun PickerRowContent(
    logoName: String? = null,
    name: String,
    subtitle: String,
    selected: Boolean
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
            Text(subtitle, style = MmType.caption, color = MmColors.textSecondary)
        }
        if (selected) {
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

/** Last four digits for a user-created bank account, with imported IDs as a safe fallback. */
fun maskedAccountReference(account: AccountEntity): String? {
    val stored = AccountTypeMetadataCodec.decode(account.metadataJson).accountNumberLast4
        .filter(Char::isDigit)
        .takeLast(4)
        .takeIf { it.length == 4 }
    return stored?.let { "•••• $it" } ?: maskedCardNumberFromSourceId(account.sourceAccountId)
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
    institutionFilter: String? = null
) {
    MmBottomSheet(title = title, onDismiss = onDismiss) {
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

        MmSearchField(
            value = value,
            onValueChange = { query.value = it },
            hint = "Search by bank, name or last 4",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(MmSpacing.sm))

        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
            item {
                MmCard(
                    modifier = Modifier.fillMaxWidth().padding(vertical = MmSpacing.xs),
                    onClick = { onSelect(null); onDismiss() }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LinkOff, contentDescription = null, tint = MmColors.textSecondary)
                        Spacer(Modifier.width(MmSpacing.md))
                        Text(
                            standaloneLabel,
                            style = MmType.body,
                            color = MmColors.textPrimary
                        )
                    }
                }
            }

            if (allowCreateNew) {
                item {
                    MmCard(
                        modifier = Modifier.fillMaxWidth().padding(vertical = MmSpacing.xs),
                        onClick = { onCreateNew(); onDismiss() }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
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
                    MmCard(
                        modifier = Modifier.fillMaxWidth().padding(vertical = MmSpacing.xs),
                        onClick = { onSelect(account.id); onDismiss() }
                    ) {
                        PickerRowContent(
                            logoName = account.institutionName.ifBlank { account.nickname },
                            name = account.nickname.ifBlank { account.institutionName },
                            subtitle = accountPickerSubtitle(account),
                            selected = account.id == selectedAccountId
                        )
                    }
                }
            }
        }
    }
}

/** Field value that always includes the bank name and masked number when both are known. */
fun bankAccountPickerValue(account: AccountEntity?): String =
    if (account == null) "" else "${account.nickname.ifBlank { "Bank account" }}  ·  ${accountPickerSubtitle(account)}"
