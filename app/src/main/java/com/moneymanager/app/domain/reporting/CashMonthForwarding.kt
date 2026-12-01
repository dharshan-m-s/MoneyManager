package com.moneymanager.app.domain.reporting

import com.moneymanager.app.data.local.entity.TransactionEntity
import com.moneymanager.app.domain.model.TxnSubType
import java.time.LocalDate
import java.time.ZoneId

/**
 * One month's cash carry.
 *
 * [openingMinorUnits] is the balance that came in from the previous month (the
 * `credit-cash-forward` restore row, or the running balance when that row is missing).
 * [closingMinorUnits] is the balance handed to the next month: the opening plus every real
 * movement in the month. The paired `debit-cash-forward` / `credit-cash-forward` markers are
 * reconciliation bookkeeping, never income or spending, so they never move either value.
 */
data class CashMonthForward(
    val openingMinorUnits: Long,
    val closingMinorUnits: Long
)

/**
 * Builds the real-world monthly cash rollover from the ledger.
 *
 * A cash statement is continuous: the amount forwarded out of one month is the amount carried
 * into the next. The imported forward rows are used as balance anchors (the app's accounting
 * engine anchors cash at the latest restore row for exactly this reason), but the forwarded
 * amounts themselves are derived from the ledger so a later cash entry cannot leave a stale
 * "forwarded" number behind.
 */
object CashMonthForwarding {

    fun compute(
        transactions: List<TransactionEntity>,
        openingBalancesByAccount: Map<Long, Long>,
        months: Collection<LocalDate>,
        zone: ZoneId = FinancialSummary.zone
    ): Map<LocalDate, CashMonthForward> {
        if (months.isEmpty() || openingBalancesByAccount.isEmpty()) return emptyMap()
        // Keep accounts that have an opening balance but no rows yet: their cash still exists
        // and must be carried into every month instead of silently disappearing from the total.
        val rowsByAccount = openingBalancesByAccount.keys.associateWith { accountId ->
            transactions.filter { it.accountId == accountId }
        }
        val distinctMonths = months
            .map { it.withDayOfMonth(1) }
            .distinct()
        return distinctMonths.associateWith { month ->
            var opening = 0L
            var closing = 0L
            for ((accountId, rows) in rowsByAccount) {
                val base = openingBalancesByAccount[accountId] ?: 0L
                val accountOpening = openingForMonth(rows, base, month, zone)
                opening += accountOpening
                closing += closingForMonth(rows, month, zone, accountOpening)
            }
            CashMonthForward(openingMinorUnits = opening, closingMinorUnits = closing)
        }
    }

    /**
     * The balance carried into [month]. Prefer the month's own restore row; otherwise walk
     * forward from the latest restore before the month (or the account's base opening).
     */
    private fun openingForMonth(
        rows: List<TransactionEntity>,
        baseOpening: Long,
        month: LocalDate,
        zone: ZoneId
    ): Long {
        val start = monthStart(month, zone)
        val end = monthStart(month.plusMonths(1), zone)
        val restore = rows
            .asSequence()
            .filter { it.isCashRestore() && it.occurredAtEpochMillis >= start && it.occurredAtEpochMillis < end }
            .minWithOrNull(compareBy({ it.occurredAtEpochMillis }, { it.id }))
        if (restore != null) return restore.creditMinorUnits - restore.debitMinorUnits

        val previousRestore = rows
            .asSequence()
            .filter { it.isCashRestore() && it.occurredAtEpochMillis < start }
            .maxWithOrNull(compareBy({ it.occurredAtEpochMillis }, { it.id }))
        val anchorAt = previousRestore?.occurredAtEpochMillis
        val anchorAmount = previousRestore?.let { it.creditMinorUnits - it.debitMinorUnits }
            ?: baseOpening
        val movement = rows
            .asSequence()
            .filter {
                !it.isCashForward() &&
                    it.occurredAtEpochMillis < start &&
                    (anchorAt == null || it.occurredAtEpochMillis > anchorAt)
            }
            .sumOf { it.creditMinorUnits - it.debitMinorUnits }
        return anchorAmount + movement
    }

    /**
     * The balance handed to the next month. When the month has a restore row, only movements
     * after that anchor count (anything before it is already inside the restored amount).
     */
    private fun closingForMonth(
        rows: List<TransactionEntity>,
        month: LocalDate,
        zone: ZoneId,
        opening: Long
    ): Long {
        val start = monthStart(month, zone)
        val end = monthStart(month.plusMonths(1), zone)
        val restore = rows
            .asSequence()
            .filter { it.isCashRestore() && it.occurredAtEpochMillis >= start && it.occurredAtEpochMillis < end }
            .minWithOrNull(compareBy({ it.occurredAtEpochMillis }, { it.id }))
        val from = restore?.occurredAtEpochMillis ?: start
        val movement = rows
            .asSequence()
            .filter {
                !it.isCashForward() &&
                    it.occurredAtEpochMillis >= from &&
                    it.occurredAtEpochMillis < end
            }
            .sumOf { it.creditMinorUnits - it.debitMinorUnits }
        return opening + movement
    }

    private fun monthStart(month: LocalDate, zone: ZoneId): Long =
        month.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()

    private fun TransactionEntity.isCashRestore(): Boolean =
        txnSubType == TxnSubType.CREDIT_CASH_FORWARD

    private fun TransactionEntity.isCashForward(): Boolean =
        txnSubType == TxnSubType.CREDIT_CASH_FORWARD ||
            txnSubType == TxnSubType.DEBIT_CASH_FORWARD
}
