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
import com.moneymanager.app.domain.model.InstitutionCatalog
import com.moneymanager.app.domain.model.Money
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject

/** How a card relates to a real bank account. Issuer selection alone never creates an account. */
enum class BankAccountLinkMode { NONE, EXISTING, CREATE_NEW }

data class TypedAccountCreateState(
    /** Null until an explicit typed Add button supplies the type. Never inferred from text. */
    val accountType: AccountType? = null,
    val nickname: String = "",
    val institutionName: String = "",
    val reference: String = "",
    val openingBalance: String = "0",
    val businessPersonal: BusinessPersonal = BusinessPersonal.PERSONAL,
    val metadata: AccountTypeMetadata = AccountTypeMetadata(),
    val bankAccountMode: BankAccountLinkMode = BankAccountLinkMode.NONE,
    val parentBankId: Long? = null,
    val newBankAccountNumber: String = "",
    val newBankAccountName: String = "",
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
    fun institutionName(value: String) {
        _state.value = _state.value.copy(institutionName = InstitutionCatalog.resolve(value))
    }
    fun reference(value: String) { _state.value = _state.value.copy(reference = value) }
    fun openingBalance(value: String) { _state.value = _state.value.copy(openingBalance = value) }
    fun businessPersonal(value: BusinessPersonal) { _state.value = _state.value.copy(businessPersonal = value) }

    fun bankAccountMode(value: BankAccountLinkMode) {
        _state.value = _state.value.copy(
            bankAccountMode = value,
            parentBankId = if (value == BankAccountLinkMode.EXISTING) _state.value.parentBankId else null,
            error = null
        )
    }
    fun parentBankId(value: Long?) {
        _state.value = _state.value.copy(
            bankAccountMode = if (value == null) BankAccountLinkMode.NONE else BankAccountLinkMode.EXISTING,
            parentBankId = value,
            error = null
        )
    }
    fun newBankAccountNumber(value: String) {
        _state.value = _state.value.copy(newBankAccountNumber = value.filter(Char::isDigit).take(16))
    }
    fun newBankAccountName(value: String) { _state.value = _state.value.copy(newBankAccountName = value.take(60)) }

    fun metadata(fieldKey: String, value: String) {
        val current = _state.value.metadata
        val updated = when (fieldKey) {
            "cardLast4" -> current.copy(cardLast4 = value.filter(Char::isDigit).take(4))
            "expiry" -> current.copy(expiry = value.take(5))
            "holding" -> current.copy(holding = value.take(120))
            "loanReference" -> current.copy(loanReference = value.take(80))
            "interestRate" -> current.copy(interestRate = value.filter { it.isDigit() || it == '.' }.take(8))
            "dueDateLabel" -> current.copy(dueDateLabel = value.take(40))
            "accountNumberLast4" -> current.copy(accountNumberLast4 = value.filter(Char::isDigit).take(4))
            "fundingBankAccountId" -> current.copy(fundingBankAccountId = value.filter(Char::isDigit))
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
        if (AccountTypeFormSpec.institutionRequired(type) && s.institutionName.isBlank()) {
            _state.value = s.copy(error = "Choose ${AccountTypeFormSpec.institutionLabel(type).lowercase()}")
            return
        }
        if (AccountTypeFormSpec.referenceRequired(type) && s.reference.isBlank()) {
            _state.value = s.copy(error = "Enter ${AccountTypeFormSpec.referenceLabel(type).lowercase()}")
            return
        }
        for (field in AccountTypeFormSpec.fields(type).filter { it.required }) {
            val value = when (field.key) {
                "cardLast4" -> s.metadata.cardLast4
                "expiry" -> s.metadata.expiry
                "holding" -> s.metadata.holding
                "loanReference" -> s.metadata.loanReference
                "interestRate" -> s.metadata.interestRate
                "dueDateLabel" -> s.metadata.dueDateLabel
                else -> ""
            }
            if (value.isBlank()) {
                _state.value = s.copy(error = "Enter ${field.label.lowercase()}")
                return
            }
            if (field.key == "cardLast4" && value.length != 4) {
                _state.value = s.copy(error = "Enter exactly the last 4 digits of the card")
                return
            }
        }
        // A partially typed optional card number is still not a valid identity.
        if ((type == AccountType.DEBIT_CARD || type == AccountType.PREPAID_CARD) &&
            s.metadata.cardLast4.isNotBlank() && s.metadata.cardLast4.length != 4
        ) {
            _state.value = s.copy(error = "Enter exactly the last 4 digits of the card")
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

        val mode = s.bankAccountMode
        if (type == AccountType.PREPAID_CARD && mode == BankAccountLinkMode.CREATE_NEW) {
            _state.value = s.copy(error = "Choosing a prepaid issuer does not create a bank account")
            return
        }
        if (mode == BankAccountLinkMode.EXISTING) {
            val parent = s.bankOptions.firstOrNull { it.id == s.parentBankId }
            if (parent == null) {
                _state.value = s.copy(error = "Choose an active bank account to link")
                return
            }
            if (type == AccountType.DEBIT_CARD && s.institutionName.isNotBlank() &&
                !InstitutionCatalog.sameFamily(parent.institutionName, s.institutionName)
            ) {
                _state.value = s.copy(error = "Choose a ${s.institutionName} account for this card")
                return
            }
        }
        if (type == AccountType.DEBIT_CARD && mode == BankAccountLinkMode.CREATE_NEW &&
            s.newBankAccountNumber.filter(Char::isDigit).length < 4
        ) {
            _state.value = s.copy(error = "Enter the last 4 digits of the new bank account")
            return
        }

        _state.value = s.copy(saving = true, error = null)
        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()
                val cardSuffix = digitsSuffix(s.metadata.cardLast4, 4)
                val accountSuffix = when (type) {
                    AccountType.DEBIT_CARD, AccountType.PREPAID_CARD -> cardSuffix
                    else -> sourceSuffix(type, s.reference)
                }
                val sourceId = "${AccountTypeFormSpec.typePrefix(type)}-$accountSuffix-" +
                    UUID.randomUUID().toString().take(8).uppercase()
                val storedMetadata = s.metadata.copy(
                    accountNumberLast4 = if (type == AccountType.BANK) {
                        s.reference.filter(Char::isDigit).takeLast(4)
                    } else if (type == AccountType.DEBIT_CARD && mode == BankAccountLinkMode.CREATE_NEW) {
                        s.newBankAccountNumber.filter(Char::isDigit).takeLast(4)
                    } else {
                        ""
                    },
                    fundingBankAccountId = if (type == AccountType.PREPAID_CARD &&
                        mode == BankAccountLinkMode.EXISTING
                    ) s.parentBankId?.toString().orEmpty() else ""
                )
                val isLinkedChild = type == AccountType.DEBIT_CARD && mode != BankAccountLinkMode.NONE
                // A linked debit card is only a spending view of its bank. The bank owns the
                // money/checkpoint, so the child starts from zero rather than a second balance.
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
                    interactionBalanceCheckpointMinorUnits = initialBalance,
                    parentAccountId = if (type == AccountType.DEBIT_CARD) {
                        if (mode == BankAccountLinkMode.EXISTING) s.parentBankId else null
                    } else null,
                    manualBalanceOverrideMinorUnits = checkpointAt?.let { initialBalance },
                    manualBalanceOverrideAtEpochMillis = checkpointAt,
                    manualBalanceAdjustmentMinorUnits = checkpointAt?.let {
                        AccountingEngine.checkpointAdjustment(initialBalance, 0L)
                    },
                    metadataJson = AccountTypeMetadataCodec.encode(storedMetadata),
                    active = true,
                    createdAtEpochMillis = now,
                    updatedAtEpochMillis = now
                )

                var createdParentId: Long? = null
                database.withTransaction {
                    if (type == AccountType.DEBIT_CARD && mode == BankAccountLinkMode.CREATE_NEW) {
                        val newBankSuffix = s.newBankAccountNumber.filter(Char::isDigit).takeLast(4)
                        createdParentId = accountDao.insert(
                            AccountEntity(
                                sourceAccountId = "BANK-$newBankSuffix-" +
                                    UUID.randomUUID().toString().take(8).uppercase(),
                                institutionName = s.institutionName.trim(),
                                nickname = s.newBankAccountName.trim().ifBlank { "${s.institutionName.trim()} account" },
                                accountType = AccountType.BANK,
                                businessPersonal = s.businessPersonal,
                                openingBalanceMinorUnits = amount,
                                currentBalanceMinorUnits = amount,
                                interactionBalanceCheckpointMinorUnits = amount,
                                manualBalanceOverrideMinorUnits = amount.takeIf { it != 0L },
                                manualBalanceOverrideAtEpochMillis = now.takeIf { amount != 0L },
                                manualBalanceAdjustmentMinorUnits = amount.takeIf { it != 0L }?.let {
                                    AccountingEngine.checkpointAdjustment(it, 0L)
                                },
                                metadataJson = AccountTypeMetadataCodec.encode(
                                    AccountTypeMetadata(accountNumberLast4 = newBankSuffix)
                                ),
                                active = true,
                                createdAtEpochMillis = now,
                                updatedAtEpochMillis = now
                            )
                        )
                    }
                    val id = accountDao.insert(account.copy(
                        parentAccountId = createdParentId ?: account.parentAccountId
                    ))
                    val linkedParent = createdParentId ?: s.parentBankId.takeIf {
                        type == AccountType.DEBIT_CARD && mode == BankAccountLinkMode.EXISTING
                    }
                    if (linkedParent != null) {
                        accountingService.recalculateAccounts(setOf(id, linkedParent))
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

    private fun digitsSuffix(value: String, length: Int): String =
        value.filter(Char::isDigit).takeLast(length).ifBlank { "0000" }
}
