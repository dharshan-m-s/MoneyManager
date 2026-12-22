package com.moneymanager.app.ui.transactionedit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneymanager.app.data.local.dao.AccountDao
import com.moneymanager.app.data.local.dao.CategoryDao
import com.moneymanager.app.data.local.dao.TransactionDao
import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.data.local.entity.CategoryEntity
import com.moneymanager.app.data.local.entity.TransactionAttachmentEntity
import com.moneymanager.app.data.repository.AttachmentRepository
import com.moneymanager.app.data.repository.TransactionRepository
import com.moneymanager.app.domain.model.Money
import com.moneymanager.app.domain.model.PaymentType
import com.moneymanager.app.domain.model.TxnSubType
import com.moneymanager.app.domain.reporting.isTransferLeg
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.ZoneId
import javax.inject.Inject

data class TransactionEditUiState(
    val transactionId: Long = -1,
    val loaded: Boolean = false,
    val saving: Boolean = false,
    val saved: Boolean = false,
    /** Transfers keep their paired legs intact; amount and date apply to BOTH legs (the
     *  repository mirrors them), while category, direction and account stay managed by the
     *  transfer itself. Per-leg facts - merchant, payment method, notes - edit in place. */
    val isTransfer: Boolean = false,
    /** Either leg is a credit-card bill payment: its amount belongs to the bill-payment model
     *  (section 3), so the amount field is read-only here and the repository rejects changes. */
    val isBillPaymentPair: Boolean = false,
    /** Fee-aware transfer: the optional extra charge recorded as a separate expense. */
    val feeText: String = "",
    val feeCategoryId: Long? = null,
    /** Loaded fee category, used to tell an untouched value from an explicit "No category". */
    val originalFeeCategoryId: Long? = null,
    val isFeeAwareTransfer: Boolean = false,
    /** Shared transfer endpoints. Both legs stay linked; changing either re-points the pair. */
    val sourceAccountId: Long = -1,
    val destinationAccountId: Long = -1,
    val originalSourceAccountId: Long = -1,
    val originalDestinationAccountId: Long = -1,
    val isIncome: Boolean = false,
    val originalIsIncome: Boolean = false,
    val amount: String = "",
    val epochMillis: Long? = null,
    val merchant: String = "",
    val notes: String = "",
    val categoryId: Long? = null,
    val accountId: Long = -1,
    val paymentType: PaymentType = PaymentType.NONE,
    val reimbursable: Boolean = false,
    val includeInStatistics: Boolean = true,
    val amountError: String? = null,
    val dateError: String? = null,
    val accountError: String? = null,
    val error: String? = null
)

/** Payment methods offered when editing. "Unspecified" replaces the raw NULL/NONE sentinels. */
val editablePaymentTypes: List<PaymentType> = listOf(
    PaymentType.CASH,
    PaymentType.UPI,
    PaymentType.CREDIT_CARD,
    PaymentType.DEBIT_CARD,
    PaymentType.NETBANKING,
    PaymentType.ONLINE_TRANSFER,
    PaymentType.IMPS,
    PaymentType.CHEQUE,
    PaymentType.PREPAID_CARD,
    PaymentType.NONE
)

private val editZone = ZoneId.of("Asia/Kolkata")

@HiltViewModel
class TransactionEditViewModel @Inject constructor(
    private val transactionDao: TransactionDao,
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao,
    private val transactionRepository: TransactionRepository,
    val attachmentRepository: AttachmentRepository
) : ViewModel() {

    private val _ui = MutableStateFlow(TransactionEditUiState())
    val ui: StateFlow<TransactionEditUiState> = _ui

    /** Includes hidden categories so an existing transaction keeps showing its real, inactive
     *  category (flagged in the selector) instead of silently appearing uncategorised. */
    val categories: StateFlow<List<CategoryEntity>> = categoryDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * The account a transaction already belongs to, even when inactive. Historical edits must
     * show the real account (clearly marked) instead of a blank field that invites recreating it.
     */
    private val originalAccount = MutableStateFlow<AccountEntity?>(null)
    val originalAccountName: StateFlow<String?> = originalAccount
        .map { account ->
            account?.takeIf { !it.active }?.let { acc ->
                val name = acc.nickname.ifBlank { acc.institutionName }
                "$name (inactive account)"
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Only live, visible accounts can be chosen for a NEW write. The transaction's own
     *  historical account is appended even when archived/hidden so its edit screen never shows a
     *  blank owner. */
    val accounts: StateFlow<List<AccountEntity>> = combine(
        accountDao.observeSelectable(),
        originalAccount
    ) { selectable, original ->
        if (original != null && selectable.none { it.id == original.id }) {
            selectable + original
        } else {
            selectable
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun attachmentsFor(id: Long): Flow<List<TransactionAttachmentEntity>> =
        attachmentRepository.observeForTransaction(id)

    fun load(id: Long) {
        viewModelScope.launch {
            val txn = transactionDao.findById(id) ?: return@launch
            // Investment/loan principal movements use transfer ledger subtypes but are single-sided
            // account events. Only a genuine linked transfer (or card bill-payment pair) gets
            // transfer-pair editing, fee syncing and paired account fields.
            val isTransfer = isTransferLeg(txn) && txn.linkedTransferTransactionId != null
            val peer = if (isTransfer) txn.linkedTransferTransactionId?.let { transactionDao.findById(it) } else null
            val isBillPaymentPair = txn.isCreditCardBillPayment || txn.paysOffAccountId != null ||
                peer?.isCreditCardBillPayment == true || (peer != null && peer.paysOffAccountId != null)
            val outLeg = when {
                isTransfer && txn.txnSubType == TxnSubType.TRANSFER_OUT -> txn
                isTransfer && peer?.txnSubType == TxnSubType.TRANSFER_OUT -> peer
                else -> null
            }
            val inLeg = when {
                isTransfer && txn.txnSubType == TxnSubType.TRANSFER_IN -> txn
                isTransfer && peer?.txnSubType == TxnSubType.TRANSFER_IN -> peer
                else -> null
            }
            val feeRow = outLeg?.let { transactionDao.findTransferFeeFor(it.id) }
            val feeText = feeRow?.let {
                Money(kotlin.math.abs(it.debitMinorUnits - it.creditMinorUnits)).toBigDecimal().stripTrailingZeros().toPlainString()
            }.orEmpty()
            val sourceAccountId = outLeg?.accountId ?: txn.accountId
            val destinationAccountId = inLeg?.accountId ?: peer?.accountId ?: txn.accountId
            val isIncome = txn.creditMinorUnits != 0L && txn.debitMinorUnits == 0L
            originalAccount.value = accountDao.findById(txn.accountId)
            _ui.value = TransactionEditUiState(
                transactionId = txn.id,
                amount = Money(if (isIncome) txn.creditMinorUnits else txn.debitMinorUnits)
                    .abs()
                    .toBigDecimal()
                    .stripTrailingZeros()
                    .toPlainString(),
                epochMillis = txn.occurredAtEpochMillis,
                merchant = txn.merchantReceiverSender.orEmpty(),
                notes = txn.notes.orEmpty(),
                categoryId = txn.categoryId,
                accountId = txn.accountId,
                paymentType = txn.paymentType.takeIf { it in editablePaymentTypes } ?: PaymentType.NONE,
                reimbursable = txn.reimbursable,
                includeInStatistics = txn.includeInStatistics,
                isTransfer = isTransfer,
                isBillPaymentPair = isBillPaymentPair,
                feeText = feeText,
                feeCategoryId = feeRow?.categoryId,
                originalFeeCategoryId = feeRow?.categoryId,
                isFeeAwareTransfer = feeRow != null,
                sourceAccountId = sourceAccountId,
                destinationAccountId = destinationAccountId,
                originalSourceAccountId = sourceAccountId,
                originalDestinationAccountId = destinationAccountId,
                isIncome = isIncome,
                originalIsIncome = isIncome,
                loaded = true
            )
        }
    }

    fun onField(update: TransactionEditUiState.() -> TransactionEditUiState) {
        val previous = _ui.value
        val next = previous.update()
        // Clear a field-level error as soon as the user changes that field.
        _ui.value = next.copy(
            amountError = if (next.amount != previous.amount) null else next.amountError,
            dateError = if (next.epochMillis != previous.epochMillis) null else next.dateError,
            accountError = if (next.accountId != previous.accountId) null else next.accountError,
            error = null
        )
    }

    fun save() {
        val s = _ui.value
        val amountValue = runCatching { Money.fromRupees(BigDecimal(s.amount.trim())) }.getOrNull()
        val amountError = when {
            s.amount.isBlank() -> "Enter an amount"
            amountValue == null -> "Enter a valid number"
            amountValue.minorUnits <= 0L -> "Amount must be greater than zero"
            else -> null
        }
        val dateError = if (s.epochMillis == null) "Choose a date" else null
        val accountError = when {
            !s.isTransfer -> if (s.accountId < 0) "Choose an account" else null
            s.sourceAccountId < 0 || s.destinationAccountId < 0 -> "Choose both a source and a destination account"
            s.sourceAccountId == s.destinationAccountId -> "Source and destination must be different accounts"
            else -> null
        }
        val notLoadedError = if (!s.loaded || s.transactionId <= 0L) "Transaction is not ready to save yet" else null
        if (amountError != null || dateError != null || accountError != null || notLoadedError != null) {
            _ui.value = s.copy(
                amountError = amountError,
                dateError = dateError,
                accountError = accountError,
                error = notLoadedError
            )
            return
        }
        _ui.value = s.copy(saving = true, error = null)
        viewModelScope.launch {
            try {
                transactionRepository.updateEditableTransaction(
                    transactionId = s.transactionId,
                    // Pair-level fact: the repository mirrors the amount to BOTH legs of a
                    // plain transfer. A credit-card bill payment never sends one - the field is
                    // read-only there and the amount stays owned by the bill-payment model.
                    amount = if (s.isBillPaymentPair) null else amountValue,
                    merchantReceiverSender = s.merchant.trim(),
                    notes = s.notes.trim(),
                    reimbursable = s.reimbursable,
                    includeInStatistics = s.includeInStatistics,
                    categoryId = if (s.isTransfer) null else s.categoryId,
                    // The edit form's Clear category button is an explicit removal, not an
                    // untouched field — and it must never reclassify the row as a transfer.
                    clearCategory = !s.isTransfer && s.categoryId == null,
                    occurredAtEpochMillis = s.epochMillis,
                    accountId = if (s.isTransfer) null else s.accountId,
                    transferFromAccountId = if (s.isTransfer && s.sourceAccountId != s.originalSourceAccountId) s.sourceAccountId else null,
                    transferToAccountId = if (s.isTransfer && s.destinationAccountId != s.originalDestinationAccountId) s.destinationAccountId else null,
                    paymentType = s.paymentType,
                    isIncome = if (s.isTransfer || s.isIncome == s.originalIsIncome) null else s.isIncome,
                    transferFee = if (s.isTransfer) runCatching { Money.fromRupees(BigDecimal(s.feeText.trim())) }.getOrNull() else null,
                    feeCategoryId = if (s.isTransfer) s.feeCategoryId else null,
                    // A cleared picker is a real edit; an untouched null was never a category.
                    clearFeeCategory = s.isTransfer && s.originalFeeCategoryId != null && s.feeCategoryId == null,
                    updateTransferFee = s.isTransfer
                )
                _ui.value = _ui.value.copy(saving = false, saved = true)
            } catch (e: Exception) {
                _ui.value = _ui.value.copy(
                    saving = false,
                    error = "Could not save: ${e.message ?: "unknown error"}"
                )
            }
        }
    }

}
