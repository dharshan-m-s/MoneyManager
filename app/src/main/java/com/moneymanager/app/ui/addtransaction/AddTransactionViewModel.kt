package com.moneymanager.app.ui.addtransaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneymanager.app.data.local.dao.AccountDao
import com.moneymanager.app.data.local.dao.CategoryDao
import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.data.local.entity.CategoryEntity
import com.moneymanager.app.data.local.entity.CategoryKind
import com.moneymanager.app.data.repository.AccountRepository
import com.moneymanager.app.data.repository.AttachmentRepository
import com.moneymanager.app.data.repository.NewTransactionInput
import com.moneymanager.app.data.repository.PendingAttachment
import com.moneymanager.app.data.repository.TransactionRepository
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.domain.model.BusinessPersonal
import com.moneymanager.app.domain.model.Money
import com.moneymanager.app.domain.model.PaymentType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

/** Identifies the transaction-entry route and its fixed money direction. Account entries always
 * arrive with an account context; cash entries resolve their dedicated cash account. */
enum class AddTransactionEntryPoint { ACCOUNT_INCOME, ACCOUNT_SPEND, CASH_INCOME, CASH_SPEND }

data class AddTransactionUiState(
    val isIncome: Boolean = true,
    /** Cash entries are bound to the single app-owned Cash account and are NOT allowed to pick
     *  a bank account. Drives the read-only "Cash" card in place of the account picker. */
    val isCash: Boolean = false,
    /** "Spend ON/OFF" / "Income ON/OFF" - whether this entry counts toward the app's spend
     *  (or income) totals. Defaults to ON. This is NOT an income/expense type switch: the
     *  income/spend type is fixed by which FAB opened the screen. */
    val includeInStatistics: Boolean = true,
    val amountText: String = "",
    /** The actual occurrence date/time the user chose. Defaults to now, but is never silently
     *  replaced at save time. */
    val occurredAtEpochMillis: Long = System.currentTimeMillis(),
    val merchant: String = "",
    val selectedCategoryId: Long? = null,
    val selectedAccountId: Long? = null,
    val businessPersonal: BusinessPersonal = BusinessPersonal.PERSONAL,
    val reimbursable: Boolean = false,
    val notes: String = "",
    val categories: List<CategoryEntity> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
    /** Bills staged before save; committed to the new transaction id once it exists. */
    val pendingAttachments: List<PendingAttachment> = emptyList(),
    val saved: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class AddTransactionViewModel @Inject constructor(
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao,
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
    val attachmentRepository: AttachmentRepository
) : ViewModel() {

    private val _ui = MutableStateFlow(AddTransactionUiState())
    val ui: StateFlow<AddTransactionUiState> = _ui

    /** The entry key already initialized. Re-composition after visiting the category picker
     *  must not reset a date/time (or any other field) the user already chose. */
    private var initializedFor: Pair<AddTransactionEntryPoint, Long?>? = null

    fun initialize(entryPoint: AddTransactionEntryPoint, preselectedAccountId: Long?) {
        val key = entryPoint to preselectedAccountId
        if (initializedFor == key) return
        initializedFor = key
        val previousPending = _ui.value.pendingAttachments
        val isIncome = entryPoint == AddTransactionEntryPoint.ACCOUNT_INCOME || entryPoint == AddTransactionEntryPoint.CASH_INCOME
        val isCash = entryPoint == AddTransactionEntryPoint.CASH_INCOME || entryPoint == AddTransactionEntryPoint.CASH_SPEND
        _ui.value = _ui.value.copy(
            isIncome = isIncome,
            isCash = isCash,
            occurredAtEpochMillis = System.currentTimeMillis(),
            // Cash entries never pick an account: leave selection null here and resolve the
            // canonical Cash account asynchronously so the UI can show it while it loads.
            selectedAccountId = if (isCash) null else preselectedAccountId,
            pendingAttachments = emptyList(),
            error = null,
            saved = false
        )
        if (previousPending.isNotEmpty()) {
            viewModelScope.launch { previousPending.forEach { attachmentRepository.discard(it) } }
        }

        viewModelScope.launch {
            // For cash, the paying/receiving account is the single app-owned Cash account. We
            // create it on demand so a fresh install can record cash entries immediately, and we
            // never let the user choose a bank account instead.
            val cashAccount = if (isCash) accountRepository.ensureCashAccount() else null
            val accountFlow: Flow<List<AccountEntity>> = if (isCash) {
                if (cashAccount != null) {
                    accountDao.observeById(cashAccount.id).map { listOfNotNull(it) }
                } else {
                    flowOf(emptyList())
                }
            } else {
                accountDao.observeSelectable()
            }
            combine(
                categoryDao.observeAll(),
                accountFlow
            ) { cats, accts0 -> cats to if (isCash) accts0 else accts0.filter { it.accountType != AccountType.CASH } }
                .collect { (cats, accts) ->
                    val relevantCats = cats.filter {
                        it.kind == CategoryKind.BOTH || it.kind == (if (isIncome) CategoryKind.INCOME else CategoryKind.EXPENSE)
                    }
                    _ui.value = _ui.value.copy(
                        categories = relevantCats,
                        accounts = accts,
                        selectedAccountId = if (isCash) {
                            cashAccount?.id ?: accts.firstOrNull { it.accountType == AccountType.CASH }?.id
                        } else {
                            _ui.value.selectedAccountId?.takeIf { id -> accts.any { it.id == id } }
                                ?: accts.firstOrNull()?.id
                        }
                    )
                }
        }
    }

    fun onAmountChange(text: String) { _ui.value = _ui.value.copy(amountText = text) }
    fun onOccurredAtChange(epochMillis: Long) {
        if (epochMillis > 0L) _ui.value = _ui.value.copy(occurredAtEpochMillis = epochMillis)
    }
    fun onMerchantChange(text: String) { _ui.value = _ui.value.copy(merchant = text) }
    fun onCategorySelected(id: Long) { _ui.value = _ui.value.copy(selectedCategoryId = id) }
    fun onCategoryCleared() { _ui.value = _ui.value.copy(selectedCategoryId = null) }

    /** Lets the user change the paying/receiving account without leaving the form. */
    fun onAccountSelected(id: Long) { _ui.value = _ui.value.copy(selectedAccountId = id) }
    fun onIncludeInStatisticsToggle(v: Boolean) { _ui.value = _ui.value.copy(includeInStatistics = v) }
    fun onBusinessPersonalToggle(bp: BusinessPersonal) { _ui.value = _ui.value.copy(businessPersonal = bp) }
    fun onReimbursableToggle(v: Boolean) { _ui.value = _ui.value.copy(reimbursable = v) }
    fun onNotesChange(text: String) { _ui.value = _ui.value.copy(notes = text) }

    /** Records a bill that was staged (camera or gallery) before this transaction was saved. */
    fun onAttachmentStaged(pending: PendingAttachment) {
        _ui.value = _ui.value.copy(pendingAttachments = _ui.value.pendingAttachments + pending, error = null)
    }

    /** Removes a staged bill; the backing file is deleted asynchronously. */
    fun onAttachmentRemoved(pending: PendingAttachment) {
        _ui.value = _ui.value.copy(pendingAttachments = _ui.value.pendingAttachments - pending)
        viewModelScope.launch { attachmentRepository.discard(pending) }
    }

    override fun onCleared() {
        // Files staged by a form the user abandoned must not accumulate in private storage.
        _ui.value.pendingAttachments.forEach { pending ->
            runCatching { attachmentRepository.absoluteFile(pending).delete() }
        }
        super.onCleared()
    }

    fun save(entryPoint: AddTransactionEntryPoint) {
        val s = _ui.value
        if (s.saving || s.saved) return
        val amount = runCatching { BigDecimal(s.amountText.trim()) }.getOrNull()
        if (amount == null || amount.signum() <= 0) {
            _ui.value = s.copy(error = "Enter a valid amount")
            return
        }
        val isCash = entryPoint == AddTransactionEntryPoint.CASH_INCOME || entryPoint == AddTransactionEntryPoint.CASH_SPEND
        val selectedCategory = s.categories.firstOrNull { it.id == s.selectedCategoryId }
        if (s.occurredAtEpochMillis <= 0L) {
            _ui.value = s.copy(error = "Choose a valid transaction date")
            return
        }
        if (!isCash) {
            val accountId = s.selectedAccountId
            if (accountId == null || s.accounts.none { it.id == accountId }) {
                _ui.value = s.copy(error = "This transaction needs an account. Go back and choose an account first.")
                return
            }
        }

        _ui.value = s.copy(saving = true, error = null)
        viewModelScope.launch {
            runCatching {
                // Cash always binds to the app-owned Cash account. Resolve/create it at save time
                // so a save is never blocked just because the picker had not finished loading.
                val accountId = if (isCash) {
                    accountRepository.ensureCashAccount().id
                } else {
                    s.selectedAccountId!!
                }
                val transactionId = transactionRepository.addTransaction(
                    NewTransactionInput(
                        occurredAtEpochMillis = s.occurredAtEpochMillis,
                        accountId = accountId,
                        categoryId = s.selectedCategoryId,
                        rawCategoryName = selectedCategory?.name,
                        merchantReceiverSender = s.merchant.ifBlank { null },
                        amount = Money.fromRupees(amount),
                        isIncome = s.isIncome,
                        paymentType = if (isCash) PaymentType.CASH else PaymentType.NETBANKING,
                        businessPersonal = s.businessPersonal,
                        notes = s.notes.ifBlank { null },
                        reimbursable = s.reimbursable,
                        includeInStatistics = s.includeInStatistics
                    )
                )
                if (s.pendingAttachments.isNotEmpty()) {
                    // The transaction already exists, so a bill failure must never make the user
                    // save again (and create a duplicate). Attach best-effort and clear the list
                    // so a later ViewModel cleanup cannot delete committed files.
                    runCatching { attachmentRepository.commit(transactionId, s.pendingAttachments) }
                    _ui.value = _ui.value.copy(pendingAttachments = emptyList())
                }
            }.onSuccess {
                _ui.value = _ui.value.copy(saved = true, saving = false)
            }.onFailure { error ->
                _ui.value = _ui.value.copy(
                    saving = false,
                    error = error.message ?: "Could not save the transaction"
                )
            }
        }
    }
}
