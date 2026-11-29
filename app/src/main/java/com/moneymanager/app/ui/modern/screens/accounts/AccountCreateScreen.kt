package com.moneymanager.app.ui.modern.screens.accounts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.OutlinedButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.domain.model.AccountTypeCatalog
import com.moneymanager.app.domain.model.AccountTypeFormSpec
import com.moneymanager.app.domain.model.BusinessPersonal
import com.moneymanager.app.ui.accounts.AccountCreateViewModel
import com.moneymanager.app.ui.components.MmAmountField
import com.moneymanager.app.ui.components.MmCard
import com.moneymanager.app.ui.components.MmPrimaryButton
import com.moneymanager.app.ui.components.MmSwitchRow
import com.moneymanager.app.ui.components.MmTextField
import com.moneymanager.app.ui.components.MmTopBarAction
import com.moneymanager.app.ui.components.MoneyManagerTopBar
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
    LaunchedEffect(accountType) { viewModel.initialize(accountType) }
    LaunchedEffect(state.saved) { if (state.saved) onSaved() }

    val type = state.accountType ?: accountType
    val info = AccountTypeCatalog.info(type)
    var bankMenuOpen by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(MmColors.background)) {
        MoneyManagerTopBar(
            title = "Add ${info.singularLabel.lowercase()}",
            subtitle = "Only fields relevant to this account type are shown",
            onBack = onBack,
            actions = {
                MmTopBarAction(
                    icon = Icons.Filled.Check,
                    contentDescription = "Save account",
                    onClick = { viewModel.save() }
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
                Text("ACCOUNT TYPE", style = MmType.caption.copy(letterSpacing = 1.sp), color = MmColors.accent)
                Spacer(Modifier.height(4.dp))
                Text(info.singularLabel, style = MmType.sectionTitle, color = MmColors.textPrimary)
                Text(info.description, style = MmType.caption, color = MmColors.textSecondary)
            }

            MmCard {
                Text("Identity", style = MmType.label, color = MmColors.textSecondary)
                Spacer(Modifier.height(MmSpacing.md))
                if (AccountTypeFormSpec.showInstitution(type)) {
                    MmTextField(
                        value = state.institutionName,
                        onValueChange = viewModel::institutionName,
                        label = AccountTypeFormSpec.institutionLabel(type),
                        placeholder = "e.g. ${info.singularLabel}"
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
                    val referenceNumeric = type == AccountType.BANK ||
                        type == AccountType.DEBIT_CARD || type == AccountType.PREPAID_CARD
                    val cardReference = type == AccountType.DEBIT_CARD || type == AccountType.PREPAID_CARD
                    MmTextField(
                        value = state.reference,
                        onValueChange = { raw ->
                            viewModel.reference(
                                if (referenceNumeric) raw.filter(Char::isDigit).take(16) else raw.take(40)
                            )
                        },
                        label = AccountTypeFormSpec.referenceLabel(type),
                        placeholder = if (referenceNumeric) "Last 4 digits are stored" else "Optional reference",
                        keyboardType = if (referenceNumeric) KeyboardType.Number else KeyboardType.Text,
                        visualTransformation = if (cardReference) PasswordVisualTransformation()
                        else VisualTransformation.None
                    )
                }
            }

            if (type == AccountType.DEBIT_CARD) {
                MmCard {
                    Text("Bank link", style = MmType.label, color = MmColors.textSecondary)
                    Spacer(Modifier.height(MmSpacing.sm))
                    Box {
                        OutlinedButton(
                            onClick = { bankMenuOpen = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(MmSpacing.radiusRow),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MmColors.textPrimary)
                        ) {
                            val selected = state.bankOptions.firstOrNull { it.id == state.parentBankId }
                            Text(
                                selected?.nickname ?: "Standalone debit card (no bank link)",
                                style = MmType.body,
                                maxLines = 1
                            )
                        }
                        DropdownMenu(
                            expanded = bankMenuOpen,
                            onDismissRequest = { bankMenuOpen = false }
                        ) {
                            DropdownMenuItem(onClick = {
                                viewModel.parentBankId(null)
                                bankMenuOpen = false
                            }) {
                                Text("Standalone debit card (no bank link)")
                            }
                            state.bankOptions.forEach { bank ->
                                DropdownMenuItem(onClick = {
                                    viewModel.parentBankId(bank.id)
                                    bankMenuOpen = false
                                }) {
                                    Text(bank.nickname)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(MmSpacing.sm))
                    Text(
                        "A linked card spends from its bank's balance; the bank remains the owner of the money.",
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
                            label = field.label,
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
                    supportingText = if (type == AccountType.DEBIT_CARD && state.parentBankId != null) {
                        "Linked cards start at zero; the parent bank balance is mirrored."
                    } else {
                        AccountTypeFormSpec.balanceSupportingText(type)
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
}
