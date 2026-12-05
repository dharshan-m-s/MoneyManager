package com.moneymanager.app.domain.billing

import com.moneymanager.app.data.local.dao.AccountDao
import com.moneymanager.app.data.local.dao.BillDao
import com.moneymanager.app.data.local.entity.BillEntity
import com.moneymanager.app.data.local.entity.BillInstanceEntity
import com.moneymanager.app.data.repository.CreditCardStatementService
import com.moneymanager.app.domain.model.AccountType
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Central, idempotent recurring-bill lifecycle.
 *
 * There is exactly one place that decides which bill occurrences should exist. Every screen,
 * worker, foreground resume and app start delegates here. The unique
 * (billId, dueDateEpochMillis) index plus INSERT OR IGNORE makes repeated execution safe.
 *
 * Invariants:
 *  - The template's first occurrence is always materialized (preserves the manual-bill flow).
 *  - Occurrences are generated only when `autoGenerateBills` is on and their due date is within
 *    `autoGenerateLeadDays` of the reconciliation time.
 *  - Missed runs catch up: every occurrence up to the lead window is created, including overdue
 *    history, but never more than once.
 *  - Paid instances and instances with a linked payment are never deleted or regenerated.
 *  - The next due date is advanced from the schedule, never from the date a bill was marked
 *    paid.
 *  - A CREDIT-CARD biller's occurrence amount is the statement of the cycle that occurrence's
 *    due date settles. A closed cycle is a fixed fact: purchases after its last day belong to
 *    the next bill, never to this one. A cycle that has not started is estimated from the most
 *    recent statement that does exist.
 */
@Singleton
class BillRecurrenceService @Inject constructor(
    private val billDao: BillDao,
    private val accountDao: AccountDao,
    private val statementService: CreditCardStatementService
) {

    suspend fun reconcileAll(now: Long = System.currentTimeMillis()) {
        billDao.findAll().forEach { bill -> reconcileBill(bill.id, now) }
    }

    suspend fun reconcileBill(billId: Long, now: Long = System.currentTimeMillis()) {
        val bill = billDao.findById(billId) ?: return
        // Every reconciliation entry point - startup, foreground, worker, bill edit and payment -
        // must leave a card-linked bill showing the card's current statement. Doing this before
        // the active check also repairs a disabled but still persisted card bill.
        syncCardLinkedAmounts(bill, now)
        if (!bill.active) return
        reconcile(bill, now)
        // Advancing the schedule can change which occurrence the estimate belongs to. Re-read
        // and sync again so a manual estimate for a newly paid occurrence is released now,
        // not only on the next foreground refresh.
        billDao.findById(bill.id)?.let { advanced -> syncCardLinkedAmounts(advanced, now) }
    }

    /** Re-prices a card-linked bill and all of its unpaid occurrences from the card statement. */
    suspend fun syncCardBillAmounts(billId: Long, now: Long = System.currentTimeMillis()) {
        val bill = billDao.findById(billId) ?: return
        syncCardLinkedAmounts(bill, now)
    }

    /**
     * Call after a template was edited. Future unpaid occurrences that are no longer on the
     * edited schedule are removed, while historical/paid occurrences and their transactions
     * remain untouched.
     */
    suspend fun reconcileAfterEdit(billId: Long, now: Long = System.currentTimeMillis()) {
        val bill = billDao.findById(billId) ?: return
        // The bill card and payment dialog read the next unpaid occurrence, not the template.
        // Re-price every unpaid, untouched occurrence so an edited amount is visible there
        // even when auto-generation created the occurrence before the template was changed.
        // Partial and paid occurrences retain their original total as payment history.
        if (bill.linkedAccountId == null) {
            billDao.findInstancesForBill(bill.id)
                .filter { !it.paid && it.paidAmountMinorUnits == 0L }
                .forEach { instance ->
                    if (instance.amountDueMinorUnits != bill.estimatedAmountMinorUnits) {
                        billDao.updateInstance(
                            instance.copy(amountDueMinorUnits = bill.estimatedAmountMinorUnits)
                        )
                    }
                }
        }
        if (!bill.active) {
            // A disabled bill has no schedule to reconcile, but its card projection still
            // has to track the card (or keep a valid manual estimate).
            syncCardLinkedAmounts(bill, now)
            return
        }
        // Do NOT sync before the stale occurrences below are deleted. If the edit moved the
        // due date, the old occurrence is still present and would look like the "active" one,
        // making a just-saved manual estimate appear stale and clearing it before the new
        // schedule exists. Reconcile first, then sync against the real head occurrence.
        val anchor = BillSchedule.anchorDay(bill.nextDueDateEpochMillis, bill.scheduleAnchorDay)
        val scheduled = HashSet<Long>()
        scheduled.add(BillSchedule.startOfDay(bill.nextDueDateEpochMillis))
        var cursor = bill.nextDueDateEpochMillis
        repeat(MAX_GENERATION_STEPS) {
            cursor = BillSchedule.nextOccurrence(cursor, bill.billingCycle, anchor)
            scheduled.add(cursor)
        }
        billDao.findInstancesForBill(bill.id)
            .filter { instance ->
                !instance.paid &&
                    instance.paidAmountMinorUnits == 0L &&
                    instance.dueDateEpochMillis > now &&
                    instance.dueDateEpochMillis !in scheduled
            }
            .forEach { stale -> billDao.deleteInstanceById(stale.id) }
        reconcile(bill, now)
        // A schedule edit can move the head to a different occurrence; release a manual
        // estimate that belonged to the previous one immediately.
        billDao.findById(bill.id)?.let { advanced -> syncCardLinkedAmounts(advanced, now) }
    }

    private suspend fun reconcile(bill: BillEntity, now: Long) {
        val anchor = BillSchedule.anchorDay(bill.nextDueDateEpochMillis, bill.scheduleAnchorDay)
        var headDue = BillSchedule.startOfDay(bill.nextDueDateEpochMillis)

        // The template head must follow the schedule past occurrences the user has already
        // paid. Without this, nextDueDateEpochMillis stays parked on the settled occurrence
        // until the next lead window opens, and the card/bill forms keep showing the paid
        // date as the "next due" date. Advancement is driven by the schedule (never by the
        // payment timestamp), so paying early or late always yields the same next due date.
        var advanceGuard = 0
        while (advanceGuard++ < MAX_GENERATION_STEPS) {
            val headInstance = billDao.findInstance(bill.id, headDue) ?: break
            // Advance only past fully settled occurrences. A partial payment (payments below
            // the amount due) still owes money, so the occurrence remains the head.
            if (!headInstance.paid) break
            headDue = BillSchedule.nextOccurrence(headDue, bill.billingCycle, anchor)
        }

        // The template's current occurrence always exists. This keeps the manual workflow
        // (where adding a bill immediately showed its first occurrence) intact.
        ensureInstance(bill, headDue, updateAmount = true, now = now)

        if (!bill.autoGenerateBills) {
            if (headDue != BillSchedule.startOfDay(bill.nextDueDateEpochMillis) ||
                bill.scheduleAnchorDay != anchor
            ) {
                billDao.updateSchedule(bill.id, headDue, anchor, now)
            }
            return
        }

        val existing = billDao.findInstancesForBill(bill.id)
        val latestMaterialized = existing.maxOfOrNull { it.dueDateEpochMillis } ?: headDue
        val leadDays = bill.autoGenerateLeadDays.coerceIn(0, 365)
        val windowEnd = now + leadDays * DAY_MILLIS

        var cursor = maxOf(latestMaterialized, headDue)
        var guard = 0
        while (guard++ < MAX_GENERATION_STEPS) {
            val next = BillSchedule.nextOccurrence(cursor, bill.billingCycle, anchor)
            if (next > windowEnd) break
            ensureInstance(bill, next, updateAmount = false, now = now)
            cursor = next
        }

        // nextDueDate now points at the latest occurrence the template has materialized.
        // Re-running is idempotent: the next call starts from the same occurrence and the
        // unique index absorbs the existing row.
        if (cursor != BillSchedule.startOfDay(bill.nextDueDateEpochMillis) ||
            bill.scheduleAnchorDay != anchor
        ) {
            billDao.updateSchedule(bill.id, cursor, anchor, now)
        }
    }

    private suspend fun ensureInstance(
        bill: BillEntity,
        dueEpochMillis: Long,
        updateAmount: Boolean,
        now: Long
    ) {
        val due = BillSchedule.startOfDay(dueEpochMillis)
        val amount = amountDueFor(bill, due, now)
        val existing = billDao.findInstance(bill.id, due)
        if (existing == null) {
            billDao.insertInstanceIgnore(
                BillInstanceEntity(
                    billId = bill.id,
                    dueDateEpochMillis = due,
                    amountDueMinorUnits = amount
                )
            )
            return
        }
        // The estimate is not a historical payment. Refresh it only on the template's current
        // occurrence and only while that occurrence has no recorded payments at all - once a
        // (partial) payment exists the amount due is history and must not move under it.
        if (updateAmount && !existing.paid && existing.paidAmountMinorUnits == 0L &&
            existing.amountDueMinorUnits != amount
        ) {
            billDao.updateInstance(existing.copy(amountDueMinorUnits = amount))
        }
    }

    /**
     * Card-linked bills are a projection of the card's per-cycle statements. A paid instance is
     * history and is never rewritten; an unpaid instance stores the original statement total,
     * while payment allocations separately determine the remaining payable amount.
     *
     * The template's estimate mirrors the NEXT occurrence the user has to pay (not the card's
     * whole running outstanding), which is the number the card/bill edit forms show.
     */
    private suspend fun syncCardLinkedAmounts(bill: BillEntity, now: Long) {
        val cardId = bill.linkedAccountId ?: return
        var card = accountDao.findById(cardId) ?: return
        if (card.accountType != AccountType.CREDIT_CARD) return
        val instances = billDao.findInstancesForBill(bill.id)
        val unpaid = instances.filter { !it.paid }
        val estimateDue = unpaid.minOfOrNull { it.dueDateEpochMillis }
            ?: bill.nextDueDateEpochMillis
        // A manual estimate belongs to one due date. Keep it until that occurrence is settled
        // or the bill rolls forward; otherwise it is an auto projection and must track the card.
        CreditCardEstimateMetadata.clearedIfStale(card, estimateDue, now)?.let { cleared ->
            accountDao.update(cleared)
            card = cleared
        }
        val manualEstimate = CreditCardEstimateMetadata.isManualFor(card, estimateDue)
        if (!manualEstimate) {
            val estimate = statementService.nextCycleEstimate(card, estimateDue, now)
            if (bill.estimatedAmountMinorUnits != estimate) {
                billDao.update(
                    bill.copy(
                        estimatedAmountMinorUnits = estimate,
                        updatedAtEpochMillis = now
                    )
                )
            }
        }
        unpaid.forEach { instance ->
            // An occurrence settles the statement that closed before its due date. Using the
            // card's current outstanding here made post-cycle purchases leak into a closed bill.
            val statement = statementService.statementDueFor(
                card,
                instance.dueDateEpochMillis,
                now
            ) ?: return@forEach
            // amountDue is the original statement total. A CLOSED cycle's statement is already
            // that total (payments after it closed are not part of the frozen figure). A cycle
            // that is still running reports the live outstanding, which has this occurrence's
            // payments deducted - add them back so `amountDue - paid` still equals what is owed.
            val settled = CreditCardStatement.cycleSettledByDueDate(
                card.billingCycleStartDay ?: 1,
                instance.dueDateEpochMillis
            )
            val cycleStillRunning = settled.startInclusive <= now && settled.endExclusive > now
            val desired = if (cycleStillRunning) {
                statement + instance.paidAmountMinorUnits
            } else {
                statement
            }
            if (instance.amountDueMinorUnits != desired) {
                billDao.updateInstance(instance.copy(amountDueMinorUnits = desired))
            }
        }
    }

    /**
     * The amount one occurrence is due: the statement of the cycle its due date settles.
     * Every other biller keeps its stored estimate.
     */
    private suspend fun amountDueFor(bill: BillEntity, dueEpochMillis: Long, now: Long): Long {
        val cardId = bill.linkedAccountId ?: return bill.estimatedAmountMinorUnits
        val card = accountDao.findById(cardId) ?: return bill.estimatedAmountMinorUnits
        if (card.accountType != AccountType.CREDIT_CARD) return bill.estimatedAmountMinorUnits
        return statementService.statementDueFor(card, dueEpochMillis, now)
            ?: bill.estimatedAmountMinorUnits
    }

    private companion object {
        const val DAY_MILLIS = 86_400_000L
        const val MAX_GENERATION_STEPS = 600
    }
}
