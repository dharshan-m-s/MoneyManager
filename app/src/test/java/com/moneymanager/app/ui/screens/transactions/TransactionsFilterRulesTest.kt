package com.moneymanager.app.ui.screens.transactions

import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.data.local.entity.TransactionEntity
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.domain.model.BusinessPersonal
import com.moneymanager.app.domain.model.PaymentType
import com.moneymanager.app.domain.model.TxnKind
import com.moneymanager.app.domain.model.TxnSubType
import com.moneymanager.app.domain.model.TxnType
import org.junit.Assert.assertEquals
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

    private fun account(id: Long, name: String) = AccountEntity(
        id = id,
        sourceAccountId = "acc-$id",
        institutionName = name,
        nickname = name,
        accountType = AccountType.BANK,
        businessPersonal = BusinessPersonal.PERSONAL,
        openingBalanceMinorUnits = 0,
        currentBalanceMinorUnits = 0,
        createdAtEpochMillis = 0L,
        updatedAtEpochMillis = 0L
    )

    private fun transferRows(withFee: Boolean): List<TransactionEntity> {
        val out = txn(10L, TxnSubType.TRANSFER_OUT).copy(
            accountId = 1L,
            creditMinorUnits = 0L,
            debitMinorUnits = 10_000L,
            linkedTransferTransactionId = 20L,
            merchantReceiverSender = "Transfer",
            rawCategoryName = "A/c to A/c"
        )
        val incoming = txn(20L, TxnSubType.TRANSFER_IN).copy(
            accountId = 2L,
            creditMinorUnits = 10_000L,
            debitMinorUnits = 0L,
            linkedTransferTransactionId = 10L,
            merchantReceiverSender = "Transfer",
            rawCategoryName = "A/c to A/c"
        )
        val fee = txn(30L, TxnSubType.EXPENSE).copy(
            accountId = 1L,
            debitMinorUnits = 500L,
            categoryId = 99L,
            rawCategoryName = "Transfer fee",
            merchantReceiverSender = "Transfer fee"
        )
        return listOfNotNull(out, incoming, fee.takeIf { withFee })
    }

    private val accountNames = mapOf(1L to "HDFC", 2L to "ICICI")
    private val accountsById = mapOf(1L to account(1L, "HDFC"), 2L to account(2L, "ICICI"))

    private fun previewCount(
        withFee: Boolean,
        filters: TxnFilters = TxnFilters(),
        query: String = ""
    ) = logicalTransactionPreviewCount(
        rows = transferRows(withFee),
        filters = filters,
        query = query,
        categorySearchNames = emptyMap(),
        accountSearchNames = accountNames,
        accounts = accountsById
    )

    @Test
    fun `filter preview counts a transfer without a fee once`() {
        assertEquals(1, previewCount(withFee = false))
        assertEquals(1, previewCount(withFee = false, filters = TxnFilters(type = TxnTypeFilter.TRANSFER)))
        assertEquals(0, previewCount(withFee = false, filters = TxnFilters(type = TxnTypeFilter.EXPENSE)))
        assertEquals(1, previewCount(withFee = false, query = "HDFC"))
        assertEquals(1, previewCount(withFee = false, query = "ICICI"))
        assertEquals(1, previewCount(withFee = false, filters = TxnFilters(accountId = 1L)))
        assertEquals(1, previewCount(withFee = false, filters = TxnFilters(accountId = 2L)))
    }

    @Test
    fun `filter preview counts a fee-bearing transfer as one transfer plus one expense`() {
        assertEquals(2, previewCount(withFee = true))
        assertEquals(1, previewCount(withFee = true, filters = TxnFilters(type = TxnTypeFilter.TRANSFER)))
        assertEquals(1, previewCount(withFee = true, filters = TxnFilters(type = TxnTypeFilter.EXPENSE)))
        assertEquals(1, previewCount(withFee = true, query = "ICICI"))
        assertEquals(2, previewCount(withFee = true, query = "HDFC"))
        assertEquals(2, previewCount(withFee = true, filters = TxnFilters(accountId = 1L)))
        assertEquals(1, previewCount(withFee = true, filters = TxnFilters(accountId = 2L)))
        assertEquals(1, previewCount(withFee = true, filters = TxnFilters(categoryId = 99L)))
        assertEquals(1, previewCount(withFee = true, filters = TxnFilters(minAmount = "100")))
        assertEquals(1, previewCount(withFee = true, filters = TxnFilters(maxAmount = "5")))
    }
}
