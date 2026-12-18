package com.moneymanager.app.ui.modern.screens.transactions

import com.moneymanager.app.data.local.entity.TransactionEntity
import com.moneymanager.app.domain.model.BusinessPersonal
import com.moneymanager.app.domain.model.PaymentType
import com.moneymanager.app.domain.model.TxnKind
import com.moneymanager.app.domain.model.TxnSubType
import com.moneymanager.app.domain.model.TxnType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionsFilterRulesTest {

    private fun txn(
        id: Long,
        subType: TxnSubType = TxnSubType.EXPENSE,
        reimbursable: Boolean = false,
        reimbursed: Boolean = false
    ) = TransactionEntity(
        id = id,
        occurredAtEpochMillis = 1_700_000_000_000L,
        rawDateString = "",
        txnType = TxnType.DEBIT_TRANSACTION,
        txnSubType = subType,
        txnKind = TxnKind.REGULAR,
        paymentType = PaymentType.NETBANKING,
        rawPaymentType = PaymentType.NETBANKING.raw,
        businessPersonal = BusinessPersonal.PERSONAL,
        merchantReceiverSender = "Merchant $id",
        categoryId = null,
        rawCategoryName = null,
        accountId = 1L,
        creditMinorUnits = 0L,
        debitMinorUnits = 1000L,
        balanceSnapshotMinorUnits = null,
        outstandingSnapshotMinorUnits = null,
        availableLimitSnapshotMinorUnits = null,
        notes = null,
        reimbursable = reimbursable,
        reimbursed = reimbursed,
        includeInStatistics = true,
        isHistoricalImport = false,
        dedupeFingerprint = "fp-$id",
        createdAtEpochMillis = 0L,
        updatedAtEpochMillis = 0L
    )

    @Test
    fun `reimbursable quick filter keeps only reimbursable rows`() {
        val filters = TxnFilters(reimbursableOnly = true)
        assertTrue(matchesTransactionFilters(txn(1, reimbursable = true, reimbursed = false), filters))
        assertTrue(matchesTransactionFilters(txn(2, reimbursable = true, reimbursed = true), filters))
        assertFalse(matchesTransactionFilters(txn(3, reimbursable = false, reimbursed = false), filters))
    }

    @Test
    fun `pending reimbursement quick filter keeps only unsettled reimbursable rows`() {
        val filters = TxnFilters(pendingReimbursementOnly = true)
        assertTrue(matchesTransactionFilters(txn(1, reimbursable = true, reimbursed = false), filters))
        assertFalse(matchesTransactionFilters(txn(2, reimbursable = true, reimbursed = true), filters))
        assertFalse(matchesTransactionFilters(txn(3, reimbursable = false, reimbursed = false), filters))
    }

    @Test
    fun `reimbursement quick filters combine with type filter`() {
        val filters = TxnFilters(type = TxnTypeFilter.EXPENSE, reimbursableOnly = true)
        assertTrue(matchesTransactionFilters(txn(1, subType = TxnSubType.EXPENSE, reimbursable = true), filters))
        assertFalse(matchesTransactionFilters(txn(2, subType = TxnSubType.INCOME, reimbursable = true), filters))
        assertFalse(matchesTransactionFilters(txn(3, subType = TxnSubType.EXPENSE, reimbursable = false), filters))
    }

    @Test
    fun `active state reflects reimbursement quick filters`() {
        assertTrue(TxnFilters(reimbursableOnly = true).isActive)
        assertTrue(TxnFilters(pendingReimbursementOnly = true).isActive)
        assertFalse(TxnFilters().isActive)
    }
}
