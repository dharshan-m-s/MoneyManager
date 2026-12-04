package com.moneymanager.app.ui.billform

import androidx.room.withTransaction
import timber.log.Timber
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneymanager.app.data.local.dao.AccountDao
import com.moneymanager.app.data.repository.BackupManager
import com.moneymanager.app.data.local.dao.BillDao
import com.moneymanager.app.domain.billing.BillRecurrenceService
import com.moneymanager.app.domain.billing.CreditCardStatement
import com.moneymanager.app.data.local.db.MoneyManagerDatabase
import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.data.local.entity.BillEntity
import com.moneymanager.app.data.local.entity.BillInstanceEntity
import com.moneymanager.app.data.local.entity.BillerType
import com.moneymanager.app.data.local.entity.BillingCycle
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.domain.model.BusinessPersonal
import com.moneymanager.app.domain.model.Money
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class BillFormState(
    val editingBillId: Long? = null,
    val billerName: String = "",
    val billerType: BillerType = BillerType.OTHER,
    val accountReferenceId: String = "",
    val nickname: String = "",
    val linkedAccountId: Long? = null,
    val billingCycle: BillingCycle = BillingCycle.MONTHLY,
    val dueDay: String = "1",
    val firstDueDateEpochMillis: Long = LocalDate.now(ZoneId.of("Asia/Kolkata")).atStartOfDay(ZoneId.of("Asia/Kolkata")).toInstant().toEpochMilli(),
    val estimatedAmount: String = "",
    /** True only after the user deliberately edits the amount, so a plain reopen+save keeps
     *  an auto-computed card estimate auto-managed. */
    val estimatedAmountEdited: Boolean = false,
    val reminderEnabled: Boolean = true,
    val reminderDaysBefore: String = "10",
    val autoPay: Boolean = false,
    val inactive: Boolean = false,
    val isBusiness: Boolean = false,
    val autoGenerateBills: Boolean = true,
    val creditCards: List<AccountEntity> = emptyList(),
    val saved: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class BillFormViewModel @Inject constructor(
    private val billDao: BillDao,
    private val accountDao: AccountDao,
    private val database: MoneyManagerDatabase,
    private val billRecurrenceService: BillRecurrenceService,
    private val backupManager: BackupManager
) : ViewModel() {
    private val _ui = MutableStateFlow(BillFormState())
    val ui: StateFlow<BillFormState> = _ui

    init {
        viewModelScope.launch {
            accountDao.observeByType(AccountType.CREDIT_CARD).collect { cards ->
                _ui.value = _ui.value.copy(creditCards = cards.filter { it.active && !it.deleted && !it.hide })
            }
        }
    }

    fun loadForEdit(billId: Long) {
        viewModelScope.launch {
            val b = billDao.findById(billId) ?: return@launch
            // Prefer the explicit recurrence anchor. A 31st bill currently clamped to 28 Feb
            // must not be loaded as "28" and permanently drift after saving.
            val dueDay = b.scheduleAnchorDay
                ?: Instant.ofEpochMilli(b.nextDueDateEpochMillis).atZone(ZoneId.of("Asia/Kolkata")).dayOfMonth
            _ui.value = _ui.value.copy(
                editingBillId = b.id,
                billerName = b.billerName,
                billerType = b.billerType,
                accountReferenceId = b.accountReferenceId ?: "",
                nickname = b.nickname,
                linkedAccountId = b.linkedAccountId,
                billingCycle = b.billingCycle,
                dueDay = dueDay.toString(),
                firstDueDateEpochMillis = b.nextDueDateEpochMillis,
                estimatedAmount = Money(b.estimatedAmountMinorUnits).toBigDecimal().toPlainString(),
                estimatedAmountEdited = false,
                reminderEnabled = b.reminderEnabled,
                reminderDaysBefore = b.reminderDaysBefore.toString(),
                autoPay = b.autoPay,
                inactive = !b.active,
                isBusiness = b.businessPersonal == BusinessPersonal.BUSINESS,
                autoGenerateBills = b.autoGenerateBills,
                saved = false,
                error = null
            )
        }
    }

    fun onField(update: BillFormState.() -> BillFormState) { _ui.value = _ui.value.update() }

    fun setInitialBillerType(type: BillerType) {
        if (_ui.value.editingBillId == null) {
            _ui.value = _ui.value.copy(billerType = type)
        }
    }

    fun save() {
        val s = _ui.value
        if (s.saving || s.saved) return
        if (s.billerName.isBlank()) { _ui.value = s.copy(error = "Biller name is required"); return }
        val selectedDate = runCatching {
            Instant.ofEpochMilli(s.firstDueDateEpochMillis).atZone(ZoneId.of("Asia/Kolkata")).toLocalDate()
        }.getOrNull()
        if (selectedDate == null) { _ui.value = s.copy(error = "Choose a valid first due date"); return }
        val day = selectedDate.dayOfMonth
        val reminderDays = s.reminderDaysBefore.toIntOrNull()
        if (reminderDays == null || reminderDays !in 0..30) { _ui.value = s.copy(error = "Reminder days must be between 0 and 30"); return }

        _ui.value = s.copy(saving = true, error = null)
        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()
                val zone = ZoneId.of("Asia/Kolkata")
                val today = LocalDate.now(zone)
                val existing = s.editingBillId?.let { billDao.findById(it) }
                // Editing the amount/name must not silently move a quarterly/yearly bill to a
                // different month. Keep the existing occurrence when the schedule inputs did
                // not change; only the recurrence service advances it.
                val existingAnchor = existing?.let {
                    it.scheduleAnchorDay
                        ?: Instant.ofEpochMilli(it.nextDueDateEpochMillis).atZone(zone).dayOfMonth
                }
                val selectedDueDate = selectedDate
                val existingDueDate = existing?.let {
                    Instant.ofEpochMilli(it.nextDueDateEpochMillis).atZone(zone).toLocalDate()
                }
                val scheduleUnchanged = existing != null && day == existingAnchor &&
                    s.billingCycle == existing.billingCycle && selectedDueDate == existingDueDate
                val dueMillis = if (scheduleUnchanged) {
                    existing!!.nextDueDateEpochMillis
                } else {
                    selectedDueDate.atStartOfDay(zone).toInstant().toEpochMilli()
                }
                val amount = runCatching { BigDecimal(s.estimatedAmount.trim()) }
                    .getOrNull()?.let { Money.fromRupees(it).minorUnits } ?: 0L
                val linkedCard = if (s.billerType == BillerType.CREDIT_CARD) s.linkedAccountId else null

                if (s.editingBillId != null) {
                    if (existing == null) return@launch
                    database.withTransaction {
                        billDao.update(existing.copy(
                            billerName = s.billerName.trim(), billerType = s.billerType,
                            accountReferenceId = s.accountReferenceId.ifBlank { null },
                            nickname = s.nickname.ifBlank { s.billerName.trim() }, linkedAccountId = linkedCard,
                            billingCycle = s.billingCycle, nextDueDateEpochMillis = dueMillis,
                            scheduleAnchorDay = day,
                            estimatedAmountMinorUnits = amount, reminderEnabled = s.reminderEnabled,
                            reminderDaysBefore = reminderDays, autoPay = s.autoPay, active = !s.inactive,
                            businessPersonal = if (s.isBusiness) BusinessPersonal.BUSINESS else BusinessPersonal.PERSONAL,
                            autoGenerateBills = s.autoGenerateBills, updatedAtEpochMillis = now
                        ))
                        if (linkedCard != null && s.estimatedAmountEdited) {
                            confirmCardBillAmount(linkedCard, dueMillis, amount, now)
                        }
                    }
                    // Reconcile future unpaid occurrences against the edited schedule while
                    // preserving every paid/historical occurrence and its linked transaction.
                    billRecurrenceService.reconcileAfterEdit(existing.id, now)
                } else {
                    val billId = database.withTransaction {
                        val id = billDao.insert(BillEntity(
                            billerName = s.billerName.trim(), billerType = s.billerType,
                            accountReferenceId = s.accountReferenceId.ifBlank { null },
                            nickname = s.nickname.ifBlank { s.billerName.trim() }, linkedAccountId = linkedCard,
                            billingCycle = s.billingCycle, nextDueDateEpochMillis = dueMillis,
                            scheduleAnchorDay = day,
                            estimatedAmountMinorUnits = amount, reminderEnabled = s.reminderEnabled,
                            reminderDaysBefore = reminderDays, autoPay = s.autoPay, active = !s.inactive,
                            businessPersonal = if (s.isBusiness) BusinessPersonal.BUSINESS else BusinessPersonal.PERSONAL,
                            autoGenerateBills = s.autoGenerateBills, createdAtEpochMillis = now, updatedAtEpochMillis = now
                        ))
                        if (linkedCard != null && s.estimatedAmountEdited) {
                            confirmCardBillAmount(linkedCard, dueMillis, amount, now)
                        }
                        id
                    }
                    // The service owns occurrence creation, so manual and generated bills use
                    // exactly the same lifecycle (including the first occurrence).
                    billRecurrenceService.reconcileAfterEdit(billId, now)
                }
                _ui.value = _ui.value.copy(saved = true, saving = false, error = null)
                backupManager.scheduleAfterWrite()
            } catch (e: Exception) {
                Timber.e(e, "Failed to save bill")
                _ui.value = _ui.value.copy(
                    saving = false,
                    error = "Failed to save: ${e.message ?: "Unknown error"}"
                )
            }
        }
    }

    /** An amount edited on a card bill is an explicit correction to that cycle's statement. */
    private suspend fun confirmCardBillAmount(
        cardId: Long,
        dueEpochMillis: Long,
        amountMinorUnits: Long,
        now: Long
    ) {
        val card = accountDao.findById(cardId) ?: return
        if (card.accountType != AccountType.CREDIT_CARD) return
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
    }
}
