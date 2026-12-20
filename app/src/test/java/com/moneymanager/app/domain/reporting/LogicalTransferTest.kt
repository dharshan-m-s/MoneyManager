package com.moneymanager.app.domain.reporting

import com.moneymanager.app.data.local.entity.TransactionEntity
import com.moneymanager.app.domain.model.BusinessPersonal
import com.moneymanager.app.domain.model.PaymentType
import com.moneymanager.app.domain.model.TxnKind
import com.moneymanager.app.domain.model.TxnSubType
import com.moneymanager.app.domain.model.TxnType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Global histories must show one logical transfer for a linked OUT/IN pair while keeping BOTH
 * ledger rows intact. Account-specific histories (which read account-scoped DAO queries) are a
 * different path and are unaffected by this presentation-only grouping.
 */
class LogicalTransferTest {

    private fun row(
        id: Long,
        subType: TxnSubType,
        amount: Long,
        accountId: Long,
        linkedId: Long? = null
    ): TransactionEntity = TransactionEntity(
        id = id,
        occurredAtEpochMillis = 1_000L + id,
        rawDateString = "",
        txnType = if (subType == TxnSubType.TRANSFER_IN) TxnType.CREDIT_TRANSACTION else TxnType.DEBIT_TRANSACTION,
        txnSubType = subType,
        txnKind = TxnKind.REGULAR,
        paymentType = PaymentType.ONLINE_TRANSFER,
        rawPaymentType = PaymentType.ONLINE_TRANSFER.raw,
        businessPersonal = BusinessPersonal.PERSONAL,
        merchantReceiverSender = "Transfer",
        categoryId = null,
        rawCategoryName = "A/c to A/c",
        accountId = accountId,
        creditMinorUnits = if (subType == TxnSubType.TRANSFER_IN) amount else 0L,
        debitMinorUnits = if (subType == TxnSubType.TRANSFER_OUT) amount else 0L,
        balanceSnapshotMinorUnits = null,
        outstandingSnapshotMinorUnits = null,
        availableLimitSnapshotMinorUnits = null,
        notes = null,
        reimbursable = false,
        reimbursed = false,
        linkedTransferTransactionId = linkedId,
        isHistoricalImport = false,
        dedupeFingerprint = "fp-$id",
        createdAtEpochMillis = 0L,
        updatedAtEpochMillis = 0L
    )

    @Test
    fun linkedPairBecomesOneLogicalEntryWithBothLegsIntact() {
        val out = row(1L, TxnSubType.TRANSFER_OUT, 10_000L, 10L, linkedId = 2L)
        val incoming = row(2L, TxnSubType.TRANSFER_IN, 10_000L, 20L, linkedId = 1L)
        val grocery = row(3L, TxnSubType.EXPENSE, 500L, 10L)

        val entries = collapseLinkedTransfers(listOf(out, incoming, grocery))

        assertEquals(2, entries.size)
        val transfer = entries.filterIsInstance<TransactionListEntry.Transfer>().single()
        assertEquals(1L, transfer.transfer.canonicalId)
        assertEquals(10_000L, transfer.transfer.amountMinorUnits)
        assertEquals(10L, transfer.transfer.fromAccountId)
        assertEquals(20L, transfer.transfer.toAccountId)
        // Both original legs are preserved on the logical entry.
        assertEquals(1L, transfer.transfer.outgoing.id)
        assertEquals(2L, transfer.transfer.incoming.id)
        assertTrue(entries.any { it is TransactionListEntry.Single && it.txn.id == 3L })
    }

    @Test
    fun pairIsCollapsedOnceRegardlessOfRowOrderOrStartingLeg() {
        val out = row(5L, TxnSubType.TRANSFER_OUT, 10_000L, 10L, linkedId = 6L)
        val incoming = row(6L, TxnSubType.TRANSFER_IN, 10_000L, 20L, linkedId = 5L)

        // Starting from the IN leg, and with the legs reversed in the source list.
        val fromIn = collapseLinkedTransfers(listOf(incoming, out))
        assertEquals(1, fromIn.size)
        val transfer = fromIn.single() as TransactionListEntry.Transfer
        assertEquals(5L, transfer.transfer.canonicalId)
        assertEquals(10L, transfer.transfer.fromAccountId)
        assertEquals(20L, transfer.transfer.toAccountId)
    }

    @Test
    fun unlinkedAndLegacyTransferRowsRemainVisible() {
        val loneOut = row(1L, TxnSubType.TRANSFER_OUT, 10_000L, 10L, linkedId = null)
        val missingPeer = row(2L, TxnSubType.TRANSFER_IN, 10_000L, 20L, linkedId = 999L)

        val entries = collapseLinkedTransfers(listOf(loneOut, missingPeer))

        assertEquals(2, entries.size)
        assertTrue(entries.all { it is TransactionListEntry.Single })
    }

    @Test
    fun accountFilterMatchesEitherSideButCountsThePairOnce() {
        val out = row(1L, TxnSubType.TRANSFER_OUT, 10_000L, 10L, linkedId = 2L)
        val incoming = row(2L, TxnSubType.TRANSFER_IN, 10_000L, 20L, linkedId = 1L)
        val entry = collapseLinkedTransfers(listOf(out, incoming)).single()

        assertTrue(entry.matchesAccountFilter(10L))
        assertTrue(entry.matchesAccountFilter(20L))
        assertTrue(entry.matchesAccountFilter(null))
        assertFalse(entry.matchesAccountFilter(30L))
    }
}
