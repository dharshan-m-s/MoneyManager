package com.moneymanager.app.ui.screens.transactiondetail

import com.moneymanager.app.ui.components.mmSquircle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moneymanager.app.domain.model.Money
import com.moneymanager.app.domain.reporting.TransactionDisplayClass
import com.moneymanager.app.domain.reporting.TransactionDisplayClassifier
import com.moneymanager.app.ui.screens.categories.CategoryVisual
import com.moneymanager.app.ui.screens.categories.categoryIcon
import com.moneymanager.app.ui.components.MmSnackbarHost
import com.moneymanager.app.ui.components.MmTopBarAction
import com.moneymanager.app.ui.components.MoneyManagerTopBar
import com.moneymanager.app.ui.components.LocalMmGlassBackdrop
import com.moneymanager.app.ui.components.LocalMmGlassEnabled
import com.moneymanager.app.ui.components.rememberVisiblePageGlassBackdrop
import com.moneymanager.app.ui.components.mmLiquidGlass
import com.moneymanager.app.ui.components.overlayWithoutLayoutSpace
import com.moneymanager.app.ui.components.glass.backdrop.backdrops.layerBackdrop
import com.moneymanager.app.ui.components.MmCard
import com.moneymanager.app.ui.components.MmDialog
import com.moneymanager.app.ui.components.MmEmptyState
import com.moneymanager.app.ui.components.MmIconBadge
import com.moneymanager.app.ui.components.MmInfoRow
import com.moneymanager.app.ui.components.MmLoadingState
import com.moneymanager.app.ui.components.MmAnimatedAmount
import com.moneymanager.app.ui.components.MmPrimaryButton
import com.moneymanager.app.ui.components.MmTextButton
import com.moneymanager.app.ui.components.MmPill
import com.moneymanager.app.ui.components.MmReceiptAttachSection
import com.moneymanager.app.ui.components.MoneyFormat
import com.moneymanager.app.ui.components.mmCategoryTint
import com.moneymanager.app.ui.components.mmGlassHighlight
import com.moneymanager.app.ui.components.revealOnAppear
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.moneymanager.app.ui.transactiondetail.TransactionDetailUiState
import com.moneymanager.app.ui.transactiondetail.TransactionDetailViewModel

@Composable
fun TransactionDetailScreen(
    transactionId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit = {},
    onDeleted: () -> Unit = onBack,
    viewModel: TransactionDetailViewModel = hiltViewModel()
) {
    val state by remember(transactionId) { viewModel.stateFor(transactionId) }
        .collectAsState(initial = TransactionDetailUiState())
    val attachments by remember(transactionId) { viewModel.attachmentsFor(transactionId) }
        .collectAsState(initial = emptyList())
    val snackbarState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val headerInset = with(LocalDensity.current) { if (headerHeightPx > 0) headerHeightPx.toDp() else 100.dp }
    val pageGlassBackdrop = androidx.compose.runtime.key(LocalMmGlassBackdrop.current) { rememberVisiblePageGlassBackdrop() }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { MmSnackbarHost(snackbarState) },
        backgroundColor = MmColors.background
    ) { padding ->
      Box(Modifier.fillMaxSize().padding(padding)) {
        Box(Modifier.fillMaxSize().layerBackdrop(pageGlassBackdrop)) {
          Box(Modifier.fillMaxSize().background(MmColors.background))
          CompositionLocalProvider(
              LocalMmGlassBackdrop provides pageGlassBackdrop,
                LocalMmGlassEnabled provides false
          ) {
          Box(Modifier.fillMaxSize().padding(top = headerInset)) {
            val txn = state.txn
            when {
                state.loading -> MmLoadingState("Loading transaction…")
                txn == null -> MmEmptyState(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = "Transaction unavailable",
                    message = state.error ?: "This transaction could not be loaded."
                )
                else -> {
                    val amount = Money(txn.creditMinorUnits - txn.debitMinorUnits)
                    val displayClass = TransactionDisplayClassifier.classify(txn)
                    val isTransfer = displayClass == TransactionDisplayClass.TRANSFER
                    val isRefund = displayClass == TransactionDisplayClass.REFUND
                    val title = txn.merchantReceiverSender?.takeIf { it.isNotBlank() }
                        ?: txn.rawCategoryName?.takeIf { it.isNotBlank() }
                        ?: "Transaction"
                    val categoryName = state.category?.name ?: txn.rawCategoryName?.takeIf { it.isNotBlank() }
                    val tint = mmCategoryTint(categoryName ?: title, state.category?.colorHex)
                    val whenText = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy • hh:mm a")
                        .format(Instant.ofEpochMilli(txn.occurredAtEpochMillis).atZone(ZoneId.of("Asia/Kolkata")))
                    val accountName = state.account?.let { it.nickname.ifBlank { it.institutionName } }

                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = MmSpacing.xxl),
                        verticalArrangement = Arrangement.spacedBy(MmSpacing.md)
                    ) {
                        DetailHero(
                            title = title,
                            categoryName = categoryName,
                            whenText = whenText,
                            amount = amount,
                            amountColor = when (displayClass) {
                                TransactionDisplayClass.TRANSFER -> MmColors.transfer
                                TransactionDisplayClass.NOT_A_SPEND -> MmColors.notSpend
                                TransactionDisplayClass.REFUND -> MmColors.transfer
                                TransactionDisplayClass.INCOME -> MmColors.income
                                TransactionDisplayClass.EXPENSE -> MmColors.expense
                            },
                            statusLabel = displayClass.label,
                            statusTint = when (displayClass) {
                                TransactionDisplayClass.TRANSFER -> MmColors.transfer
                                TransactionDisplayClass.NOT_A_SPEND -> MmColors.textSecondary
                                TransactionDisplayClass.REFUND -> MmColors.transfer
                                TransactionDisplayClass.INCOME -> MmColors.income
                                TransactionDisplayClass.EXPENSE -> MmColors.expense
                            },
                            categoryVisual = state.category,
                            fallbackIcon = categoryIcon(categoryName ?: title, state.category?.iconKey.orEmpty()),
                            tint = tint,
                            heroGradient = when (displayClass) {
                                TransactionDisplayClass.INCOME -> MmColors.heroIncomeGradient
                                TransactionDisplayClass.EXPENSE -> MmColors.heroExpenseGradient
                                TransactionDisplayClass.TRANSFER, TransactionDisplayClass.REFUND -> MmColors.heroTransferGradient
                                TransactionDisplayClass.NOT_A_SPEND -> MmColors.heroNeutralGradient
                            }
                        )

                        val showStatusPills = txn.reimbursable ||
                            displayClass == TransactionDisplayClass.NOT_A_SPEND ||
                            displayClass == TransactionDisplayClass.TRANSFER
                        if (showStatusPills) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = MmSpacing.screen),
                                horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (txn.reimbursable) {
                                    MmPill(
                                        if (txn.reimbursed) "Reimbursed" else "Awaiting reimbursement",
                                        tint = if (txn.reimbursed) MmColors.income else MmColors.warning,
                                        filled = true
                                    )
                                }
                                if (displayClass == TransactionDisplayClass.NOT_A_SPEND) {
                                    MmPill("Not a spend · excluded from totals", tint = MmColors.textSecondary, filled = true)
                                }
                                if (displayClass == TransactionDisplayClass.TRANSFER) {
                                    MmPill("Transfer · not spending or income", tint = MmColors.transfer, filled = true)
                                }
                            }
                        }

                        // --- Payment group: only meaningful facts, empty rows never rendered ---
                        DetailCard(title = if (isTransfer) "Transfer" else "Payment", index = 1) {
                            if (isTransfer && state.transferSourceName != null && state.transferDestinationName != null) {
                                MmInfoRow("From", state.transferSourceName!!)
                                MmInfoRow("To", state.transferDestinationName!!)
                                MmInfoRow("Transferred", state.transferAmount?.let { MoneyFormat.rupeesNoDecimals(it) })
                                MmInfoRow("Fee", state.transferFee?.takeIf { it.minorUnits != 0L }
                                    ?.let { amount ->
                                        listOfNotNull(MoneyFormat.rupeesNoDecimals(amount), state.transferFeeCategoryName).joinToString(" · ")
                                    })
                                MmInfoRow("Source debit", state.transferTotalDebit?.let { MoneyFormat.rupeesNoDecimals(it) })
                            } else {
                                MmInfoRow("Account", accountName ?: "Account #${txn.accountId}")
                                MmInfoRow("Category", categoryName)
                                MmInfoRow("Method", txn.rawPaymentType ?: txn.paymentType.displayLabel())
                                if (txn.isCreditCardBillPayment) {
                                    MmInfoRow("Credit card bill payment", "Yes")
                                }
                                MmInfoRow(
                                    "Settles card",
                                    state.paidOffAccountName
                                )
                            }
                            MmInfoRow("When", whenText)
                        }

                        val hasExtra = txn.notes?.isNotBlank() == true || txn.reimbursable
                        if (hasExtra) {
                            DetailCard(title = "Additional information", index = 2) {
                                MmInfoRow("Reimbursable", if (txn.reimbursable) "Yes" else "No")
                                if (txn.reimbursable) {
                                    MmInfoRow("Reimbursed", if (txn.reimbursed) "Yes" else "Not yet")
                                }
                                MmInfoRow("Counts in statistics", if (txn.includeInStatistics) "Yes" else "No")
                                if (!txn.notes.isNullOrBlank()) {
                                    MmInfoRow("Notes", txn.notes)
                                }
                            }
                        }

                        DetailCard(title = "Bill or receipt", index = 3) {
                            MmReceiptAttachSection(
                                transactionId = txn.id,
                                attachments = attachments,
                                repository = viewModel.attachmentRepository,
                                enabled = true,
                                onMessage = { message -> scope.launch { snackbarState.showSnackbar(message) } }
                            )
                        }

                        MmPrimaryButton(
                            text = "Edit transaction",
                            onClick = { onEdit(txn.id) },
                            icon = Icons.Filled.Edit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = MmSpacing.screen)
                        )

                        MmTextButton(
                            text = "Delete transaction",
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.fillMaxWidth(),
                            contentColor = MmColors.destructive
                        )
                    }
                }
            }
          }
          }
        }
        CompositionLocalProvider(
            LocalMmGlassBackdrop provides pageGlassBackdrop,
            LocalMmGlassEnabled provides true
        ) {
            DetailTopBar(
                txnExists = state.txn != null,
                onBack = onBack,
                onEdit = { state.txn?.let { onEdit(it.id) } },
                onDelete = { showDeleteConfirm = true },
                transparentChrome = false,
                modifier = Modifier.fillMaxWidth().zIndex(3f).onSizeChanged { headerHeightPx = it.height }
            )
        }
      }
    }

    if (showDeleteConfirm) {
        DeleteTransactionDialog(
            linkedTransfer = state.txn?.linkedTransferTransactionId != null,
            billPayment = state.billPaymentMarker != null,
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                showDeleteConfirm = false
                // Navigation back to the caller happens only once the delete actually committed
                // (observed via deleteState); a failed delete keeps this screen and shows why.
                viewModel.delete(transactionId)
            }
        )
    }

    val deleteState by viewModel.deleteState.collectAsState()
    androidx.compose.runtime.LaunchedEffect(deleteState.deleted) {
        if (deleteState.deleted) onDeleted()
    }
    androidx.compose.runtime.LaunchedEffect(deleteState.error) {
        deleteState.error?.let { snackbarState.showSnackbar(it) }
    }
}

@Composable
private fun DetailTopBar(
    txnExists: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    transparentChrome: Boolean,
    modifier: Modifier = Modifier
) {
    MoneyManagerTopBar(
        title = "Transaction",
        onBack = onBack,
        transparentChrome = transparentChrome,
        modifier = modifier,
        actions = {
            if (txnExists) {
                MmTopBarAction(
                    icon = Icons.Filled.Edit,
                    contentDescription = "Edit transaction",
                    onClick = onEdit
                )
                MmTopBarAction(
                    icon = Icons.Filled.Delete,
                    contentDescription = "Delete transaction",
                    onClick = onDelete
                )
            }
        }
    )
}

@Composable
private fun DetailHero(
    title: String,
    categoryName: String?,
    whenText: String,
    amount: Money,
    amountColor: Color,
    statusLabel: String,
    statusTint: Color,
    categoryVisual: com.moneymanager.app.data.local.entity.CategoryEntity?,
    fallbackIcon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    heroGradient: List<Color>
) {
    // The hero carries the transaction identity: a deep semantic gradient (teal income, rose
    // expense, ocean transfer/refund, warm graphite not-a-spend) with white content. Supporting
    // cards below stay neutral and readable.
    val heroShape = mmSquircle(32.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = MmSpacing.screen, vertical = MmSpacing.md)
            .clip(heroShape)
            .background(Brush.linearGradient(heroGradient))
            .revealOnAppear(index = 0)
            .padding(horizontal = MmSpacing.xl, vertical = MmSpacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (categoryVisual != null) {
            CategoryVisual(categoryVisual, size = 60.dp)
        } else {
            MmIconBadge(
                icon = fallbackIcon,
                tint = Color.White,
                backgroundColor = Color.White.copy(alpha = 0.18f),
                size = 60.dp
            )
        }
        Spacer(Modifier.height(MmSpacing.md))
        Text(
            title,
            style = MmType.screenTitle,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        categoryName?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.height(2.dp))
            Text(
                it,
                style = MmType.caption,
                color = Color.White.copy(alpha = 0.86f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(MmSpacing.lg))
        MmAnimatedAmount(
            value = amount.abs().minorUnits,
            formatter = { MoneyFormat.rupeesNoDecimals(Money(it)) },
            style = MmType.amountHero,
            color = Color.White
        )
        Spacer(Modifier.height(MmSpacing.sm))
        MmPill(statusLabel, tint = Color.White, filled = true)
        Spacer(Modifier.height(MmSpacing.md))
        Text(
            whenText,
            style = MmType.caption,
            color = Color.White.copy(alpha = 0.86f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DetailCard(title: String, index: Int = 0, content: @Composable () -> Unit) {
    MmCard(
        modifier = Modifier
            .padding(horizontal = MmSpacing.screen)
            .revealOnAppear(index = index),
        contentPadding = PaddingValues(MmSpacing.card)
    ) {
        Text(title.uppercase(), style = MmType.caption, fontWeight = FontWeight.SemiBold, color = MmColors.textTertiary)
        Spacer(Modifier.height(MmSpacing.xs))
        content()
    }
}

@Composable
private fun DeleteTransactionDialog(
    linkedTransfer: Boolean,
    billPayment: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    MmDialog(
        onDismissRequest = onDismiss,
        title = "Delete this transaction?",
        message = "This permanently removes the transaction and updates your account balance, " +
            "credit-card outstanding, budgets and reports.",
        confirmLabel = "Delete",
        onConfirm = onConfirm,
        dismissLabel = "Cancel",
        destructive = true,
        icon = Icons.Filled.Delete,
        content = {
            if (linkedTransfer) {
                Spacer(Modifier.height(MmSpacing.sm))
                Text(
                    "The matching transfer entry is removed as well.",
                    style = MmType.caption,
                    color = MmColors.textSecondary
                )
            }
            if (billPayment) {
                Spacer(Modifier.height(MmSpacing.sm))
                Text(
                    "The linked bill returns to unpaid.",
                    style = MmType.caption,
                    color = MmColors.textSecondary
                )
            }
        }
    )
}

private fun com.moneymanager.app.domain.model.PaymentType.displayLabel(): String = when (this) {
    com.moneymanager.app.domain.model.PaymentType.CASH -> "Cash"
    com.moneymanager.app.domain.model.PaymentType.CREDIT_CARD -> "Credit card"
    com.moneymanager.app.domain.model.PaymentType.DEBIT_CARD -> "Debit card"
    com.moneymanager.app.domain.model.PaymentType.NETBANKING -> "Netbanking"
    com.moneymanager.app.domain.model.PaymentType.UPI -> "UPI"
    com.moneymanager.app.domain.model.PaymentType.ONLINE_TRANSFER -> "Online transfer"
    com.moneymanager.app.domain.model.PaymentType.PREPAID_CARD -> "Prepaid card"
    com.moneymanager.app.domain.model.PaymentType.IMPS -> "IMPS"
    com.moneymanager.app.domain.model.PaymentType.CHEQUE -> "Cheque"
    else -> "Unspecified"
}
