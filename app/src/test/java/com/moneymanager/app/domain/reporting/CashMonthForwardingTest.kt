package com.moneymanager.app.domain.reporting

import com.moneymanager.app.data.local.entity.TransactionEntity
import com.moneymanager.app.domain.model.BusinessPersonal
import com.moneymanager.app.domain.model.PaymentType
import com.moneymanager.app.domain.model.TxnKind
import com.moneymanager.app.domain.model.TxnSubType
import com.moneymanager.app.domain.model.TxnType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class CashMonthForwardingTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private val january = LocalDate.of(2026, 1, 1)
    private val february = LocalDate.of(2026, 2, 1)

    private fun at(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atStartOfDay(zone).toInstant().toEpochMilli()

    private fun row(
        accountId: Long = 1L,
        occurredAt: Long,
        credit: Long = 0L,
        debit: Long = 0L,
        subType: TxnSubType = TxnSubType.EXPENSE
    ) = TransactionEntity(
        occurredAtEpochMillis = occurredAt,
        rawDateString = "",
        txnType = if (credit > 0L) TxnType.CREDIT_TRANSACTION else TxnType.DEBIT_TRANSACTION,
        txnSubType = subType,
        txnKind = if (subType == TxnSubType.DEBIT_CASH_FORWARD ||
            subType == TxnSubType.CREDIT_CASH_FORWARD
        ) {
            TxnKind.CASH_FORWARD
        } else {
            TxnKind.REGULAR
        },
        paymentType = PaymentType.CASH,
        rawPaymentType = PaymentType.CASH.raw,
        businessPersonal = BusinessPersonal.PERSONAL,
        merchantReceiverSender = null,
        categoryId = null,
        rawCategoryName = null,
        accountId = accountId,
        creditMinorUnits = credit,
        debitMinorUnits = debit,
        balanceSnapshotMinorUnits = null,
        outstandingSnapshotMinorUnits = null,
        availableLimitSnapshotMinorUnits = null,
        notes = null,
        reimbursable = false,
        reimbursed = false,
        isHistoricalImport = true,
        dedupeFingerprint = "cash-forward-$occurredAt-$credit-$debit",
        createdAtEpochMillis = 0,
        updatedAtEpochMillis = 0
    )

    @Test
    fun `a month closes with its real movements and the next month opens with that amount`() {
        val flows = CashMonthForwarding.compute(
            transactions = listOf(
                row(
                    occurredAt = at(2026, 1, 1),
                    credit = 10_000L,
                    subType = TxnSubType.CREDIT_CASH_FORWARD
                ),
                row(occurredAt = at(2026, 1, 5), debit = 2_000L),
                row(occurredAt = at(2026, 1, 10), credit = 5_000L, subType = TxnSubType.INCOME),
                row(
                    occurredAt = at(2026, 1, 31),
                    debit = 13_000L,
                    subType = TxnSubType.DEBIT_CASH_FORWARD
                ),
                row(
                    occurredAt = at(2026, 2, 1),
                    credit = 13_000L,
                    subType = TxnSubType.CREDIT_CASH_FORWARD
                ),
                row(occurredAt = at(2026, 2, 3), debit = 3_000L)
            ),
            openingBalancesByAccount = mapOf(1L to 10_000L),
            months = listOf(january, february)
        )

        assertEquals(CashMonthForward(10_000L, 13_000L), flows[january])
        assertEquals(CashMonthForward(13_000L, 10_000L), flows[february])
    }

    @Test
    fun `without a restore row the running balance still carries into the next month`() {
        val flows = CashMonthForwarding.compute(
            transactions = listOf(row(occurredAt = at(2026, 1, 5), debit = 2_000L)),
            openingBalancesByAccount = mapOf(1L to 10_000L),
            months = listOf(january, february)
        )

        assertEquals(CashMonthForward(10_000L, 8_000L), flows[january])
        assertEquals(CashMonthForward(8_000L, 8_000L), flows[february])
    }

    @Test
    fun `a mid-month restore anchors the month without double counting earlier rows`() {
        // The CSV can restore the real balance at any point in the month. Rows before the
        // restore are already inside the restored amount, so they must not be added again.
        val flows = CashMonthForwarding.compute(
            transactions = listOf(
                row(occurredAt = at(2026, 1, 2), debit = 1_000L),
                row(
                    occurredAt = at(2026, 1, 10),
                    credit = 12_000L,
                    subType = TxnSubType.CREDIT_CASH_FORWARD
                ),
                row(occurredAt = at(2026, 1, 20), debit = 2_000L)
            ),
            openingBalancesByAccount = mapOf(1L to 10_000L),
            months = listOf(january, february)
        )

        assertEquals(CashMonthForward(12_000L, 10_000L), flows[january])
        assertEquals(CashMonthForward(10_000L, 10_000L), flows[february])
    }

    @Test
    fun `cash with no rows still exists and is carried forward`() {
        val flows = CashMonthForwarding.compute(
            transactions = emptyList(),
            openingBalancesByAccount = mapOf(7L to 44_500L),
            months = listOf(january)
        )

        assertEquals(CashMonthForward(44_500L, 44_500L), flows[january])
    }
}
