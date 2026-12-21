package com.moneymanager.app.ui.screens.transactionedit

import com.moneymanager.app.ui.components.mmSquircle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import com.moneymanager.app.ui.components.MmSnackbarHost
import com.moneymanager.app.ui.components.MmTopBarAction
import com.moneymanager.app.ui.components.MoneyManagerTopBar
import com.moneymanager.app.ui.components.modernTopInsets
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
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Scaffold
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Done
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import com.moneymanager.app.domain.model.Money
import com.moneymanager.app.domain.model.PaymentType
import com.moneymanager.app.ui.components.MmAccountPickerSheet
import com.moneymanager.app.ui.components.rememberHideAmounts
import com.moneymanager.app.ui.components.MmAmountField
import com.moneymanager.app.ui.components.MmCard
import com.moneymanager.app.ui.components.MmLoadingState
import com.moneymanager.app.ui.components.MmDateField
import com.moneymanager.app.ui.components.MmOption
import com.moneymanager.app.ui.components.MmPickerField
import com.moneymanager.app.ui.components.MmInlinePickerField
import com.moneymanager.app.ui.components.MmPickerSheet
import com.moneymanager.app.ui.components.MmReceiptAttachSection
import com.moneymanager.app.ui.components.MmSegmentedControl
import com.moneymanager.app.ui.components.MmSwitchRow
import com.moneymanager.app.ui.components.MmTextField
import com.moneymanager.app.ui.screens.categories.CategorySelectionGrid
import com.moneymanager.app.ui.screens.categories.categorySelectionId
import com.moneymanager.app.ui.screens.categories.categorySelectionToken
import com.moneymanager.app.ui.components.MoneyFormat
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType
import kotlinx.coroutines.launch
import java.math.BigDecimal
import com.moneymanager.app.ui.components.MmPrimaryButton
import com.moneymanager.app.ui.components.MmTextButton
import com.moneymanager.app.ui.components.revealOnAppear
import com.moneymanager.app.ui.components.overlayWithoutLayoutSpace
import com.moneymanager.app.ui.transactionedit.TransactionEditViewModel
import com.moneymanager.app.ui.transactionedit.editablePaymentTypes

@Composable
fun TransactionEditScreen(
    transactionId: Long,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onMoreCategories: (Long?) -> Unit = {},
    categorySelection: android.os.Bundle? = null,
    onConsumeCategorySelection: () -> Unit = {},
    viewModel: TransactionEditViewModel = hiltViewModel()
) {
    val state by viewModel.ui.collectAsState()
    val hideAmounts = rememberHideAmounts()
    val categories by viewModel.categories.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val originalInactiveAccountName by viewModel.originalAccountName.collectAsState()
    val attachments by remember(transactionId) { viewModel.attachmentsFor(transactionId) }
        .collectAsState(initial = emptyList())
    val snackbarState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var accountSheet by remember { mutableStateOf(false) }
    var sourceAccountSheet by remember { mutableStateOf(false) }
    var destinationAccountSheet by remember { mutableStateOf(false) }
    var paymentSheet by remember { mutableStateOf(false) }
    fun accountLabel(accountId: Long): String = accounts.firstOrNull { it.id == accountId }
        ?.let { it.nickname.ifBlank { it.institutionName } }
        ?: "Account #$accountId"
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val headerInset = with(LocalDensity.current) {
        if (headerHeightPx > 0) headerHeightPx.toDp() else 100.dp
    }

    LaunchedEffect(transactionId) { viewModel.load(transactionId) }
    LaunchedEffect(categorySelection?.categorySelectionToken()) {
        val result = categorySelection ?: return@LaunchedEffect
        viewModel.onField { copy(categoryId = result.categorySelectionId()) }
        onConsumeCategorySelection()
    }
    LaunchedEffect(state.saved) { if (state.saved) onSaved() }

    Scaffold(
        topBar = {
            MoneyManagerTopBar(
                title = "Edit",
                subtitle = if (state.isTransfer) "Transfer" else if (state.isIncome) "Income" else "Expense",
                onBack = onBack,
                actions = {
                    MmTopBarAction(
                        icon = if (state.saving) Icons.Filled.Done else Icons.Filled.Check,
                        contentDescription = "Save changes",
                        onClick = { if (!state.saving) viewModel.save() }
                    )
                },
                modifier = Modifier.fillMaxWidth().zIndex(3f).overlayWithoutLayoutSpace()
                    .onSizeChanged { headerHeightPx = it.height }
            )
        },
        snackbarHost = { MmSnackbarHost(snackbarState) },
        backgroundColor = MmColors.background
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (!state.loaded) {
                MmLoadingState("Loading transaction…")
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .imePadding()
                        .padding(top = headerInset)
                        .padding(MmSpacing.screen)
                        .padding(bottom = MmSpacing.xxl)
                        .revealOnAppear(),
                    verticalArrangement = Arrangement.spacedBy(MmSpacing.lg)
                ) {
                    if (state.isTransfer) {
                        MmCard {
                            Text("Transfer", style = MmType.sectionTitle, color = MmColors.textPrimary)
                            Spacer(Modifier.height(MmSpacing.xs))
                            Text(
                                if (state.isBillPaymentPair) {
                                    "Both sides of this credit-card payment stay linked. The amount " +
                                        "belongs to the bill payment, so it is shown read-only here - " +
                                        "edit the bill payment to change what was paid. The date applies " +
                                        "to both sides; merchant, payment method and notes stay per side. " +
                                        "Accounts cannot be changed while this payment is allocated to a bill."
                                } else {
                                    "Both sides of this transfer stay linked. Amount and date apply to " +
                                        "both sides together. Change either account below and the pair " +
                                        "moves together; any fee follows the source account."
                                },
                                style = MmType.caption,
                                color = MmColors.textSecondary
                            )
                            Spacer(Modifier.height(MmSpacing.md))
                            MmPickerField(
                                label = "From account",
                                value = accountLabel(state.sourceAccountId),
                                onClick = { sourceAccountSheet = true }
                            )
                            Spacer(Modifier.height(MmSpacing.sm))
                            MmPickerField(
                                label = "To account",
                                value = accountLabel(state.destinationAccountId),
                                onClick = { destinationAccountSheet = true }
                            )
                            if (state.accountError != null) {
                                Spacer(Modifier.height(MmSpacing.xs))
                                Text(state.accountError!!, style = MmType.caption, color = MmColors.expense)
                            }
                        }
                    }

                    // --- Amount + direction ---
                    Box(
                        Modifier.fillMaxWidth().clip(mmSquircle(28.dp))
                            .background(Brush.linearGradient(listOf(MmColors.surfaceContainerHigh, MmColors.surfaceElevated, MmColors.surface)))
                            .border(1.dp, MmColors.outline.copy(alpha = 0.60f), mmSquircle(28.dp))
                            .padding(MmSpacing.lg)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                        if (!state.isTransfer) {
                            MmSegmentedControl(
                                options = listOf("Expense", "Income"),
                                selectedIndex = if (state.isIncome) 1 else 0,
                                onSelect = { index ->
                                    viewModel.onField { copy(isIncome = index == 1) }
                                }
                            )
                            Spacer(Modifier.height(MmSpacing.md))
                        }
                        if (state.isBillPaymentPair) {
                            // Read-only: the amount belongs to the bill-payment model (section 3).
                            Text("Amount", style = MmType.label, color = MmColors.textSecondary)
                            Spacer(Modifier.height(MmSpacing.xs))
                            Text(
                                runCatching { MoneyFormat.rupeesNoDecimals(Money.fromRupees(BigDecimal(state.amount))) }
                                    .getOrDefault("₹ ${state.amount}"),
                                style = MmType.sectionTitle,
                                color = MmColors.textPrimary
                            )
                            Spacer(Modifier.height(MmSpacing.xs))
                            Text(
                                "Set by the bill payment - edit the bill to change it",
                                style = MmType.caption,
                                color = MmColors.textSecondary
                            )
                        } else {
                            MmAmountField(
                                value = state.amount,
                                onValueChange = { viewModel.onField { copy(amount = it) } },
                                label = "Amount",
                                isError = state.amountError != null,
                                supportingText = state.amountError
                                    ?: if (state.isTransfer) "Applies to both sides of the transfer" else null
                            )
                        }
                        }
                    }

                    if (state.isTransfer) {
                        // The principal amount can be bill-owned, but the optional fee is always
                        // an independent expense and must stay editable/removable here.
                        val feeCategories = categories.filter { it.kind.name == "EXPENSE" || it.kind.name == "BOTH" }
                        MmCard {
                            Text("Additional fee", style = MmType.label, color = MmColors.textSecondary)
                            Spacer(Modifier.height(MmSpacing.md))
                            MmAmountField(
                                value = state.feeText,
                                onValueChange = { viewModel.onField { copy(feeText = it) } },
                                label = "Fee (optional)",
                                supportingText = "Leave empty or 0 to remove the fee"
                            )
                            Spacer(Modifier.height(MmSpacing.md))
                            MmInlinePickerField(
                                label = "Fee category",
                                value = feeCategories.firstOrNull { it.id == state.feeCategoryId }?.name.orEmpty(),
                                placeholder = "Choose a category",
                                options = feeCategories.map { MmOption(it.id, it.name, null) },
                                selectedId = state.feeCategoryId,
                                allowNone = true,
                                noneLabel = "No category",
                                onSelect = { viewModel.onField { copy(feeCategoryId = it) } }
                            )
                            Spacer(Modifier.height(MmSpacing.xs))
                            Text(
                                if (state.isBillPaymentPair) {
                                    "The fee is separate from the bill payment principal. Editing or " +
                                        "removing it never changes the amount paid or its bill allocation."
                                } else {
                                    "The fee is a separate expense. Removing it removes only that expense."
                                },
                                style = MmType.caption,
                                color = MmColors.textSecondary
                            )
                        }
                    }

                    // --- What was it (essentials before category) ---
                    MmCard {
                        Text("Details", style = MmType.label, color = MmColors.textSecondary)
                        Spacer(Modifier.height(MmSpacing.md))
                        MmTextField(
                            value = state.merchant,
                            onValueChange = { viewModel.onField { copy(merchant = it) } },
                            label = if (state.isIncome) "Received from" else "Paid to",
                            placeholder = "Merchant, person or description"
                        )
                        if (!state.isTransfer) {
                            Spacer(Modifier.height(MmSpacing.md))
                            MmPickerField(
                                label = "Account",
                                value = accounts.firstOrNull { it.id == state.accountId }
                                    ?.let { it.nickname.ifBlank { it.institutionName } }
                                    // Editing an old transaction on an inactive account shows the real
                                    // account, clearly marked, instead of an empty field.
                                    ?: originalInactiveAccountName?.takeIf { state.accountId > 0 }
                                    .orEmpty(),
                                placeholder = "Choose an account",
                                onClick = { accountSheet = true }
                            )
                            if (state.accountError != null) {
                                Text(state.accountError!!, fontSize = 11.sp, color = MmColors.expense, modifier = Modifier.padding(top = 3.dp))
                            }
                        }
                        Spacer(Modifier.height(MmSpacing.md))
                        MmDateField(
                            label = "Date & time",
                            epochMillis = state.epochMillis,
                            onChange = { picked -> viewModel.onField { copy(epochMillis = picked) } },
                            includeTime = true
                        )
                        if (state.dateError != null) {
                            Text(state.dateError!!, fontSize = 11.sp, color = MmColors.expense, modifier = Modifier.padding(top = 3.dp))
                        } else if (state.isTransfer) {
                            Text(
                                "Applies to both sides of the transfer",
                                style = MmType.caption,
                                color = MmColors.textSecondary,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                        Spacer(Modifier.height(MmSpacing.md))
                        MmPickerField(
                            label = "Payment method",
                            value = paymentTypeLabel(state.paymentType),
                            onClick = { paymentSheet = true }
                        )
                    }

                    if (!state.isTransfer) {
                        CategorySelectionGrid(
                            categories = categories,
                            selectedCategoryId = state.categoryId,
                            onSelect = { category -> viewModel.onField { copy(categoryId = category.id) } },
                            // Transfer is a dedicated flow; never store it as a normal category on edit.
                            transferAction = com.moneymanager.app.ui.screens.categories.TransferCategoryAction.EDIT_DISABLED,
                            onViewAll = { onMoreCategories(state.categoryId) },
                            onClear = { viewModel.onField { copy(categoryId = null) } }
                        )
                    }

                    // --- Options (Split/Business/Loan features are intentionally not exposed) ---
                    MmCard {
                        Text("Options", style = MmType.label, color = MmColors.textSecondary)
                        MmSwitchRow(
                            title = "Reimbursable",
                            subtitle = "Track this until someone pays you back",
                            checked = state.reimbursable,
                            onCheckedChange = { value -> viewModel.onField { copy(reimbursable = value) } }
                        )
                        MmSwitchRow(
                            title = if (state.isIncome) "Include in income" else "Include in spending",
                            subtitle = "Turn off to keep it out of totals and reports",
                            checked = state.includeInStatistics,
                            onCheckedChange = { value -> viewModel.onField { copy(includeInStatistics = value) } }
                        )
                    }

                    MmCard {
                        MmTextField(
                            value = state.notes,
                            onValueChange = { viewModel.onField { copy(notes = it) } },
                            label = "Notes",
                            placeholder = "Optional",
                            singleLine = false,
                            minLines = 3
                        )
                    }

                    MmCard {
                        MmReceiptAttachSection(
                            transactionId = transactionId,
                            attachments = attachments,
                            repository = viewModel.attachmentRepository,
                            onMessage = { message -> scope.launch { snackbarState.showSnackbar(message) } }
                        )
                    }

                    state.error?.let {
                        Text(it, style = MmType.caption, color = MmColors.expense)
                    }

                    MmPrimaryButton(
                        text = if (state.saving) "Saving…" else "Save changes",
                        onClick = { viewModel.save() },
                        enabled = !state.saving,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        MmTextButton(text = "Cancel", onClick = onBack, contentColor = MmColors.textSecondary)
                    }

                    Text(
                        "Changes update this transaction in place — no duplicate entry is created.",
                        style = MmType.caption,
                        color = MmColors.textSecondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }


    if (accountSheet) {
        MmAccountPickerSheet(
            title = "Choose account",
            accounts = accounts.filter { !it.deleted },
            selectedAccountId = state.accountId,
            onSelect = {
                viewModel.onField { copy(accountId = it) }
                accountSheet = false
            },
            onDismiss = { accountSheet = false },
            hideAmounts = hideAmounts
        )
    }

    if (sourceAccountSheet) {
        MmAccountPickerSheet(
            title = "Transfer from",
            accounts = accounts.filter { !it.deleted && it.id != state.destinationAccountId },
            selectedAccountId = state.sourceAccountId,
            onSelect = {
                viewModel.onField { copy(sourceAccountId = it) }
                sourceAccountSheet = false
            },
            onDismiss = { sourceAccountSheet = false },
            hideAmounts = hideAmounts
        )
    }

    if (destinationAccountSheet) {
        MmAccountPickerSheet(
            title = "Transfer to",
            accounts = accounts.filter { !it.deleted && it.id != state.sourceAccountId },
            selectedAccountId = state.destinationAccountId,
            onSelect = {
                viewModel.onField { copy(destinationAccountId = it) }
                destinationAccountSheet = false
            },
            onDismiss = { destinationAccountSheet = false },
            hideAmounts = hideAmounts
        )
    }

    if (paymentSheet) {
        MmPickerSheet(
            title = "Payment method",
            options = editablePaymentTypes.map { MmOption(it.ordinal.toLong(), paymentTypeLabel(it)) },
            selectedId = state.paymentType.ordinal.toLong(),
            onSelect = { option ->
                viewModel.onField { copy(paymentType = editablePaymentTypes[option.id.toInt()]) }
                paymentSheet = false
            },
            onDismiss = { paymentSheet = false }
        )
    }
}

internal fun paymentTypeLabel(type: PaymentType): String = when (type) {
    PaymentType.CASH -> "Cash"
    PaymentType.CREDIT_CARD -> "Credit card"
    PaymentType.DEBIT_CARD -> "Debit card"
    PaymentType.NETBANKING -> "Netbanking"
    PaymentType.UPI -> "UPI"
    PaymentType.ONLINE_TRANSFER -> "Online transfer"
    PaymentType.PREPAID_CARD -> "Prepaid card"
    PaymentType.IMPS -> "IMPS"
    PaymentType.CHEQUE -> "Cheque"
    PaymentType.NULL_PAYMENT -> "Unspecified"
    PaymentType.NONE -> "Unspecified"
    PaymentType.UNKNOWN -> "Unspecified"
}
