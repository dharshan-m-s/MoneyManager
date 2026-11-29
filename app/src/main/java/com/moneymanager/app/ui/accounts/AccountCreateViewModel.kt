package com.moneymanager.app.ui.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.moneymanager.app.data.local.dao.AccountDao
import com.moneymanager.app.data.local.db.MoneyManagerDatabase
import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.data.repository.AccountingService
import com.moneymanager.app.data.repository.BackupManager
import com.moneymanager.app.domain.accounting.AccountingEngine
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.domain.model.AccountTypeFormSpec
import com.moneymanager.app.domain.model.AccountTypeMetadata
import com.moneymanager.app.domain.model.AccountTypeMetadataCodec
import com.moneymanager.app.domain.model.BusinessPersonal
import com.moneymanager.app.domain.model.Money
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject

data class TypedAccountCreateState(
    /** Null until an explicit typed Add button supplies the type. Never inferred from text. */
    val accountType: AccountType? = null,
    val nickname: String = "",
    val institutionName: String = "",
    val reference: String = "",
    val openingBalance: String = "0",
    val businessPersonal: BusinessPersonal = BusinessPersonal.PERSONAL,
    val metadata: AccountTypeMetadata = AccountTypeMetadata(),
    val parentBankId: Long? = null,
    val bankOptions: List<AccountEntity> = emptyList(),
    val saving: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null
)

/**
 * Creation form for every user-creatable [AccountType] except CREDIT_CARD, which keeps its own
 * billing/limit form. The type is supplied by navigation and persisted unchanged on the new row;
 * no bank-name or institution-text inference is used anywhere in this path.
 */
@HiltViewModel
class AccountCreateViewModel @Inject constructor(
    private val accountDao: AccountDao,
    private val database: MoneyManagerDatabase,
    private val accountingService: AccountingService,
    private val backupManager: BackupManager
) : ViewModel() {
    private val _state = MutableStateFlow(TypedAccountCreateState())
    val state: StateFlow<TypedAccountCreateState> = _state

    fun initialize(accountType: AccountType) {
        if (!AccountTypeFormSpec.supportsCreation(accountType)) {
            _state.value = _state.value.copy(
                error = when (accountType) {
                    AccountType.CREDIT_CARD -> "Use the credit card form to add a credit card"
                    else -> "This account type cannot be created"
                }
            )
            return
        }
        _state.value = TypedAccountCreateState(
            accountType = accountType,
            nickname = if (accountType == AccountType.CASH) "Cash" else "",
            institutionName = if (accountType == AccountType.CASH) "Cash" else "",
            openingBalance = "0",
            error = null
        )
        viewModelScope.launch {
            accountDao.observeByType(AccountType.BANK).collect { banks ->
                _state.value = _state.value.copy(
                    bankOptions = banks.filter { it.active && !it.deleted && !it.hide }
                )
            }
        }
    }

    fun nickname(value: String) { _state.value = _state.value.copy(nickname = value) }
    fun institutionName(value: String) { _state.value = _state.value.copy(institutionName = value) }
    fun reference(value: String) { _state.value = _state.value.copy(reference = value) }
    fun openingBalance(value: String) { _state.value = _state.value.copy(openingBalance = value) }
    fun businessPersonal(value: BusinessPersonal) { _state.value = _state.value.copy(businessPersonal = value) }
    fun parentBankId(value: Long?) { _state.value = _state.value.copy(parentBankId = value) }

    fun metadata(fieldKey: String, value: String) {
        val current = _state.value.metadata
        val updated = when (fieldKey) {
            "cardLast4" -> current.copy(cardLast4 = value.filter(Char::isDigit).take(4))
            "expiry" -> current.copy(expiry = value.take(5))
            "holding" -> current.copy(holding = value.take(120))
            "loanReference" -> current.copy(loanReference = value.take(80))
            "interestRate" -> current.copy(interestRate = value.filter { it.isDigit() || it == '.' }.take(8))
            "dueDateLabel" -> current.copy(dueDateLabel = value.take(40))
            else -> current
        }
        _state.value = _state.value.copy(metadata = updated)
    }

    fun save() {
        val s = _state.value
        if (s.saving || s.saved) return
        val type = s.accountType
        if (type == null || !AccountTypeFormSpec.supportsCreation(type)) {
            _state.value = s.copy(error = "Choose an account type first")
            return
        }
        if (AccountTypeFormSpec.showInstitution(type) && s.institutionName.isBlank()) {
            _state.value = s.copy(error = "Enter ${AccountTypeFormSpec.institutionLabel(type).lowercase()}")
            return
        }
        if (AccountTypeFormSpec.referenceRequired(type) && s.reference.isBlank()) {
            _state.value = s.copy(error = "Enter ${AccountTypeFormSpec.referenceLabel(type).lowercase()}")
            return
        }
        val amount = runCatching { Money.fromRupees(BigDecimal(s.openingBalance.trim().ifBlank { "0" })).minorUnits }
            .getOrElse {
                _state.value = s.copy(error = "Invalid opening balance")
                return
            }
        if (amount < 0L) {
            _state.value = s.copy(error = "Enter a zero or positive balance")
            return
        }
        val parentId = s.parentBankId
        if (type == AccountType.DEBIT_CARD && parentId != null &&
            s.bankOptions.none { it.id == parentId }
        ) {
            _state.value = s.copy(error = "Choose an active bank account to link")
            return
        }

        _state.value = s.copy(saving = true, error = null)
        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()
                val sourceId = "${AccountTypeFormSpec.typePrefix(type)}-${sourceSuffix(type, s.reference)}-" +
                    UUID.randomUUID().toString().take(8).uppercase()
                // A linked debit card is only a spending view of its bank. The bank owns the
                // money/checkpoint, so the child starts from zero rather than a second balance.
                val isLinkedChild = type == AccountType.DEBIT_CARD && parentId != null
                val initialBalance = if (isLinkedChild) 0L else amount
                // An app-native opening balance is the account's initial reconciliation point.
                // The engine derives a fresh account's ledger balance as zero, so store the
                // offset explicitly or the first recalculation would throw the user's number away.
                val checkpointAt = now.takeIf { !isLinkedChild && initialBalance != 0L }
                val account = AccountEntity(
                    sourceAccountId = sourceId,
                    institutionName = if (AccountTypeFormSpec.showInstitution(type)) {
                        s.institutionName.trim()
                    } else {
                        "Cash"
                    },
                    nickname = s.nickname.trim().ifBlank {
                        s.institutionName.trim().ifBlank { AccountTypeFormSpec.institutionLabel(type) }
                    },
                    accountType = type,
                    businessPersonal = s.businessPersonal,
                    openingBalanceMinorUnits = initialBalance,
                    currentBalanceMinorUnits = initialBalance,
                    parentAccountId = if (type == AccountType.DEBIT_CARD) parentId else null,
                    manualBalanceOverrideMinorUnits = checkpointAt?.let { initialBalance },
                    manualBalanceOverrideAtEpochMillis = checkpointAt,
                    manualBalanceAdjustmentMinorUnits = checkpointAt?.let {
                        AccountingEngine.checkpointAdjustment(initialBalance, 0L)
                    },
                    metadataJson = AccountTypeMetadataCodec.encode(s.metadata),
                    active = true,
                    createdAtEpochMillis = now,
                    updatedAtEpochMillis = now
                )
                database.withTransaction {
                    val id = accountDao.insert(account)
                    if (parentId != null) {
                        accountingService.preserveExistingLinkedBalances()
                        accountingService.recalculateAccounts(setOf(id, parentId))
                    } else {
                        accountingService.recalculateAccounts(setOf(id))
                    }
                }
                backupManager.scheduleAfterWrite()
                _state.value = _state.value.copy(saving = false, saved = true, error = null)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    saving = false,
                    error = e.message ?: "Could not save account"
                )
            }
        }
    }

    private fun sourceSuffix(type: AccountType, reference: String): String {
        val digits = reference.filter(Char::isDigit).takeLast(4)
        if (digits.length == 4) return digits
        return reference.filter { it.isLetterOrDigit() }.uppercase().take(6).ifBlank { "0000" }
    }
}
