package com.moneymanager.app.ui.creditcardform

import timber.log.Timber
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.moneymanager.app.data.local.dao.AccountDao
import com.moneymanager.app.data.local.dao.BillDao
import com.moneymanager.app.data.local.db.MoneyManagerDatabase
import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.data.local.entity.BillEntity
import com.moneymanager.app.data.local.entity.BillerType
import com.moneymanager.app.data.local.entity.BillingCycle
import com.moneymanager.app.data.repository.AccountRepository
import com.moneymanager.app.data.repository.AccountingService
import com.moneymanager.app.data.repository.BackupManager
import com.moneymanager.app.data.repository.CreditCardBillingService
import com.moneymanager.app.data.repository.CreditCardStatementService
import com.moneymanager.app.data.repository.TransactionRepository
import com.moneymanager.app.domain.accounting.AccountingEngine
import com.moneymanager.app.domain.billing.BillRecurrenceService
import com.moneymanager.app.domain.billing.BillSchedule
import com.moneymanager.app.domain.billing.CreditCardEstimateMetadata
import com.moneymanager.app.domain.billing.CreditCardStatement
import com.moneymanager.app.domain.model.AccountType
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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject

data class CreditCardFormState(
    val editingAccountId: Long? = null,
    val loaded: Boolean = true,
    val billerName: String = "",
    val cardNumber: String = "",
    val nickname: String = "",
    val outstanding: String = "",
    /** True only after the user deliberately edits the outstanding field. Reopening and saving
     *  the card for another reason must not reset the durable outstanding checkpoint. */
    val outstandingEdited: Boolean = false,
    val creditLimit: String = "",
    /** True only after the user deliberately edits the limit field. It becomes a durable
     *  override so a later recalculation cannot re-derive the limit from statement
     *  snapshots and throw the user's number away. */
    val creditLimitEdited: Boolean = false,
    val billingCycleStartDay: Int = 1,
    val billingCycleSet: Boolean = true,
    val billingCycleStartDateEpochMillis: Long? = nextBillingCycleStartDate(1, System.currentTimeMillis()),
    /** The due date of the card's next statement. It is DERIVED from the billing cycle (the
     *  statement closes at the end of the cycle and falls due a fixed credit period later)
     *  until the user picks one of their own. */
    val dueDateEpochMillis: Long? = CreditCardStatement.defaultDueDate(1, System.currentTimeMillis()),
    /** True only when the user picks a new due date; preserves a 31st anchor when the loaded
     *  occurrence happens to be clamped to 28 February. */
    val dueDateEdited: Boolean = false,
    /** Auto-calculated purchases in the cycle after the statement due above. */
    val billAmount: String = "",
    val estimateEdited: Boolean = false,
    /** The statement due for the current payable cycle; users may confirm the issuer's value. */
    val currentStatement: String = "",
    val currentCycleLabel: String = "",
    val nextCycleLabel: String = "",
    val statementDueEdited: Boolean = false,
    val autoPay: Boolean = false,
    val inactive: Boolean = false,
    val hideAccount: Boolean = false,
    val isBusiness: Boolean = false,
    val autoGenerateBills: Boolean = true,
    val billerNameError: String? = null,
    val cardNumberError: String? = null,
    val outstandingError: String? = null,
    val statementDueError: String? = null,
    val creditLimitError: String? = null,
    val billAmountError: String? = null,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val deleted: Boolean = false,
    /** Archived cards stay visible through their restore screen; status edits alone never revive them. */
    val archived: Boolean = false,
    val error: String? = null,
    val deleteBlockedMessage: String? = null
) {
    val maskedNumber: String
        get() {
            val digits = cardNumber.filter { it.isDigit() }
            val last4 = when {
                digits.length >= 4 -> digits.takeLast(4)
                digits.isNotEmpty() -> digits
                else -> null
            }
            return last4?.let { "•••• $it" } ?: "No number yet"
        }
}

private val dueDateZone = ZoneId.of("Asia/Kolkata")
private val formDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy")

private fun nextBillingCycleStartDate(day: Int, now: Long): Long {
    val today = Instant.ofEpochMilli(now).atZone(dueDateZone).toLocalDate()
    fun dateIn(month: java.time.YearMonth) = month.atDay(day.coerceAtMost(month.lengthOfMonth()))
    val thisMonth = dateIn(java.time.YearMonth.from(today))
    val next = if (thisMonth.isBefore(today)) dateIn(java.time.YearMonth.from(today).plusMonths(1)) else thisMonth
    return next.atStartOfDay(dueDateZone).toInstant().toEpochMilli()
}

@HiltViewModel
class CreditCardFormViewModel @Inject constructor(
    private val accountDao: AccountDao,
    private val billDao: BillDao,
    private val transactionRepository: TransactionRepository,
    private val accountingService: AccountingService,
    private val billRecurrenceService: BillRecurrenceService,
    private val creditCardStatementService: CreditCardStatementService,
    private val creditCardBillingService: CreditCardBillingService,
    private val backupManager: BackupManager,
    private val accountRepository: AccountRepository,
    private val database: MoneyManagerDatabase
) : ViewModel() {

    private val _ui = MutableStateFlow(CreditCardFormState())
    val ui: StateFlow<CreditCardFormState> = _ui

    fun loadForEdit(accountId: Long) {
        viewModelScope.launch {
            val account = accountDao.findById(accountId) ?: run {
                _ui.value = _ui.value.copy(error = "This card no longer exists")
                return@launch
            }
            if (account.accountType != AccountType.CREDIT_CARD) {
                // A route/deep link to a non-card id must never let card billing fields overwrite
                // a bank, loan or investment row.
                _ui.value = _ui.value.copy(
                    editingAccountId = null,
                    error = "That account is not a credit card"
                )
                return@launch
            }
            val linkedBill = billDao.findByLinkedAccountId(account.id)
            val cycleStartDay = account.billingCycleStartDay ?: 1
            val now = System.currentTimeMillis()
            val storedLast4 = AccountTypeMetadataCodec.decode(account.metadataJson).cardLast4
                .filter(Char::isDigit)
            val legacyLast4 = if (storedLast4.length == 4) {
                storedLast4
            } else {
                account.sourceAccountId.filter(Char::isDigit).takeLast(4)
            }
            val nextDue = linkedBill?.nextDueDateEpochMillis
                ?: account.dueDate
                ?: CreditCardStatement.defaultDueDate(cycleStartDay, now)
            // The calculated row is the statement the NEXT due date settles, not the card's
            // whole running outstanding. Once a cycle has closed this freezes at the ledger
            // prefix inside that cycle, so purchases from the following cycle cannot inflate
            // the amount the user is about to pay.
            val statement = creditCardStatementService.statementDueFor(account, nextDue, now)
                ?: creditCardStatementService.currentStatementMinorUnits(account)
            // Show next-cycle activity separately from the closed statement being paid. A value
            // the user typed for this occurrence is authoritative until that occurrence is paid
            // or the bill rolls to the next one.
            val estimate = if (linkedBill != null &&
                CreditCardEstimateMetadata.isManualFor(account, nextDue)
            ) {
                linkedBill.estimatedAmountMinorUnits
            } else {
                creditCardStatementService.nextCycleEstimate(account, nextDue, now)
            }
            val settledCycle = CreditCardStatement.cycleSettledByDueDate(cycleStartDay, nextDue)
            val nextCycle = AccountingEngine.billingCycleWindowFor(
                cycleStartDay,
                settledCycle.endExclusive,
                CreditCardStatement.zone
            )
            _ui.value = CreditCardFormState(
                editingAccountId = account.id,
                billerName = InstitutionCatalog.resolve(account.institutionName),
                cardNumber = legacyLast4,
                nickname = account.nickname,
                outstanding = account.outstandingMinorUnits?.let { plain(Money(it)) }.orEmpty(),
                outstandingEdited = false,
                creditLimit = (account.creditLimitOverrideMinorUnits ?: account.creditLimitMinorUnits)
                    ?.let { plain(Money(it)) }.orEmpty(),
                creditLimitEdited = false,
                billingCycleStartDay = cycleStartDay,
                billingCycleSet = account.billingCycleStartDay != null,
                billingCycleStartDateEpochMillis = account.billingCycleStartDay?.let {
                    nextBillingCycleStartDate(it, now)
                },
                dueDateEpochMillis = nextDue,
                dueDateEdited = false,
                billAmount = plain(Money(estimate)),
                estimateEdited = false,
                currentStatement = plain(Money(statement)),
                currentCycleLabel = settledCycle.label,
                nextCycleLabel = nextCycle.label,
                statementDueEdited = false,
                autoPay = account.autoPay,
                autoGenerateBills = linkedBill?.autoGenerateBills ?: true,
                inactive = !account.active,
                hideAccount = account.hide,
                archived = account.deleted,
                isBusiness = account.businessPersonal == BusinessPersonal.BUSINESS
            )
            recomputeDeleteBlockedMessage()
        }
    }

    fun onField(update: CreditCardFormState.() -> CreditCardFormState) {
        _ui.value = _ui.value.update().also { state ->
            _ui.value = state.copy(
                billerNameError = state.billerNameError?.takeIf { state.billerName == _ui.value.billerName },
                cardNumberError = state.cardNumberError?.takeIf { state.cardNumber == _ui.value.cardNumber },
                outstandingError = state.outstandingError?.takeIf { state.outstanding == _ui.value.outstanding },
                statementDueError = state.statementDueError?.takeIf { state.currentStatement == _ui.value.currentStatement },
                creditLimitError = state.creditLimitError?.takeIf { state.creditLimit == _ui.value.creditLimit },
                billAmountError = state.billAmountError?.takeIf { state.billAmount == _ui.value.billAmount },
                deleteBlockedMessage = null,
                error = null
            )
        }
    }

    /** Issuer is always an explicit directory choice (or an explicit custom entry). */
    fun issuer(name: String) = onField { copy(billerName = InstitutionCatalog.resolve(name)) }

    fun onBillingCycleStartDateChange(epochMillis: Long) = onField {
        val day = Instant.ofEpochMilli(epochMillis).atZone(dueDateZone).dayOfMonth
        val next = copy(
            billingCycleStartDay = day,
            billingCycleSet = true,
            billingCycleStartDateEpochMillis = epochMillis
        )
        if (next.dueDateEdited) next
        else next.copy(
            dueDateEpochMillis = CreditCardStatement.defaultDueDate(
                day,
                System.currentTimeMillis()
            )
        )
    }

    fun onDueDateChange(epochMillis: Long) = onField { copy(dueDateEpochMillis = epochMillis, dueDateEdited = true) }
    fun onBillAmountChange(raw: String) = onField { copy(billAmount = sanitiseAmount(raw), estimateEdited = true) }
    fun onStatementDueChange(raw: String) = onField {
        copy(currentStatement = sanitiseAmount(raw), statementDueEdited = true)
    }
    fun onOutstandingChange(raw: String) = onField {
        val amount = sanitiseAmount(raw)
        copy(
            outstanding = amount,
            outstandingEdited = true,
            currentStatement = if (editingAccountId == null && !statementDueEdited) amount else currentStatement
        )
    }
    fun onCreditLimitChange(raw: String) = onField { copy(creditLimit = sanitiseAmount(raw), creditLimitEdited = true) }

    private fun sanitiseAmount(raw: String): String {
        val cleaned = raw.filter { it.isDigit() || it == '.' }.replace(",", "")
        val parts = cleaned.split('.')
        return if (parts.size <= 1) parts[0].take(12) else parts[0].take(12) + "." + parts[1].take(2)
    }

    private fun plain(money: Money): String = money.toBigDecimal().stripTrailingZeros().toPlainString()

    private fun parseAmount(value: String): Long? = runCatching { Money.fromRupees(BigDecimal(value.trim())).minorUnits }.getOrNull()

    private fun recomputeDeleteBlockedMessage() {
        val id = _ui.value.editingAccountId ?: return
        viewModelScope.launch {
            _ui.value = _ui.value.copy(
                deleteBlockedMessage = accountRepository.checkDeletion(id).let { check ->
                    if (check.canDelete) null else check.reason?.ifBlank { null }
                }
            )
        }
    }

    fun save() {
        val s = _ui.value
        val billerError = if (s.billerName.isBlank()) "Choose the card issuer" else null
        val cardDigits = s.cardNumber.filter(Char::isDigit)
        val cardError = when {
            s.cardNumber.isBlank() -> "Enter the last 4 digits of the card"
            cardDigits.length != 4 -> "Enter exactly the last 4 digits of the card"
            else -> null
        }
        val outstandingError = if (s.outstanding.isNotBlank() && parseAmount(s.outstanding) == null) "Enter a valid amount" else null
        val enteredStatementDue = parseAmount(s.currentStatement)
        val enteredOutstanding = parseAmount(s.outstanding) ?: 0L
        val statementDueError = when {
            s.statementDueEdited && enteredStatementDue == null -> "Enter a valid statement amount"
            s.statementDueEdited && enteredStatementDue!! > enteredOutstanding ->
                "Statement due cannot exceed the current outstanding"
            else -> null
        }
        val limitError = if (s.creditLimit.isNotBlank() && parseAmount(s.creditLimit) == null) "Enter a valid amount" else null
        val billError = if (s.billAmount.isNotBlank() && parseAmount(s.billAmount) == null) "Enter a valid amount" else null
        if (billerError != null || cardError != null || outstandingError != null ||
            statementDueError != null || limitError != null || billError != null
        ) {
            _ui.value = s.copy(
                billerNameError = billerError,
                cardNumberError = cardError,
                outstandingError = outstandingError,
                statementDueError = statementDueError,
                creditLimitError = limitError,
                billAmountError = billError
            )
            return
        }
        _ui.value = s.copy(saving = true, error = null)
        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()
                val outstanding = parseAmount(s.outstanding) ?: 0L
                val limit = parseAmount(s.creditLimit)
                val available = limit?.let { it - outstanding }
                val billAmount = parseAmount(s.billAmount)
                val business = if (s.isBusiness) BusinessPersonal.BUSINESS else BusinessPersonal.PERSONAL
                val requestedActive = !s.inactive
                val requestedHide = s.hideAccount
                var archivedCard = false

                var cardId: Long = -1L
                if (s.editingAccountId != null) {
                    val existing = accountDao.findById(s.editingAccountId)
                    if (existing == null) {
                        _ui.value = _ui.value.copy(saving = false, error = "This card no longer exists")
                        return@launch
                    }
                    if (existing.accountType != AccountType.CREDIT_CARD) {
                        _ui.value = _ui.value.copy(saving = false, error = "That account is not a credit card")
                        return@launch
                    }
                    cardId = existing.id
                    archivedCard = existing.deleted
                    val derivedOutstanding = accountingService.derivedBalancesFor(existing).baseOutstandingMinorUnits
                    val effectiveOutstanding = if (s.outstandingEdited) outstanding else existing.outstandingMinorUnits ?: derivedOutstanding
                    // Keep the legacy adjustment populated for older readers and backups. The transaction
                    // watermark is authoritative for current calculations, so this does not double-count.
                    val adjustment = if (s.outstandingEdited) outstanding else existing.outstandingAdjustmentMinorUnits
                    val updatedMetadata = AccountTypeMetadataCodec.encode(
                        AccountTypeMetadataCodec.decode(existing.metadataJson).copy(cardLast4 = cardDigits)
                    )
                    database.withTransaction {
                        // Read the event boundary in the same SQLite transaction as the checkpoint.
                        val checkpointWatermark = if (s.outstandingEdited) {
                            accountingService.transactionWatermarkFor(existing.id)
                        } else existing.outstandingCheckpointTransactionId
                        accountDao.update(
                            existing.copy(
                                institutionName = s.billerName.trim(),
                                // Source identity stays fixed for import/dedupe history.
                                sourceAccountId = existing.sourceAccountId,
                                metadataJson = updatedMetadata,
                                nickname = s.nickname.ifBlank { s.billerName.trim() },
                                outstandingMinorUnits = effectiveOutstanding,
                                outstandingCheckpointMinorUnits = if (s.outstandingEdited) outstanding else existing.outstandingCheckpointMinorUnits,
                                outstandingCheckpointAtEpochMillis = if (s.outstandingEdited) now else existing.outstandingCheckpointAtEpochMillis,
                                outstandingCheckpointTransactionId = checkpointWatermark,
                                outstandingAdjustmentMinorUnits = adjustment,
                                creditLimitMinorUnits = limit,
                                creditLimitOverrideMinorUnits = if (s.creditLimitEdited) limit else existing.creditLimitOverrideMinorUnits,
                                availableLimitMinorUnits = limit?.let { it - effectiveOutstanding } ?: available,
                                billingCycleStartDay = if (s.billingCycleSet) s.billingCycleStartDay else existing.billingCycleStartDay,
                                dueDate = s.dueDateEpochMillis ?: existing.dueDate,
                                autoPay = s.autoPay,
                                // An archived card cannot be revived by a metadata/status edit.
                                active = if (archivedCard) false else requestedActive,
                                hide = if (archivedCard) true else requestedHide,
                                businessPersonal = business,
                                updatedAtEpochMillis = now
                            )
                        )
                        if (s.outstandingEdited) {
                            accountingService.establishOutstandingCheckpoint(cardId, outstanding)
                        }
                        accountingService.recalculateAccounts(setOf(cardId))
                    }
                } else {
                    // Only the last four digits are user input. The source id remains a unique
                    // internal identity, ending in those digits for imported-data fallbacks.
                    val sourceAccountId = "CC-${UUID.randomUUID().toString().take(8)}-$cardDigits"
                    val clash = accountDao.findBySourceAccountId(sourceAccountId)
                    if (clash != null) {
                        _ui.value = _ui.value.copy(
                            saving = false,
                            cardNumberError = "Could not create a unique card reference"
                        )
                        return@launch
                    }
                    database.withTransaction {
                        cardId = accountDao.insert(
                            AccountEntity(
                                sourceAccountId = sourceAccountId,
                                metadataJson = AccountTypeMetadataCodec.encode(
                                    AccountTypeMetadata(cardLast4 = cardDigits)
                                ),
                                institutionName = s.billerName.trim(),
                                nickname = s.nickname.ifBlank { s.billerName.trim() },
                                accountType = AccountType.CREDIT_CARD,
                                businessPersonal = business,
                                openingBalanceMinorUnits = 0,
                                currentBalanceMinorUnits = 0,
                                outstandingMinorUnits = outstanding,
                                interactionBalanceCheckpointMinorUnits = 0L,
                                interactionOutstandingCheckpointMinorUnits = outstanding,
                                outstandingCheckpointMinorUnits = outstanding,
                                outstandingCheckpointAtEpochMillis = now,
                                outstandingCheckpointTransactionId = 0L,
                                outstandingAdjustmentMinorUnits = null,
                                creditLimitMinorUnits = limit,
                                creditLimitOverrideMinorUnits = limit,
                                availableLimitMinorUnits = available,
                                billingCycleStartDay = s.billingCycleStartDay,
                                dueDate = s.dueDateEpochMillis,
                                autoPay = s.autoPay,
                                active = requestedActive,
                                hide = requestedHide,
                                createdAtEpochMillis = now,
                                updatedAtEpochMillis = now
                            )
                        )
                        accountingService.recalculateAccounts(setOf(cardId))
                    }
                }

                val billId = upsertLinkedBill(
                    cardId = cardId,
                    billerName = s.billerName.trim(),
                    cardLast4 = cardDigits,
                    nickname = s.nickname.ifBlank { s.billerName.trim() },
                    dueEpoch = s.dueDateEpochMillis,
                    dueDateWasEdited = s.dueDateEdited,
                    estimate = billAmount,
                    estimateWasEdited = s.estimateEdited,
                    autoPay = s.autoPay,
                    business = business,
                    active = if (archivedCard) false else requestedActive,
                    autoGenerateBills = s.autoGenerateBills,
                    now = now
                )
                if (s.statementDueEdited) {
                    confirmStatementDue(
                        cardId = cardId,
                        dueEpochMillis = s.dueDateEpochMillis ?: now,
                        amountMinorUnits = enteredStatementDue ?: error("Enter a valid statement amount"),
                        now = now
                    )
                }
                billId?.let { billRecurrenceService.reconcileAfterEdit(it, now) }
                creditCardBillingService.refreshCard(cardId, now)

                _ui.value = _ui.value.copy(saving = false, saved = true)
                backupManager.scheduleAfterWrite()
            } catch (e: Exception) {
                Timber.e(e, "Failed to save credit card")
                _ui.value = _ui.value.copy(
                    saving = false,
                    error = "Could not save: ${e.message ?: "unknown error"}"
                )
            }
        }
    }

    private suspend fun confirmStatementDue(
        cardId: Long,
        dueEpochMillis: Long,
        amountMinorUnits: Long,
        now: Long
    ) {
        database.withTransaction {
            val card = accountDao.findById(cardId) ?: error("Credit card no longer exists")
            val cycle = CreditCardStatement.cycleSettledByDueDate(
                card.billingCycleStartDay ?: 1,
                dueEpochMillis
            )
            accountDao.update(card.copy(
                billAmountMinorUnits = amountMinorUnits,
                confirmedStatementAmountMinorUnits = amountMinorUnits,
                confirmedStatementAtEpochMillis = now,
                calculatedStatementAtConfirmationMinorUnits = card.calculatedStatementAmountMinorUnits,
                statementCycleStartEpochMillis = cycle.startInclusive,
                updatedAtEpochMillis = now
            ))
            accountingService.recalculateAccounts(setOf(cardId))
        }
    }

    private suspend fun upsertLinkedBill(
        cardId: Long,
        billerName: String,
        cardLast4: String,
        nickname: String,
        dueEpoch: Long?,
        dueDateWasEdited: Boolean,
        estimate: Long?,
        estimateWasEdited: Boolean,
        autoPay: Boolean,
        business: BusinessPersonal,
        active: Boolean,
        autoGenerateBills: Boolean,
        now: Long
    ): Long? {
        val existing = billDao.findByLinkedAccountId(cardId)
        if (existing == null && dueEpoch == null) return null

        if (existing == null) {
            // The linked bill and the manual-estimate scope use the same day boundary.
            val due = dueEpoch?.let(BillSchedule::startOfDay) ?: return null
            val amount = estimate ?: accountDao.findById(cardId)?.let { card ->
                creditCardStatementService.nextCycleEstimate(card, due, now)
            } ?: 0L
            val billId = billDao.insert(
                BillEntity(
                    billerName = billerName,
                    billerType = BillerType.CREDIT_CARD,
                    accountReferenceId = cardLast4,
                    nickname = nickname,
                    linkedAccountId = cardId,
                    billingCycle = BillingCycle.MONTHLY,
                    nextDueDateEpochMillis = due,
                    scheduleAnchorDay = BillSchedule.anchorDay(due, null),
                    estimatedAmountMinorUnits = amount,
                    autoPay = autoPay,
                    businessPersonal = business,
                    active = active,
                    autoGenerateBills = autoGenerateBills,
                    createdAtEpochMillis = now,
                    updatedAtEpochMillis = now
                )
            )
            persistEstimateManualScope(cardId, due, estimateWasEdited, cardLast4, now)
            return billId
        }

        val nextDue = BillSchedule.startOfDay(dueEpoch ?: existing.nextDueDateEpochMillis)
        val anchor = if (dueDateWasEdited) {
            BillSchedule.anchorDay(nextDue, null)
        } else {
            existing.scheduleAnchorDay ?: BillSchedule.anchorDay(nextDue, null)
        }
        billDao.update(
            existing.copy(
                billerName = billerName,
                accountReferenceId = cardLast4,
                nickname = nickname,
                nextDueDateEpochMillis = nextDue,
                scheduleAnchorDay = anchor,
                estimatedAmountMinorUnits = if (estimateWasEdited) estimate ?: 0L else existing.estimatedAmountMinorUnits,
                autoPay = autoPay,
                businessPersonal = business,
                active = active,
                autoGenerateBills = autoGenerateBills,
                updatedAtEpochMillis = now
            )
        )
        persistEstimateManualScope(cardId, nextDue, estimateWasEdited, cardLast4, now)
        return existing.id
    }

    /**
     * Remember whether the estimate on the linked bill is a user override for [dueEpochMillis].
     * Background reconciliation honours that flag instead of replacing the amount with the
     * auto-computed projection; the flag stops applying once the bill rolls to a later due date.
     */
    private suspend fun persistEstimateManualScope(
        cardId: Long,
        dueEpochMillis: Long,
        edited: Boolean,
        cardLast4: String,
        now: Long
    ) {
        val card = accountDao.findById(cardId) ?: return
        val metadata = CreditCardEstimateMetadata.forCardSave(card, dueEpochMillis, edited, cardLast4)
        if (metadata != card.metadataJson) {
            accountDao.update(card.copy(metadataJson = metadata, updatedAtEpochMillis = now))
        }
    }

    /** Explicit recovery from the archive. Saving an archived card never revives it. */
    fun restore() {
        val id = _ui.value.editingAccountId ?: return
        viewModelScope.launch {
            accountRepository.restoreAccount(id)
                .onSuccess { loadForEdit(id) }
                .onFailure { e ->
                    _ui.value = _ui.value.copy(error = e.message ?: "Could not restore card")
                }
        }
    }

    fun delete() {
        val id = _ui.value.editingAccountId ?: return
        viewModelScope.launch {
            try {
                // One policy for every card delete screen: a card with financial history is
                // archived with its bill kept for audit; a clean card and its bill are removed.
                val result = accountRepository.deleteAccountSafely(id)
                if (result.isFailure) {
                    throw result.exceptionOrNull() ?: IllegalStateException("Delete failed")
                }
                _ui.value = _ui.value.copy(deleted = true)
            } catch (e: Exception) {
                Timber.e(e, "Failed to delete credit card")
                _ui.value = _ui.value.copy(error = "Could not delete: ${e.message ?: "unknown error"}")
            }
        }
    }

    /** Formats an epoch for display in the form's due-date row. */
    fun dueDateLabel(epochMillis: Long?): String? = epochMillis?.let {
        formDateFormatter.format(Instant.ofEpochMilli(it).atZone(dueDateZone))
    }
}
