package com.moneymanager.app.ui.modern.screens.accounts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.domain.model.AccountTypeCatalog
import com.moneymanager.app.domain.model.AccountTypeFormSpec
import com.moneymanager.app.domain.model.BusinessPersonal
import com.moneymanager.app.domain.model.InstitutionCatalog
import com.moneymanager.app.ui.accounts.AccountCreateViewModel
import com.moneymanager.app.ui.accounts.BankAccountLinkMode
import com.moneymanager.app.ui.components.MmAmountField
import com.moneymanager.app.ui.components.MmBankAccountPickerSheet
import com.moneymanager.app.ui.components.MmCard
import com.moneymanager.app.ui.components.MmInstitutionPickerField
import com.moneymanager.app.ui.components.MmInstitutionPickerSheet
import com.moneymanager.app.ui.components.MmPickerField
import com.moneymanager.app.ui.components.MmPrimaryButton
import com.moneymanager.app.ui.components.MmSwitchRow
import com.moneymanager.app.ui.components.MmTextField
import com.moneymanager.app.ui.components.MmTopBarAction
import com.moneymanager.app.ui.components.MoneyManagerTopBar
import com.moneymanager.app.ui.components.bankAccountPickerValue
import com.moneymanager.app.ui.components.rememberHideAmounts
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType

@Composable
fun AccountCreateScreen(
    accountType: AccountType,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: AccountCreateViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val hideAmounts = rememberHideAmounts()
    LaunchedEffect(accountType) { viewModel.initialize(accountType) }
    LaunchedEffect(state.saved) { if (state.saved) onSaved() }

    val type = state.accountType ?: accountType
    val info = AccountTypeCatalog.info(type)
    var institutionSheetOpen by remember { mutableStateOf(false) }
    var bankSheetOpen by remember { mutableStateOf(false) }

    val institutions = remember(type) { InstitutionCatalog.forType(type) }
    val selectedBank = state.bankOptions.firstOrNull { it.id == state.parentBankId }
    val isDebit = type == AccountType.DEBIT_CARD
    val isPrepaid = type == AccountType.PREPAID_CARD
    val debitCreatesBank = isDebit && state.bankAccountMode == BankAccountLinkMode.CREATE_NEW

    Column(Modifier.fillMaxSize().background(MmColors.background)) {
        MoneyManagerTopBar(
            title = "Add ${info.singularLabel.lowercase()}",
            subtitle = "Only fields relevant to this account type are shown",
            onBack = onBack,
            actions = {
                MmTopBarAction(
                    icon = Icons.Filled.Check,
                    contentDescription = "Save account",
                    enabled = !state.saving && !state.saved,
                    onClick = { if (!state.saving && !state.saved) viewModel.save() }
                )
            }
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = MmSpacing.screen)
                .padding(bottom = MmSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(MmSpacing.lg)
        ) {
            MmCard(backgroundColor = MmColors.surfaceContainer) {
                Text("ACCOUNT TYPE", style = MmType.caption.copy(letterSpacing = 1.sp), color = MmColors.textTertiary)
                Spacer(Modifier.height(4.dp))
                Text(info.singularLabel, style = MmType.sectionTitle, color = MmColors.textPrimary)
                Text(info.description, style = MmType.caption, color = MmColors.textSecondary)
            }

            MmCard {
                Text("Identity", style = MmType.label, color = MmColors.textSecondary)
                Spacer(Modifier.height(MmSpacing.md))
                if (AccountTypeFormSpec.showInstitution(type)) {
                    val institutionLabel = AccountTypeFormSpec.institutionLabel(type)
                    MmInstitutionPickerField(
                        label = if (AccountTypeFormSpec.institutionRequired(type)) institutionLabel else "$institutionLabel (optional)",
                        value = state.institutionName,
                        onClick = { institutionSheetOpen = true },
                        placeholder = "Choose ${institutionLabel.lowercase()}"
                    )
                    Spacer(Modifier.height(MmSpacing.md))
                }
                MmTextField(
                    value = state.nickname,
                    onValueChange = viewModel::nickname,
                    label = "Account name",
                    placeholder = "Shown across the app"
                )
                if (AccountTypeFormSpec.showReference(type)) {
                    Spacer(Modifier.height(MmSpacing.md))
                    val numeric = type == AccountType.BANK
                    MmTextField(
                        value = state.reference,
                        onValueChange = { raw ->
                            viewModel.reference(if (numeric) raw.filter(Char::isDigit).take(16) else raw.take(40))
                        },
                        label = AccountTypeFormSpec.referenceLabel(type),
                        placeholder = if (numeric) "Last 4 digits are stored" else "Optional reference",
                        keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text
                    )
                }
            }

            if (isDebit || isPrepaid) {
                MmCard {
                    Text(
                        if (isDebit) "Bank link" else "Linked bank account (optional)",
                        style = MmType.label,
                        color = MmColors.textSecondary
                    )
                    Spacer(Modifier.height(MmSpacing.sm))
                    val linkValue = when {
                        isDebit && state.bankAccountMode == BankAccountLinkMode.CREATE_NEW ->
                            "New ${state.institutionName.ifBlank { "bank" }} account  ·  •••• ${state.newBankAccountNumber.takeLast(4)}"
                        state.bankAccountMode == BankAccountLinkMode.EXISTING ->
                            bankAccountPickerValue(selectedBank, hideAmounts)
                        else ->
                            if (isDebit) "Standalone debit card (no bank link)" else "No linked bank account"
                    }
                    MmPickerField(
                        label = if (isDebit) "Bank account" else "Funding bank account",
                        value = linkValue,
                        onClick = { bankSheetOpen = true },
                        placeholder = if (isDebit) "Choose bank link" else "No linked bank account"
                    )

                    if (debitCreatesBank) {
                        Spacer(Modifier.height(MmSpacing.md))
                        MmTextField(
                            value = state.newBankAccountNumber,
                            onValueChange = viewModel::newBankAccountNumber,
                            label = "New bank account number",
                            placeholder = "Enter account number",
                            keyboardType = KeyboardType.Number
                        )
                        Spacer(Modifier.height(MmSpacing.md))
                        MmTextField(
                            value = state.newBankAccountName,
                            onValueChange = viewModel::newBankAccountName,
                            label = "Bank account name",
                            placeholder = "e.g. Salary account"
                        )
                    }
                    Spacer(Modifier.height(MmSpacing.sm))
                    Text(
                        when {
                            debitCreatesBank ->
                                "A new bank account is added to this app with the card. The card starts at zero and mirrors that balance."
                            isDebit && state.bankAccountMode == BankAccountLinkMode.EXISTING ->
                                "A linked card spends from its bank's balance; the bank remains the owner of the money."
                            isDebit ->
                                "Use a standalone card for an old or unlinked debit card you only want to track."
                            else ->
                                "The prepaid card keeps its own top-up balance. A linked bank is only a funding source; choosing an issuer never creates a bank account."
                        },
                        style = MmType.caption,
                        color = MmColors.textSecondary
                    )
                }
            }

            val metadataFields = AccountTypeFormSpec.fields(type)
            if (metadataFields.isNotEmpty()) {
                MmCard {
                    Text("${info.singularLabel} details", style = MmType.label, color = MmColors.textSecondary)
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
                            keyboardType = if (field.digitsOnly) KeyboardType.Number else KeyboardType.Text
                        )
                        if (index < metadataFields.lastIndex) Spacer(Modifier.height(MmSpacing.md))
                    }
                }
            }

            MmCard {
                Text(AccountTypeFormSpec.balanceLabel(type), style = MmType.label, color = MmColors.textSecondary)
                Spacer(Modifier.height(MmSpacing.md))
                MmAmountField(
                    value = state.openingBalance,
                    onValueChange = viewModel::openingBalance,
                    label = AccountTypeFormSpec.balanceLabel(type),
                    supportingText = when {
                        isDebit && state.bankAccountMode != BankAccountLinkMode.NONE ->
                            "This balance belongs to the bank account; the linked card starts at zero."
                        isPrepaid ->
                            "Stored value on the prepaid card. Top-ups move this balance, not the bank's."
                        else -> AccountTypeFormSpec.balanceSupportingText(type)
                    }
                )
            }

            MmCard {
                Text("Classification", style = MmType.label, color = MmColors.textSecondary)
                Spacer(Modifier.height(MmSpacing.sm))
                MmSwitchRow(
                    title = "Business account",
                    subtitle = "Classify this account as business rather than personal",
                    checked = state.businessPersonal == BusinessPersonal.BUSINESS,
                    onCheckedChange = {
                        viewModel.businessPersonal(
                            if (it) BusinessPersonal.BUSINESS else BusinessPersonal.PERSONAL
                        )
                    }
                )
            }

            state.error?.let {
                Text(it, color = MmColors.expense, style = MmType.caption)
            }

            MmPrimaryButton(
                text = if (state.saving) "Adding…" else "Add ${info.singularLabel.lowercase()}",
                onClick = { viewModel.save() },
                enabled = !state.saving && !state.saved,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (institutionSheetOpen) {
        MmInstitutionPickerSheet(
            title = "Choose ${AccountTypeFormSpec.institutionLabel(type).lowercase()}",
            institutions = institutions,
            selectedName = state.institutionName,
            onSelect = viewModel::institutionName,
            onDismiss = { institutionSheetOpen = false }
        )
    }

    if (bankSheetOpen) {
        MmBankAccountPickerSheet(
            title = if (isDebit) "Link debit card to a bank" else "Choose a funding bank account",
            accounts = state.bankOptions,
            selectedAccountId = state.parentBankId.takeIf { state.bankAccountMode == BankAccountLinkMode.EXISTING },
            onSelect = { id -> if (id == null) viewModel.bankAccountMode(BankAccountLinkMode.NONE) else viewModel.parentBankId(id) },
            onDismiss = { bankSheetOpen = false },
            standaloneLabel = if (isDebit) "Standalone debit card (no bank link)" else "No linked bank account",
            allowCreateNew = isDebit,
            onCreateNew = { viewModel.bankAccountMode(BankAccountLinkMode.CREATE_NEW) },
            institutionFilter = state.institutionName.takeIf { isDebit },
            hideAmounts = hideAmounts
        )
    }
}
