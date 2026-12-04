package com.moneymanager.app.data.repository

import com.moneymanager.app.data.local.dao.AccountDao
import com.moneymanager.app.data.local.dao.TransactionDao
import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.data.local.entity.TransactionEntity
import com.moneymanager.app.domain.accounting.AccountingEngine
import com.moneymanager.app.domain.accounting.TransactionClassifier
import com.moneymanager.app.domain.accounting.TransactionSemantics
import com.moneymanager.app.domain.billing.CreditCardStatement
import com.moneymanager.app.domain.model.AccountType
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Computes a credit card's statement amounts from its own ledger.
 *
 * The card's outstanding is maintained continuously by [AccountingService]; this service turns
 * that running balance into the per-cycle statements the billing side needs:
 *
 *  - the CURRENT cycle's statement is what the card owes right now (it moves with every
 *    purchase, refund and payment);
 *  - a CLOSED cycle's statement is what the card owed when that cycle closed (a fact that
 *    never moves again);
 *  - a cycle that has not started yet has no statement at all - the caller uses an estimate.
 *
 * Everything is derived from the card's transactions, so a card bill can never disagree with
 * the card screen: both read the same numbers.
 */
@Singleton
class CreditCardStatementService @Inject constructor(
    private val accountDao: AccountDao,
    private val transactionDao: TransactionDao
) {

    /** What the card owes right now - the amount its current statement is built from. */
    suspend fun currentStatementMinorUnits(card: AccountEntity): Long {
        card.outstandingMinorUnits?.let { return it }
        return derivedOutstanding(card)
    }

    /**
     * The statement amount of [cycle], or null when the cycle has not started yet (its
     * statement does not exist yet).
     */
    suspend fun statementForCycle(
        card: AccountEntity,
        cycle: AccountingEngine.BillingCycleWindow,
        nowEpochMillis: Long,
        calculatedAmountMinorUnits: Long? = null
    ): Long? {
        if (card.statementCycleStartEpochMillis == cycle.startInclusive) {
            card.confirmedStatementAmountMinorUnits?.let { confirmed ->
                // Keep the issuer-confirmed correction, but carry through ledger changes
                // entered after confirmation. This includes a purchase added late with its
                // occurrence date corrected into an already-closed cycle.
                val calculatedNow = calculatedAmountMinorUnits
                    ?: calculatedStatementForCycle(card, cycle, nowEpochMillis)
                val calculatedAtConfirmation = card.calculatedStatementAtConfirmationMinorUnits
                if (calculatedNow != null && calculatedAtConfirmation != null) {
                    return (confirmed + (calculatedNow - calculatedAtConfirmation)).coerceAtLeast(0L)
                }
                return confirmed
            }
        }
        return calculatedAmountMinorUnits
            ?: calculatedStatementForCycle(card, cycle, nowEpochMillis)
    }

    /** Calculated ledger amount, excluding any user-confirmed bank statement correction. */
    suspend fun calculatedStatementForCycle(
        card: AccountEntity,
        cycle: AccountingEngine.BillingCycleWindow,
        nowEpochMillis: Long
    ): Long? {
        val cycleAlreadyClosed = cycle.endExclusive <= nowEpochMillis
        val outstandingNow = if (cycleAlreadyClosed) {
            outstandingAt(card, cycle.endExclusive)
        } else currentStatementMinorUnits(card)
        val movementSinceEnd = if (cycleAlreadyClosed) 0L else movementSince(card, cycle.endExclusive)
        return CreditCardStatement.statementFor(
            cycle = cycle,
            nowEpochMillis = nowEpochMillis,
            outstandingNowMinorUnits = outstandingNow,
            movementSinceCycleEndMinorUnits = movementSinceEnd
        )
    }

    /**
     * The amount an occurrence due on [dueEpochMillis] settles.
     *
     * A bill always pays the statement of the cycle that closed before its due date - never
     * the cycle that is still running. With a card that closes on the 27th, the bill due in
     * the middle of December settles the 28 Oct - 27 Nov cycle, so purchases made on or after
     * 28 Nov belong to the NEXT bill and must not inflate this one.
     *
     * A cycle that has not started yet has no statement, so the estimate falls back to the
     * most recent cycle that does (exactly as [estimateStatementForCycle] documents).
     */
    suspend fun statementDueFor(
        card: AccountEntity,
        dueEpochMillis: Long,
        nowEpochMillis: Long
    ): Long? {
        val cycleStartDay = card.billingCycleStartDay ?: 1
        val settled = CreditCardStatement.cycleSettledByDueDate(cycleStartDay, dueEpochMillis)
        return statementForCycle(card, settled, nowEpochMillis)
            ?: estimateStatementForCycle(card, settled, nowEpochMillis)
    }

    /**
     * The estimate for the statement that comes AFTER the cycle settled by [dueEpochMillis].
     *
     * This is deliberately not [statementDueFor]: the bill due on [dueEpochMillis] pays the
     * statement of an already-closed cycle, while this figure is what the following cycle has
     * accumulated so far. It starts again after every statement, grows with new card spending
     * and refunds, and ignores card payments because those settle the previous statement
     * rather than the one being estimated. When that following cycle has itself closed, its
     * frozen statement becomes the estimate, so the number keeps rolling forward after every
     * cycle instead of repeating the amount that is already due.
     */
    suspend fun nextCycleEstimate(
        card: AccountEntity,
        dueEpochMillis: Long,
        nowEpochMillis: Long
    ): Long {
        val cycleStartDay = card.billingCycleStartDay ?: 1
        val settled = CreditCardStatement.cycleSettledByDueDate(cycleStartDay, dueEpochMillis)
        val nextCycle = AccountingEngine.billingCycleWindowFor(
            cycleStartDay = cycleStartDay,
            epochMillis = settled.endExclusive,
            zone = CreditCardStatement.zone
        )
        // A due date several cycles ahead: the following cycle may already be history, in
        // which case its own statement is the exact figure rather than an estimate.
        if (nextCycle.endExclusive <= nowEpochMillis) {
            return statementForCycle(card, nextCycle, nowEpochMillis) ?: 0L
        }
        var total = 0L
        for (txn in transactionDao.findByAccount(card.id)) {
            if (txn.occurredAtEpochMillis < nextCycle.startInclusive) continue
            if (txn.occurredAtEpochMillis >= nowEpochMillis) continue
            val semantics = TransactionClassifier.classify(
                txn.txnSubType,
                txn.txnKind,
                card.accountType
            )
            when (semantics) {
                TransactionSemantics.CARD_PURCHASE,
                TransactionSemantics.CARD_CASH_ADVANCE,
                TransactionSemantics.REFUND_REVERSAL ->
                    total += cardMovementMinorUnits(txn, card)
                // Card payments settle the previous statement and must not shrink the next
                // one; cash-forward markers are not card spending at all.
                else -> Unit
            }
        }
        return total.coerceAtLeast(0L)
    }

    /**
     * The estimate for [cycle]: the statement of the most recent cycle that has already
     * started. That is the "previous month's bill" a cycle that has not started yet is
     * estimated from - and when even that cycle has not started, the estimate walks further
     * back until it finds a cycle with a statement.
     *
     * Null when there is nothing at all to base an estimate on (a card with no history).
     */
    suspend fun estimateStatementForCycle(
        card: AccountEntity,
        cycle: AccountingEngine.BillingCycleWindow,
        nowEpochMillis: Long
    ): Long? {
        val cycleStartDay = card.billingCycleStartDay ?: 1
        var probe = cycle
        var guard = 0
        while (guard++ < MAX_ESTIMATE_CYCLES) {
            val previous = AccountingEngine.billingCycleWindowFor(
                cycleStartDay = cycleStartDay,
                epochMillis = probe.startInclusive - 1L,
                zone = CreditCardStatement.zone
            )
            val statement = statementForCycle(card, previous, nowEpochMillis)
            if (statement != null) return statement
            probe = previous
        }
        return null
    }

    /**
     * The statement of the cycle that comes right before [cycle] - the "previous month's
     * bill" an estimate for [cycle] is based on. Null when that cycle has not started either
     * (there is nothing to base an estimate on).
     */
    suspend fun previousCycleStatement(
        card: AccountEntity,
        cycle: AccountingEngine.BillingCycleWindow,
        nowEpochMillis: Long
    ): Long? {
        val previous = AccountingEngine.billingCycleWindowFor(
            cycleStartDay = card.billingCycleStartDay ?: 1,
            epochMillis = cycle.startInclusive - 1L,
            zone = CreditCardStatement.zone
        )
        return statementForCycle(card, previous, nowEpochMillis)
    }

    /** The net change to the card's outstanding from [fromEpochMillis] onwards. */
    suspend fun movementSince(card: AccountEntity, fromEpochMillis: Long): Long {
        var total = 0L
        for (txn in transactionDao.findByAccount(card.id)) {
            if (txn.occurredAtEpochMillis < fromEpochMillis) continue
            total += cardMovementMinorUnits(txn, card)
        }
        return total
    }

    /** The signed change one transaction makes to a card's outstanding. */
    fun cardMovementMinorUnits(txn: TransactionEntity, card: AccountEntity): Long {
        val semantics = TransactionClassifier.classify(
            txn.txnSubType,
            txn.txnKind,
            card.accountType
        )
        return AccountingEngine.movementFor(
            semantics = semantics,
            credit = txn.creditMinorUnits,
            debit = txn.debitMinorUnits
        ).cardOutstandingDeltaMinorUnits
    }

    /** Rebuild the exact outstanding at a historical cycle boundary from only the ledger
     * prefix that existed by then. A correction recorded after the boundary must not rewrite a
     * closed bill; a correction recorded before it is the checkpoint the close was based on. */
    private suspend fun outstandingAt(card: AccountEntity, endExclusive: Long): Long {
        val allRows = transactionDao.findByAccount(card.id)
        val checkpointAmount = card.outstandingCheckpointMinorUnits
        val checkpointWatermark = card.outstandingCheckpointTransactionId
        val checkpointAt = card.outstandingCheckpointAtEpochMillis
        // New-style checkpoint with a watermark: use it as the baseline for cycles that closed
        // after the checkpoint was recorded.
        if (checkpointAmount != null && checkpointWatermark != null && checkpointAt != null &&
            checkpointAt < endExclusive
        ) {
            return checkpointAmount + allRows
                .filter {
                    it.id > checkpointWatermark &&
                        !it.isHistoricalImport &&
                        it.occurredAtEpochMillis < endExclusive
                }
                .sumOf { cardMovementMinorUnits(it, card) }
        }
        val prefix = allRows
            .filter { it.occurredAtEpochMillis < endExclusive }
            .sortedWith(compareBy<TransactionEntity> { it.occurredAtEpochMillis }.thenBy { it.id })
        val ledger = prefix.mapIndexed { index, txn ->
            AccountingEngine.LedgerRow.of(
                occurredAtEpochMillis = txn.occurredAtEpochMillis,
                sequence = index,
                creditMinorUnits = txn.creditMinorUnits,
                debitMinorUnits = txn.debitMinorUnits,
                semantics = TransactionClassifier.classify(txn.txnSubType, txn.txnKind, card.accountType),
                accountType = card.accountType,
                reportedBalanceMinorUnits = txn.balanceSnapshotMinorUnits,
                reportedOutstandingMinorUnits = txn.outstandingSnapshotMinorUnits,
                reportedAvailableLimitMinorUnits = txn.availableLimitSnapshotMinorUnits
            )
        }
        val raw = AccountingEngine.balanceState(ledger).outstandingMinorUnits
            ?: ledger.sumOf { it.movement.cardOutstandingDeltaMinorUnits }
        // Legacy/manual checkpoint (no watermark): apply its fixed adjustment only for cycles
        // that closed after the checkpoint was recorded. For cycles that closed before the
        // checkpoint, the raw ledger is the historical fact - a later correction must not
        // rewrite an already-closed statement.
        if (checkpointAmount != null && checkpointAt != null && checkpointAt < endExclusive) {
            return raw + (card.outstandingAdjustmentMinorUnits ?: 0L)
        }
        return raw
    }

    /** The card's outstanding rebuilt from its ledger alone (no user checkpoint applied). */
    suspend fun derivedOutstanding(card: AccountEntity): Long {
        var total = 0L
        for (txn in transactionDao.findByAccount(card.id)) {
            total += cardMovementMinorUnits(txn, card)
        }
        return total
    }

    /** Every credit card in the app - the set the startup refresh walks. */
    suspend fun allCards(): List<AccountEntity> =
        accountDao.findAll().filter { it.accountType == AccountType.CREDIT_CARD }

    private companion object {
        /** How many cycles back an estimate may look for a statement that already exists. */
        const val MAX_ESTIMATE_CYCLES = 24
    }
}
