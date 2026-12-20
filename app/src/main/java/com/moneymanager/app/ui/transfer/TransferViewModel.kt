package com.moneymanager.app.ui.transfer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneymanager.app.data.local.dao.AccountDao
import com.moneymanager.app.data.local.dao.CategoryDao
import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.data.local.entity.CategoryEntity
import com.moneymanager.app.data.repository.TransactionRepository
import com.moneymanager.app.domain.model.Money
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

data class TransferUiState(
    val accounts: List<AccountEntity> = emptyList(),
    val expenseCategories: List<CategoryEntity> = emptyList(),
    val fromAccountId: Long? = null,
    val toAccountId: Long? = null,
    val amountText: String = "",
    val feeText: String = "",
    val feeCategoryId: Long? = null,
    val notes: String = "",
    val error: String? = null,
    val saving: Boolean = false,
    val saved: Boolean = false
)

@HiltViewModel
class TransferViewModel @Inject constructor(
    accountDao: AccountDao,
    categoryDao: CategoryDao,
    private val transactionRepository: TransactionRepository
) : ViewModel() {

    private val _ui = MutableStateFlow(TransferUiState())
    val ui: StateFlow<TransferUiState> = _ui

    init {
        viewModelScope.launch {
            categoryDao.observeByKind("EXPENSE").collect { categories ->
                val current = _ui.value
                val selection = current.feeCategoryId?.takeIf { id -> categories.any { it.id == id } }
                    ?: categories.firstOrNull { it.name.equals("GST", ignoreCase = true) }?.id
                    ?: categories.firstOrNull { it.name.equals("Others", ignoreCase = true) }?.id
                    ?: categories.firstOrNull()?.id
                _ui.value = current.copy(expenseCategories = categories, feeCategoryId = selection)
            }
        }
    }

    init {
        viewModelScope.launch {
            accountDao.observeSelectable().collect { accounts ->
                val selectedTo = _ui.value.toAccountId?.takeIf { id -> accounts.any { it.id == id } }
                    ?: accounts.getOrNull(1)?.id
                    ?: accounts.firstOrNull()?.id
                val selectedFrom = _ui.value.fromAccountId?.takeIf { id ->
                    id != selectedTo && accounts.any { it.id == id }
                } ?: accounts.firstOrNull { it.id != selectedTo }?.id
                _ui.value = _ui.value.copy(
                    accounts = accounts,
                    fromAccountId = selectedFrom,
                    toAccountId = selectedTo
                )
            }
        }
    }

    /**
     * Pre-selects the destination, e.g. when the user taps "Pay this card". The source is
     * chosen as the first account that is not the destination, so the two sides can never
     * start out identical.
     */
    fun preselectDestination(accountId: Long) {
        val current = _ui.value
        if (current.toAccountId == accountId) return
        val from = current.fromAccountId?.takeIf { it != accountId }
            ?: current.accounts.firstOrNull { it.id != accountId }?.id
        _ui.value = current.copy(toAccountId = accountId, fromAccountId = from)
    }

    fun onFromSelected(id: Long) { _ui.value = _ui.value.copy(fromAccountId = id) }
    fun onToSelected(id: Long) { _ui.value = _ui.value.copy(toAccountId = id) }
    fun onAmountChange(text: String) { _ui.value = _ui.value.copy(amountText = text) }
    fun onFeeChange(text: String) { _ui.value = _ui.value.copy(feeText = text, error = null) }
    fun onFeeCategorySelected(id: Long?) { _ui.value = _ui.value.copy(feeCategoryId = id) }
    fun onNotesChange(text: String) { _ui.value = _ui.value.copy(notes = text) }

    fun save() {
        val s = _ui.value
        // A rapid double tap must not create two transfer pairs. Ignore every submit once one is
        // in flight or already completed.
        if (s.saving || s.saved) return
        val amount = runCatching { BigDecimal(s.amountText.trim()) }.getOrNull()
        if (amount == null || amount.signum() <= 0) {
            _ui.value = s.copy(error = "Enter a valid amount"); return
        }
        val feeAmount = s.feeText.trim().takeIf { it.isNotBlank() }?.let { runCatching { BigDecimal(it) }.getOrNull() }
        if (feeAmount != null && feeAmount.signum() < 0) {
            _ui.value = s.copy(error = "Fee cannot be negative"); return
        }
        val fee = feeAmount?.takeIf { it.signum() > 0 }?.let { Money.fromRupees(it) }
        val from = s.fromAccountId
        val to = s.toAccountId
        if (from == null || to == null) {
            _ui.value = s.copy(error = "Select both accounts"); return
        }
        if (from == to) {
            _ui.value = s.copy(error = "Source and destination must be different accounts"); return
        }
        _ui.value = s.copy(saving = true, error = null)
        viewModelScope.launch {
            runCatching {
                transactionRepository.createTransfer(
                    occurredAtEpochMillis = System.currentTimeMillis(),
                    fromAccountId = from,
                    toAccountId = to,
                    amount = Money.fromRupees(amount),
                    notes = s.notes.ifBlank { null },
                    fee = fee,
                    feeCategoryId = if (fee != null) s.feeCategoryId else null
                )
            }.onSuccess {
                _ui.value = _ui.value.copy(saved = true, saving = false)
            }.onFailure { e ->
                _ui.value = _ui.value.copy(
                    saving = false,
                    error = e.message ?: "Could not save the transfer"
                )
            }
        }
    }
}
