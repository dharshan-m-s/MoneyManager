package com.moneymanager.app.ui.accountedit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.moneymanager.app.data.local.dao.AccountDao
import com.moneymanager.app.data.local.db.MoneyManagerDatabase
import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.data.repository.AccountRepository
import com.moneymanager.app.data.repository.AccountingService
import com.moneymanager.app.data.repository.BackupManager
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.domain.model.AccountTypeCatalog
import com.moneymanager.app.domain.model.AccountTypeFormSpec
import com.moneymanager.app.domain.model.AccountTypeMetadata
import com.moneymanager.app.domain.model.AccountTypeMetadataCodec
import com.moneymanager.app.domain.model.BusinessPersonal
import com.moneymanager.app.domain.model.InstitutionCatalog
import com.moneymanager.app.domain.model.Money
import com.moneymanager.app.ui.accounts.BankAccountLinkMode
import kotlinx.coroutines.flow.MutableStateFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AccountEditState(
    val accountId: Long? = null,
    val nickname: String = "",
    val institutionName: String = "",
    val sourceAccountId: String = "",
    /** The type the user is choosing. May differ from [originalAccountType] before saving. */
    val accountType: AccountType = AccountType.BANK,
    /** The type persisted when the editor opened; used to detect a real type migration. */
    val originalAccountType: AccountType = AccountType.BANK,
    val businessPersonal: BusinessPersonal = BusinessPersonal.PERSONAL,
    val currentBalance: String = "",
    /** Informational engine-derived balance, shown alongside the editable checkpoint. */
    val calculatedBalance: String = "",
    val manualBalanceEnabled: Boolean = false,
    /** True only after the user actually types a new balance. Merely opening the editor, or
     *  editing the name/status fields, must never replace the existing checkpoint. */
    val balanceDirty: Boolean = false,
    val manualModeDirty: Boolean = false,
    val manualModeWasEnabled: Boolean = false,
    val saving: Boolean = false,
    val active: Boolean = true,
    val hide: Boolean = false,
    val hideTransactions: Boolean = false,
    /** Structured, type-specific fields stored in metadataJson. */
    val metadata: AccountTypeMetadata = AccountTypeMetadata(),
    /** Selectable bank owners for a linked debit card or prepaid funding source. */
    val bankOptions: List<AccountEntity> = emptyList(),
    val bankAccountMode: BankAccountLinkMode = BankAccountLinkMode.NONE,
    val parentBankId: Long? = null,
    /** Prepaid funding bank. Distinct from parentAccountId so the prepaid keeps its own balance. */
    val fundingBankId: Long? = null,
    /** Archived rows stay out of normal edits until explicitly restored. */
    val archived: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null,
    val deleted: Boolean = false,
    val deleteBlockedMessage: String? = null
)

@HiltViewModel
class AccountEditViewModel @Inject constructor(
    private val accountDao: AccountDao,
    private val accountingService: AccountingService,
    private val backupManager: BackupManager,
    private val database: MoneyManagerDatabase,
    private val accountRepository: AccountRepository
) : ViewModel() {
    private val _state = MutableStateFlow(AccountEditState())
    val state: StateFlow<AccountEditState> = _state

    fun load(id: Long) {
        viewModelScope.launch {
            val a = accountDao.findById(id) ?: run { _state.value = _state.value.copy(error = "Account not found"); return@launch }
            // A linked debit card has no balance of its own: its parent bank owns the money and
            // the checkpoint. Editing the card's balance therefore edits the parent's checkpoint.
            val checkpointTarget = a.parentAccountId?.let { accountDao.findById(it) } ?: a
            // The derived (engine) balance is shown next to the editable checkpoint so the user
            // can see how the ledger value differs from their reconciliation. Movement values
            // for cards are the outstanding, but this editor only handles cash-like balances.
            val derived = accountingService.derivedBalancesFor(checkpointTarget).autoBalanceMinorUnits
            val metadata = AccountTypeMetadataCodec.decode(a.metadataJson)
            val fundingBankId = metadata.fundingBankAccountId.toLongOrNull()
            val linkedBankId = if (a.accountType == AccountType.PREPAID_CARD) fundingBankId else a.parentAccountId
            _state.value = AccountEditState(
                accountId = a.id,
                nickname = a.nickname,
                institutionName = InstitutionCatalog.resolve(a.institutionName),
                sourceAccountId = a.sourceAccountId,
                accountType = a.accountType,
                originalAccountType = a.accountType,
                businessPersonal = a.businessPersonal,
                metadata = metadata,
                bankAccountMode = if (linkedBankId == null) BankAccountLinkMode.NONE else BankAccountLinkMode.EXISTING,
                parentBankId = a.parentAccountId,
                fundingBankId = fundingBankId,
                archived = a.deleted,
                // Show the EFFECTIVE current balance, never the older checkpoint value. The
                // checkpoint is an offset applied to the ledger; the effective balance already
                // includes every movement after (and around) that checkpoint.
                currentBalance = Money(checkpointTarget.currentBalanceMinorUnits).toBigDecimal().stripTrailingZeros().toPlainString(),
                calculatedBalance = Money(derived).toBigDecimal().stripTrailingZeros().toPlainString(),
                manualBalanceEnabled = checkpointTarget.manualBalanceOverrideMinorUnits != null,
                manualModeWasEnabled = checkpointTarget.manualBalanceOverrideMinorUnits != null,
                balanceDirty = false,
                manualModeDirty = false,
                active = a.active,
                hide = a.hide,
                hideTransactions = a.hideAccountTxns
            )
            // Loaded regardless of the persisted type: the user may switch this account to a
            // linked debit or prepaid card, which needs the bank picker to be ready immediately.
            accountDao.observeByType(AccountType.BANK).collect { banks ->
                _state.value = _state.value.copy(
                    bankOptions = banks.filter { it.active && !it.deleted && !it.hide }
                )
            }
        }
    }
    fun nickname(v: String) { _state.value = _state.value.copy(nickname = v) }
    fun institutionName(v: String) {
        _state.value = _state.value.copy(institutionName = InstitutionCatalog.resolve(v), error = null)
    }
    fun sourceAccountId(v: String) { _state.value = _state.value.copy(sourceAccountId = v) }
    fun businessPersonal(v: BusinessPersonal) { _state.value = _state.value.copy(businessPersonal = v) }

    /**
     * Chooses the type this account should have when saved. Existing balances and transactions
     * are kept; saving reclassifies them under the new type so transfers and reports keep
     * pointing at the same account row. Type-specific links that no longer apply are cleared so
     * a bank/debit link from the old type cannot leak into the new one.
     */
    fun accountType(v: AccountType) {
        val current = _state.value
        if (current.accountType == v) return
        // Keep BOTH link fields while the editor is open. The save path persists only the link
        // belonging to the chosen type, so toggling Prepaid -> Wallet -> Prepaid (or Debit ->
        // Wallet -> Debit) restores the original link instead of silently dropping it.
        val relevantLink = when (v) {
            AccountType.DEBIT_CARD -> current.parentBankId
            AccountType.PREPAID_CARD -> current.fundingBankId
            else -> null
        }
        _state.value = current.copy(
            accountType = v,
            bankAccountMode = if (relevantLink == null) BankAccountLinkMode.NONE else BankAccountLinkMode.EXISTING,
            error = null
        )
    }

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
    fun clearBankLink() {
        _state.value = _state.value.copy(
            bankAccountMode = BankAccountLinkMode.NONE,
            parentBankId = null,
            fundingBankId = null,
            error = null
        )
    }
    fun parentBankId(value: Long?) {
        _state.value = _state.value.copy(
            bankAccountMode = if (value == null) BankAccountLinkMode.NONE else BankAccountLinkMode.EXISTING,
            parentBankId = value,
            fundingBankId = null,
            error = null
        )
    }
    fun fundingBankId(value: Long?) {
        _state.value = _state.value.copy(
            bankAccountMode = if (value == null) BankAccountLinkMode.NONE else BankAccountLinkMode.EXISTING,
            fundingBankId = value,
            parentBankId = null,
            error = null
        )
    }
    fun currentBalance(v: String) { _state.value = _state.value.copy(currentBalance = v, balanceDirty = true) }
    fun manualBalanceEnabled(v: Boolean) {
        _state.value = _state.value.copy(manualBalanceEnabled = v, manualModeDirty = true)
    }
    fun active(v: Boolean) { _state.value = _state.value.copy(active = v) }
    fun hide(v: Boolean) { _state.value = _state.value.copy(hide = v) }
    fun hideTransactions(v: Boolean) { _state.value = _state.value.copy(hideTransactions = v) }
    fun save() {
        viewModelScope.launch {
            val s = _state.value
            if (s.saving) return@launch
            val id = s.accountId ?: return@launch
            val a = accountDao.findById(id) ?: run {
                _state.value = s.copy(error = "Account not found")
                return@launch
            }
            // The type the user chose is the target of this save. Balances and transactions are
            // kept; recalculation below reclassifies them under the chosen type.
            val targetType = s.accountType
            val targetParentId = if (targetType == AccountType.DEBIT_CARD) s.parentBankId else null
            // A linked debit card spends from its parent bank, so the manual balance belongs to
            // the parent. The card row itself remains only a labelled view of the same balance.
            // Resolve the parent from the CHOSEN type so converting a card back to an ordinary
            // account stops writing the old bank's checkpoint.
            val checkpointTarget = targetParentId?.let { accountDao.findById(it) } ?: a
            val supportsManualBalance = AccountTypeCatalog.supportsManualBalance(targetType)
            val manualEnabled = supportsManualBalance && s.manualBalanceEnabled

            // Explicitly turning manual mode off is the ONLY action that discards a durable
            // checkpoint. Every other save - a name/institution/visibility edit, or a change of
            // account type - preserves the existing checkpoint columns untouched, so a metadata
            // edit can never silently destroy the user's reconciliation.
            val manualTurnedOff = s.manualModeDirty && !s.manualBalanceEnabled
            val shouldWriteCheckpoint = manualEnabled &&
                (s.balanceDirty || s.manualModeDirty || !s.manualModeWasEnabled)
            val entered = if (shouldWriteCheckpoint) {
                runCatching { Money.fromRupees(java.math.BigDecimal(s.currentBalance.trim())).minorUnits }
                    .getOrElse {
                        _state.value = s.copy(error = "Invalid current balance")
                        return@launch
                    }
            } else null

            val sourceId = s.sourceAccountId.ifBlank { a.sourceAccountId }
            val duplicate = accountDao.findBySourceAccountId(sourceId)
            if (duplicate != null && duplicate.id != a.id) {
                _state.value = s.copy(error = "Another account already uses this Account ID")
                return@launch
            }

            if (AccountTypeFormSpec.institutionRequired(targetType) && s.institutionName.isBlank()) {
                _state.value = s.copy(error = "Choose ${AccountTypeFormSpec.institutionLabel(targetType).lowercase()}")
                return@launch
            }
            if (targetType == AccountType.DEBIT_CARD || targetType == AccountType.PREPAID_CARD) {
                // Imported cards may predate last-four metadata. Preserve them; only validate a
                // value the user actually entered in this form. When the type is changing, the
                // new card identity is a required field, so an empty value is rejected.
                if (s.metadata.cardLast4.isNotBlank() && s.metadata.cardLast4.length != 4) {
                    _state.value = s.copy(error = "Enter exactly the last 4 digits of the card")
                    return@launch
                }
                if (targetType != a.accountType) {
                    for (field in AccountTypeFormSpec.fields(targetType).filter { it.required }) {
                        val value = when (field.key) {
                            "cardLast4" -> s.metadata.cardLast4
                            else -> ""
                        }
                        if (value.isBlank()) {
                            _state.value = s.copy(error = "Enter ${field.label.lowercase()}")
                            return@launch
                        }
                    }
                }
            }
            val newDebitLink = targetType == AccountType.DEBIT_CARD && s.parentBankId != null &&
                (a.accountType != AccountType.DEBIT_CARD || s.parentBankId != a.parentAccountId)
            if (newDebitLink) {
                // Only a NEW link must be checked against the live picker. An unchanged legacy
                // link must keep editing normally even if its bank is currently hidden/archived.
                val parent = s.bankOptions.firstOrNull { it.id == s.parentBankId }
                if (parent == null || !InstitutionCatalog.sameFamily(parent.institutionName, s.institutionName)) {
                    _state.value = s.copy(error = "Choose an active ${s.institutionName} account for this card")
                    return@launch
                }
            }
            val previousFundingId = AccountTypeMetadataCodec.decode(a.metadataJson)
                .fundingBankAccountId.toLongOrNull()
            val newPrepaidLink = targetType == AccountType.PREPAID_CARD && s.fundingBankId != null &&
                s.fundingBankId != previousFundingId
            if (newPrepaidLink && s.bankOptions.none { it.id == s.fundingBankId }) {
                _state.value = s.copy(error = "Choose an active funding bank account")
                return@launch
            }

            val derived = accountingService.derivedBalancesFor(checkpointTarget).autoBalanceMinorUnits
            val now = System.currentTimeMillis()
            // The entered amount is a live reconciliation checkpoint, not an invented opening
            // transaction. It is stored as an offset against the derived ledger balance so later
            // (including backdated) movements apply exactly once.
            val override = when {
                manualTurnedOff -> null
                shouldWriteCheckpoint -> entered
                else -> checkpointTarget.manualBalanceOverrideMinorUnits
            }
            val overrideAt = when {
                manualTurnedOff -> null
                shouldWriteCheckpoint -> now
                else -> checkpointTarget.manualBalanceOverrideAtEpochMillis
            }
            val adjustment = when {
                manualTurnedOff -> null
                shouldWriteCheckpoint -> com.moneymanager.app.domain.accounting.AccountingEngine
                    .checkpointAdjustment(entered!!, derived)
                else -> checkpointTarget.manualBalanceAdjustmentMinorUnits
            }
            // Turning manual mode off returns to the engine-derived balance, so the interaction
            // checkpoint becomes that derived value (and existing effects are rebased below).
            val interactionCheckpoint = when {
                manualTurnedOff -> derived
                shouldWriteCheckpoint -> entered
                else -> null
            }
            val becomingCreditCard = targetType == AccountType.CREDIT_CARD && a.accountType != AccountType.CREDIT_CARD
            // Only the chosen type's linkage survives. Switching away from a card must not leave
            // a stale parent link that would keep merging this account into another ledger.
            // Card identity and any funding-bank link survive a temporary move to another type.
            // Only the chosen type writes the link it owns, so moving Prepaid -> Wallet ->
            // Prepaid restores the same funding bank instead of forgetting it after one hop.
            val metadataToSave = when (targetType) {
                AccountType.PREPAID_CARD -> s.metadata.copy(
                    fundingBankAccountId = s.fundingBankId?.toString().orEmpty()
                )
                else -> s.metadata
            }
            val updated = a.copy(
                nickname = s.nickname.ifBlank { s.institutionName.ifBlank { a.institutionName } },
                institutionName = s.institutionName.ifBlank { a.institutionName },
                sourceAccountId = sourceId,
                accountType = targetType,
                businessPersonal = s.businessPersonal,
                metadataJson = AccountTypeMetadataCodec.encode(metadataToSave),
                parentAccountId = targetParentId,
                // Converting an existing balance into a credit card carries the only figure the
                // account has across as the payable outstanding; the card form then lets the
                // user adjust the limit/cycle and correct it.
                outstandingMinorUnits = if (becomingCreditCard) {
                    a.outstandingMinorUnits ?: a.currentBalanceMinorUnits
                } else a.outstandingMinorUnits,
                interactionOutstandingCheckpointMinorUnits = if (becomingCreditCard) {
                    a.outstandingMinorUnits ?: a.currentBalanceMinorUnits
                } else a.interactionOutstandingCheckpointMinorUnits,
                // An archived row can never be resurrected into active=1/deleted=1 by a metadata
                // edit; it must be restored explicitly first.
                active = if (a.deleted) false else s.active,
                hide = if (a.deleted) true else s.hide,
                hideAccountTxns = s.hideTransactions,
                manualBalanceOverrideMinorUnits = if (checkpointTarget.id == a.id) override else null,
                manualBalanceOverrideAtEpochMillis = if (checkpointTarget.id == a.id) overrideAt else null,
                manualBalanceAdjustmentMinorUnits = if (checkpointTarget.id == a.id) adjustment else null,
                interactionBalanceCheckpointMinorUnits = if (checkpointTarget.id == a.id) {
                    interactionCheckpoint ?: a.interactionBalanceCheckpointMinorUnits
                } else a.interactionBalanceCheckpointMinorUnits,
                updatedAtEpochMillis = now
            )
            val updatedCheckpoint = if (checkpointTarget.id == a.id) null else checkpointTarget.copy(
                manualBalanceOverrideMinorUnits = override,
                manualBalanceOverrideAtEpochMillis = overrideAt,
                manualBalanceAdjustmentMinorUnits = adjustment,
                interactionBalanceCheckpointMinorUnits = interactionCheckpoint
                    ?: checkpointTarget.interactionBalanceCheckpointMinorUnits,
                updatedAtEpochMillis = now
            )
            _state.value = s.copy(saving = true, error = null)
            try {
                // The metadata/checkpoint write and the derived-balance recalculation must commit
                // together: a crash between them would otherwise leave the checkpoint stored but
                // currentBalanceMinorUnits stale until the next recalculation.
                database.withTransaction {
                    // Turning manual mode off must rebase the ledger effects onto the derived
                    // balance before the null override is persisted.
                    if (manualTurnedOff) {
                        accountingService.establishBalanceCheckpoint(checkpointTarget.id, derived)
                    }
                    accountDao.update(updated)
                    if (updatedCheckpoint != null) accountDao.update(updatedCheckpoint)
                    if (shouldWriteCheckpoint && entered != null) {
                        accountingService.establishBalanceCheckpoint(checkpointTarget.id, entered)
                    }
                    val parentChanged = a.parentAccountId != updated.parentAccountId
                    if (parentChanged) accountingService.preserveExistingLinkedBalances()
                    val affected = setOf(updated.id) +
                        (if (updatedCheckpoint != null) setOf(updatedCheckpoint.id) else emptySet()) +
                        setOfNotNull(a.parentAccountId, updated.parentAccountId)
                    accountingService.recalculateAccounts(affected)
                }
                _state.value = _state.value.copy(saved = true, saving = false, error = null)
                backupManager.scheduleAfterWrite()
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    saved = false,
                    saving = false,
                    error = "Could not save: ${e.message ?: "unknown error"}"
                )
            }
        }
    }

    fun restore() {
        val id = _state.value.accountId ?: return
        viewModelScope.launch {
            accountRepository.restoreAccount(id).onSuccess {
                load(id)
                checkDelete()
            }.onFailure { error ->
                _state.value = _state.value.copy(error = error.message ?: "Could not restore account")
            }
        }
    }

    fun checkDelete() {
        viewModelScope.launch {
            val id = _state.value.accountId ?: return@launch
            val check = accountRepository.checkDeletion(id)
            _state.value = _state.value.copy(deleteBlockedMessage = if (!check.canDelete) check.reason else null)
        }
    }

    fun delete() {
        viewModelScope.launch {
            val id = _state.value.accountId ?: return@launch
            _state.value = _state.value.copy(saving = true, error = null)
            val result = accountRepository.deleteAccountSafely(id)
            result.onSuccess {
                _state.value = _state.value.copy(saving = false, deleted = true, error = null)
            }.onFailure { e ->
                _state.value = _state.value.copy(saving = false, error = e.message ?: "Could not delete account")
            }
        }
    }
}
