package com.moneymanager.app.ui.transactiondetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneymanager.app.data.local.dao.AccountDao
import com.moneymanager.app.data.local.dao.BillDao
import com.moneymanager.app.data.local.dao.CategoryDao
import com.moneymanager.app.data.local.dao.TransactionDao
import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.data.local.entity.CategoryEntity
import com.moneymanager.app.data.local.entity.TransactionAttachmentEntity
import com.moneymanager.app.data.local.entity.TransactionEntity
import com.moneymanager.app.data.repository.AttachmentRepository
import com.moneymanager.app.data.repository.TransactionRepository
import com.moneymanager.app.domain.model.Money
import com.moneymanager.app.domain.transfer.TransferFeeMetadata
import com.moneymanager.app.domain.model.TxnSubType
import com.moneymanager.app.domain.reporting.isTransferLeg
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TransactionDetailUiState(
    val txn: TransactionEntity? = null,
    val account: AccountEntity? = null,
    val category: CategoryEntity? = null,
    /** Human-readable name of the account whose outstanding a credit-card bill payment settles. */
    val paidOffAccountName: String? = null,
    val billPaymentMarker: String? = null,
    /** Shared logical transfer facts resolved from both linked ledger legs. */
    val transferSourceName: String? = null,
    val transferDestinationName: String? = null,
    val transferAmount: Money? = null,
    val transferFee: Money? = null,
    val transferFeeCategoryName: String? = null,
    val transferTotalDebit: Money? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val deleted: Boolean = false
)

@HiltViewModel
class TransactionDetailViewModel @Inject constructor(
    private val transactionDao: TransactionDao,
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao,
    private val billDao: BillDao,
    private val transactionRepository: TransactionRepository,
    val attachmentRepository: AttachmentRepository
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    fun stateFor(id: Long): Flow<TransactionDetailUiState> =
        transactionDao.observeById(id).flatMapLatest { txn ->
            flow {
                if (txn == null) {
                    emit(TransactionDetailUiState(loading = false, error = "This transaction no longer exists."))
                } else {
                    val paidOffName = txn.paysOffAccountId?.let { accountId ->
                        accountDao.findById(accountId)?.let { it.nickname.ifBlank { it.institutionName } }
                    }
                    val billMarker = runCatching { billDao.findByPaymentTransactionId(txn.id) }.getOrNull()?.let {
                        "Settles a bill payment"
                    }
                    val isLinkedTransfer = isTransferLeg(txn)
                    val peer = if (isLinkedTransfer) txn.linkedTransferTransactionId?.let { transactionDao.findById(it) } else null
                    val outLeg = when {
                        isLinkedTransfer && txn.txnSubType == TxnSubType.TRANSFER_OUT -> txn
                        isLinkedTransfer && peer?.txnSubType == TxnSubType.TRANSFER_OUT -> peer
                        else -> null
                    }
                    val inLeg = when {
                        isLinkedTransfer && txn.txnSubType == TxnSubType.TRANSFER_IN -> txn
                        isLinkedTransfer && peer?.txnSubType == TxnSubType.TRANSFER_IN -> peer
                        else -> null
                    }
                    val transferAmount = outLeg?.let { Money(kotlin.math.abs(it.debitMinorUnits)) }
                    val feeRow = outLeg?.let { transactionDao.findTransferFeeFor(it.id) }
                    val feeAmount = feeRow?.let { Money(kotlin.math.abs(it.debitMinorUnits - it.creditMinorUnits)) }
                    val feeCategoryName = feeRow?.categoryId?.let { categoryDao.findById(it)?.name }
                        ?: feeRow?.rawCategoryName?.takeIf { it.isNotBlank() }
                    emit(
                        TransactionDetailUiState(
                            txn = txn,
                            account = accountDao.findById(txn.accountId),
                            category = txn.categoryId?.let { categoryDao.findById(it) },
                            paidOffAccountName = paidOffName,
                            billPaymentMarker = billMarker,
                            transferSourceName = outLeg?.accountId?.let { accountDao.findById(it) }
                                ?.let { it.nickname.ifBlank { it.institutionName } },
                            transferDestinationName = inLeg?.accountId?.let { accountDao.findById(it) }
                                ?.let { it.nickname.ifBlank { it.institutionName } },
                            transferAmount = transferAmount,
                            transferFee = feeAmount,
                            transferFeeCategoryName = feeCategoryName,
                            transferTotalDebit = transferAmount?.let { amount -> Money(amount.minorUnits + (feeAmount?.minorUnits ?: 0L)) },
                            loading = false
                        )
                    )
                }
            }
        }

    fun attachmentsFor(transactionId: Long): Flow<List<TransactionAttachmentEntity>> =
        attachmentRepository.observeForTransaction(transactionId)

    /** Delete result state, observed by the screen so navigation back only happens on success
     *  and a failure is surfaced instead of silently pretending the row was removed. */
    private val _deleteState = kotlinx.coroutines.flow.MutableStateFlow(DeleteState())
    val deleteState: kotlinx.coroutines.flow.StateFlow<DeleteState> = _deleteState

    data class DeleteState(val deleting: Boolean = false, val deleted: Boolean = false, val error: String? = null)

    fun delete(id: Long) {
        if (_deleteState.value.deleting) return
        viewModelScope.launch {
            _deleteState.value = DeleteState(deleting = true)
            runCatching { transactionRepository.deleteTransaction(id) }
                .onSuccess { _deleteState.value = DeleteState(deleted = true) }
                .onFailure { e ->
                    _deleteState.value = DeleteState(
                        error = "Could not delete: ${e.message ?: "unknown error"}"
                    )
                }
        }
    }
}
