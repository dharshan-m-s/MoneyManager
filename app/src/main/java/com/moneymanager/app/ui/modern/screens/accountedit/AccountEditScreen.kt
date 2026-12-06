package com.moneymanager.app.ui.modern.screens.accountedit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Icon
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.domain.model.AccountTypeCatalog
import com.moneymanager.app.domain.model.AccountTypeFormSpec
import com.moneymanager.app.domain.model.BusinessPersonal
import com.moneymanager.app.domain.model.InstitutionCatalog
import com.moneymanager.app.ui.components.MmAmountField
import com.moneymanager.app.ui.components.MmBankAccountPickerSheet
import com.moneymanager.app.ui.components.MmCard
import com.moneymanager.app.ui.components.MmBankLogo
import com.moneymanager.app.ui.components.MmInstitutionPickerField
import com.moneymanager.app.ui.components.MmInstitutionPickerSheet
import com.moneymanager.app.ui.components.MmPickerField
import com.moneymanager.app.ui.components.MmPickerSheet
import com.moneymanager.app.ui.components.MmOption
import com.moneymanager.app.ui.components.MmWalletCard
import com.moneymanager.app.ui.components.bankAccountPickerValue
import com.moneymanager.app.ui.components.AccountNumberDisplay
import com.moneymanager.app.ui.components.rememberHideAmounts
import com.moneymanager.app.ui.components.MmSegmentedControl
import com.moneymanager.app.ui.components.MmSwitchRow
import com.moneymanager.app.ui.components.MmTextField
import com.moneymanager.app.ui.components.MmTopBarAction
import com.moneymanager.app.ui.components.MoneyManagerTopBar
import com.moneymanager.app.ui.components.overlayWithoutLayoutSpace
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType
import com.moneymanager.app.ui.components.MmPrimaryButton
import com.moneymanager.app.ui.components.revealOnAppear
import com.moneymanager.app.ui.accountedit.AccountEditViewModel

@Composable
fun AccountEditScreen(
    accountId: Long,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onDeleted: () -> Unit = onBack,
    onCreditCard: (Long) -> Unit = {},
    viewModel: AccountEditViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val hideAmounts = rememberHideAmounts()
    LaunchedEffect(accountId) { viewModel.load(accountId); viewModel.checkDelete() }
    LaunchedEffect(state.saved) {
        if (state.saved) {
            // A converted account becomes a credit card: hand it to the card form so billing
            // cycle, limit and statement fields can be supplied next.
            if (state.accountType == AccountType.CREDIT_CARD) onCreditCard(accountId) else onSaved()
        }
    }
    LaunchedEffect(state.deleted) { if (state.deleted) onDeleted() }
    LaunchedEffect(state.accountId, state.originalAccountType) {
        // Credit cards own billing/limit fields; the generic editor must never edit them. Use
        // the PERSISTED type here so picking "Credit card" as a new type does not redirect
        // before the user has saved the migration.
        if (state.accountId == accountId && state.originalAccountType == AccountType.CREDIT_CARD) {
            onCreditCard(accountId)
        }
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var institutionSheetOpen by remember { mutableStateOf(false) }
    var bankSheetOpen by remember { mutableStateOf(false) }
    var typeSheetOpen by remember { mutableStateOf(false) }
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val headerInset = with(LocalDensity.current) {
        if (headerHeightPx > 0) headerHeightPx.toDp() else 100.dp
    }

    val supportsManualBalance = AccountTypeCatalog.supportsManualBalance(state.accountType)
    val linkedBankId = if (state.accountType == AccountType.DEBIT_CARD) {
        state.parentBankId
    } else {
        state.fundingBankId
    }
    val selectedBank = state.bankOptions.firstOrNull { it.id == linkedBankId }
    val cardMaskedNumber = AccountNumberDisplay.masked(state.metadata.cardLast4)
        ?: AccountNumberDisplay.masked(state.sourceAccountId)

    Box(Modifier.fillMaxSize().background(MmColors.background)) {
        MoneyManagerTopBar(
            title = "Edit account",
            onBack = onBack,
            glassChrome = false,
            actions = {
                MmTopBarAction(
                    icon = Icons.Filled.Check,
                    contentDescription = "Save account",
                    onClick = viewModel::save
                )
            },
            modifier = Modifier.fillMaxWidth().zIndex(3f).overlayWithoutLayoutSpace()
                .onSizeChanged { headerHeightPx = it.height }
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(top = headerInset)
                .padding(horizontal = MmSpacing.screen)
                .padding(bottom = MmSpacing.xxl)
                .revealOnAppear(),
            verticalArrangement = Arrangement.spacedBy(MmSpacing.lg)
        ) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(MmColors.accent.copy(alpha = 0.18f), MmColors.surfaceElevated, MmColors.surface)))
                    .border(1.dp, MmColors.accent.copy(alpha = 0.22f), RoundedCornerShape(26.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("ACCOUNT PROFILE", style = MmType.caption.copy(fontSize = 9.sp, letterSpacing = 1.2.sp), color = MmColors.accent, fontWeight = FontWeight.Bold)
                Text(state.nickname.ifBlank { state.institutionName.ifBlank { "Your account" } }, style = MmType.sectionTitle, color = MmColors.textPrimary)
                Text("Personalise how this account appears throughout your ledger", style = MmType.caption, color = MmColors.textSecondary)
            }
            MmCard {
                if (AccountTypeCatalog.info(state.accountType).isCard) {
                    val cardTypeLabel = when (state.accountType) {
                        AccountType.CREDIT_CARD -> "Credit"
                        AccountType.DEBIT_CARD -> "Debit"
                        AccountType.PREPAID_CARD -> "Prepaid"
                        else -> "Card"
                    }
                    MmWalletCard(
                        issuer = state.institutionName,
                        title = state.nickname.ifBlank { state.institutionName },
                        typeLabel = cardTypeLabel,
                        maskedNumber = cardMaskedNumber,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MmBankLogo(state.institutionName, Modifier.size(48.dp))
                        Spacer(Modifier.width(MmSpacing.md))
                        Column {
                            Text(state.institutionName.ifBlank { "Institution" }, style = MmType.body, color = MmColors.textPrimary)
                            Text(AccountTypeCatalog.label(state.accountType), style = MmType.caption, color = MmColors.textSecondary)
                        }
                    }
                }
                Spacer(Modifier.height(MmSpacing.md))
                Text("Account details", style = MmType.label, color = MmColors.textSecondary)
                Spacer(Modifier.height(MmSpacing.md))
                MmTextField(
                    value = state.nickname,
                    onValueChange = viewModel::nickname,
                    label = "Account name",
                    placeholder = "Shown across the app"
                )
                if (AccountTypeFormSpec.showInstitution(state.accountType)) {
                    Spacer(Modifier.height(MmSpacing.md))
                    val institutionLabel = AccountTypeFormSpec.institutionLabel(state.accountType)
                    MmInstitutionPickerField(
                        label = if (AccountTypeFormSpec.institutionRequired(state.accountType)) {
                            institutionLabel
                        } else {
                            "$institutionLabel (optional)"
                        },
                        value = state.institutionName,
                        onClick = { institutionSheetOpen = true },
                        placeholder = "Choose ${institutionLabel.lowercase()}"
                    )
                    Spacer(Modifier.height(MmSpacing.md))
                }
                // Cards expose their last four once, in the type-specific details section below.
                // The internal source id is fixed at creation for import mapping and is not a PIN.
                if (!AccountTypeCatalog.info(state.accountType).isCard) {
                    MmTextField(
                        value = state.sourceAccountId,
                        onValueChange = viewModel::sourceAccountId,
                        label = "Account ID",
                        supportingText = "Fixed at creation to keep imported history mapped correctly.",
                        enabled = false
                    )
                }
            }

            if (state.archived) {
                MmCard(backgroundColor = MmColors.surfaceContainer) {
                    Text("Archived account", style = MmType.label, color = MmColors.accent)
                    Spacer(Modifier.height(MmSpacing.sm))
                    Text(
                        "This account is hidden from totals and pickers. Restore it explicitly before editing its status.",
                        style = MmType.caption,
                        color = MmColors.textSecondary
                    )
                    Spacer(Modifier.height(MmSpacing.md))
                    MmPrimaryButton(
                        text = "Restore archived account",
                        onClick = viewModel::restore,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (state.accountType == AccountType.DEBIT_CARD || state.accountType == AccountType.PREPAID_CARD) {
                val isDebit = state.accountType == AccountType.DEBIT_CARD
                MmCard {
                    Text(
                        if (isDebit) "Bank link" else "Linked bank account (optional)",
                        style = MmType.label,
                        color = MmColors.textSecondary
                    )
                    Spacer(Modifier.height(MmSpacing.sm))
                    MmPickerField(
                        label = if (isDebit) "Bank account" else "Funding bank account",
                        value = bankAccountPickerValue(selectedBank, hideAmounts),
                        onClick = { bankSheetOpen = true },
                        placeholder = if (isDebit) "Standalone debit card" else "No linked bank account"
                    )
                    Spacer(Modifier.height(MmSpacing.sm))
                    Text(
                        if (isDebit) {
                            "A linked card spends from its bank's balance; the bank remains the owner of the money."
                        } else {
                            "The prepaid card keeps its own stored-value balance. This bank is only a funding source."
                        },
                        style = MmType.caption,
                        color = MmColors.textSecondary
                    )
                }
            }

            val metadataFields = AccountTypeFormSpec.fields(state.accountType)
            if (metadataFields.isNotEmpty()) {
                MmCard {
                    Text(
                        "${AccountTypeCatalog.info(state.accountType).singularLabel} details",
                        style = MmType.label,
                        color = MmColors.textSecondary
                    )
                    Spacer(Modifier.height(MmSpacing.md))
                    metadataFields.forEachIndexed { index, field ->
                        MmTextField(
                            value = when (field.key) {
                                "cardLast4" -> state.metadata.cardLast4
                                "expiry" -> state.metadata.expiry
                                "holding" -> state.metadata.holding
                                "loanReference" -> state.metadata.loanReference
                                "interestRate" -> state.metadata.interestRate
                                "dueDateLabel" -> state.metadata.dueDateLabel
                                else -> ""
                            },
                            onValueChange = { raw ->
                                val value = if (field.digitsOnly) raw.filter(Char::isDigit) else raw
                                viewModel.metadata(field.key, value.take(field.maxLength))
                            },
                            label = if (field.required) "${field.label} *" else field.label,
                            placeholder = field.placeholder,
                            keyboardType = if (field.digitsOnly) {
                                androidx.compose.ui.text.input.KeyboardType.Number
                            } else {
                                androidx.compose.ui.text.input.KeyboardType.Text
                            }
                        )
                        if (index < metadataFields.lastIndex) Spacer(Modifier.height(MmSpacing.md))
                    }
                }
            }

            if (supportsManualBalance) {
                MmCard {
                    Text(AccountTypeFormSpec.balanceLabel(state.accountType), style = MmType.label, color = MmColors.textSecondary)
                    MmSwitchRow(
                        title = "Use a manual balance",
                        subtitle = "Set the balance you see right now, without touching imported history",
                        checked = state.manualBalanceEnabled,
                        onCheckedChange = viewModel::manualBalanceEnabled
                    )
                    if (state.manualBalanceEnabled) {
                        MmAmountField(
                            value = state.currentBalance,
                            onValueChange = viewModel::currentBalance,
                            label = "Balance right now"
                        )
                        Spacer(Modifier.height(MmSpacing.sm))
                        Text(
                            "This balance stays current as transactions are added, edited, or deleted. " +
                                "Changing it corrects the balance now without changing imported history.",
                            style = MmType.caption,
                            color = MmColors.textSecondary
                        )
                        if (state.balanceDirty) {
                            Spacer(Modifier.height(MmSpacing.xs))
                            Text(
                                "You changed this balance. Saving applies the correction to the live balance.",
                                style = MmType.caption,
                                color = MmColors.accent
                            )
                        }
                    } else {
                        Text(
                            "Your balance is calculated from your transactions" +
                                " (currently ${state.calculatedBalance}).",
                            style = MmType.caption,
                            color = MmColors.textSecondary
                        )
                    }
                }
            }

            MmCard {
                Text("Type & classification", style = MmType.label, color = MmColors.textSecondary)
                Spacer(Modifier.height(MmSpacing.sm))
                MmSegmentedControl(
                    options = BusinessPersonal.entries
                        .filter { it != BusinessPersonal.UNKNOWN }
                        .map { it.raw.replaceFirstChar { c -> c.uppercase() } },
                    selectedIndex = BusinessPersonal.entries
                        .filter { it != BusinessPersonal.UNKNOWN }
                        .indexOf(state.businessPersonal)
                        .coerceAtLeast(0),
                    onSelect = { index ->
                        viewModel.businessPersonal(BusinessPersonal.entries.filter { it != BusinessPersonal.UNKNOWN }[index])
                    }
                )
                Spacer(Modifier.height(MmSpacing.md))
                MmPickerField(
                    label = "Account type",
                    value = AccountTypeCatalog.info(state.accountType).singularLabel,
                    onClick = { typeSheetOpen = true }
                )
                Spacer(Modifier.height(MmSpacing.sm))
                Text(
                    "Changing the type keeps this account and all of its transactions. " +
                        "Anything the new type needs that is still missing is requested before saving.",
                    style = MmType.caption,
                    color = MmColors.textSecondary
                )
            }

            MmCard {
                Text("Account status", style = MmType.label, color = MmColors.textSecondary)
                MmSwitchRow(
                    title = "Active",
                    subtitle = "Include this account in your totals",
                    checked = state.active,
                    onCheckedChange = viewModel::active
                )
                MmSwitchRow(
                    title = "Visible in lists",
                    subtitle = "Hidden accounts stay out of the accounts overview",
                    checked = !state.hide,
                    onCheckedChange = { viewModel.hide(!it) }
                )
                MmSwitchRow(
                    title = "Show its transactions",
                    subtitle = "Turn off to exclude its transactions and balance from combined totals",
                    checked = !state.hideTransactions,
                    onCheckedChange = { viewModel.hideTransactions(!it) }
                )
            }

            MmCard {
                Text("Danger zone", style = MmType.label, color = MmColors.textSecondary)
                Spacer(Modifier.height(MmSpacing.sm))
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(MmSpacing.radiusRow),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MmColors.expense)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = MmColors.expense)
                    Spacer(Modifier.padding(horizontal = MmSpacing.xs))
                    Text("Delete account")
                }
                state.deleteBlockedMessage?.let {
                    Spacer(Modifier.height(MmSpacing.xs))
                    Text(it, style = MmType.caption, color = MmColors.textSecondary)
                }
            }

            state.error?.let {
                Text(it, color = MmColors.expense, style = MmType.caption)
            }

            MmPrimaryButton(
                text = if (state.saving) "Saving…" else "Save changes",
                onClick = viewModel::save,
                enabled = !state.saving,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            shape = RoundedCornerShape(28.dp),
            backgroundColor = MmColors.surface,
            contentColor = MmColors.textPrimary,
            title = { Text("Delete this account?") },
            text = {
                val accountLabel = AccountTypeCatalog.label(state.accountType)
                val accountName = state.nickname.ifBlank { state.institutionName.ifBlank { "this $accountLabel" } }
                val msg = state.deleteBlockedMessage
                Text(
                    text = if (msg != null) msg
                    else
                        "\"$accountName\" ($accountLabel) has no financial history, so it can be permanently deleted. This cannot be undone.",
                    style = MmType.body,
                    color = MmColors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.delete()
                }) {
                    Text("Delete", color = MmColors.expense, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }

    if (typeSheetOpen) {
        MmPickerSheet(
            title = "Account type",
            options = AccountTypeCatalog.supported.map {
                MmOption(
                    id = it.ordinal.toLong(),
                    label = AccountTypeCatalog.info(it).singularLabel,
                    subtitle = AccountTypeCatalog.info(it).description
                )
            },
            selectedId = state.accountType.ordinal.toLong(),
            onSelect = { option ->
                AccountType.entries.firstOrNull { it.ordinal.toLong() == option.id }
                    ?.let(viewModel::accountType)
                typeSheetOpen = false
            },
            onDismiss = { typeSheetOpen = false }
        )
    }

    if (institutionSheetOpen) {
        MmInstitutionPickerSheet(
            title = "Choose ${AccountTypeFormSpec.institutionLabel(state.accountType).lowercase()}",
            institutions = InstitutionCatalog.forType(state.accountType),
            selectedName = state.institutionName,
            onSelect = viewModel::institutionName,
            onDismiss = { institutionSheetOpen = false }
        )
    }

    if (bankSheetOpen) {
        val isDebit = state.accountType == AccountType.DEBIT_CARD
        MmBankAccountPickerSheet(
            title = if (isDebit) "Link debit card to a bank" else "Choose a funding bank account",
            accounts = state.bankOptions,
            selectedAccountId = linkedBankId,
            onSelect = { id ->
                if (id == null) {
                    viewModel.clearBankLink()
                } else if (isDebit) {
                    viewModel.parentBankId(id)
                } else {
                    viewModel.fundingBankId(id)
                }
            },
            onDismiss = { bankSheetOpen = false },
            standaloneLabel = if (isDebit) "Standalone debit card (no bank link)" else "No linked bank account",
            allowCreateNew = false,
            institutionFilter = state.institutionName.takeIf { isDebit },
            hideAmounts = hideAmounts
        )
    }
}
