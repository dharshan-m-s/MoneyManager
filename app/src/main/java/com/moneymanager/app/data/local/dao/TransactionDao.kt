package com.moneymanager.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.moneymanager.app.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(transactions: List<TransactionEntity>): List<Long>

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun findById(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions ORDER BY occurredAtEpochMillis ASC, id ASC")
    suspend fun findAllForExport(): List<TransactionEntity>


    @Query("SELECT * FROM transactions WHERE id = :id")
    fun observeById(id: Long): Flow<TransactionEntity?>

    @Query("SELECT * FROM transactions WHERE accountId = :accountId ORDER BY occurredAtEpochMillis DESC")
    fun observeByAccount(accountId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE accountId = :accountId ORDER BY occurredAtEpochMillis ASC")
    suspend fun findByAccount(accountId: Long): List<TransactionEntity>

    /** Bounded variant for screens rendering an account's full history (spec Phase 21 -
     *  "Do not load thousands of transactions into a single Compose list unnecessarily").
     *  Some real accounts in practice hold thousands of rows (a single cash account can
     *  exceed 4,000+ historical transactions) - loading that unbounded on every recomposition
     *  is real jank, not a theoretical concern. Ordered most-recent-first so the initial
     *  limited window is the most relevant one; callers needing more raise the limit
     *  explicitly (incremental "load more"), rather than the DAO ever returning everything
     *  by default. */
    @Query("SELECT COUNT(*) FROM transactions WHERE accountId = :accountId")
    suspend fun countByAccountId(accountId: Long): Int

    /** Monotonic event boundary for a card checkpoint. */
    @Query("SELECT COALESCE(MAX(id), 0) FROM transactions WHERE accountId = :accountId")
    suspend fun maxIdForAccount(accountId: Long): Long

    @Query("SELECT * FROM transactions WHERE accountId = :accountId ORDER BY occurredAtEpochMillis DESC LIMIT :limit")
    fun observeByAccountLimited(accountId: Long, limit: Int): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY occurredAtEpochMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<TransactionEntity>>

    /** Complete historical stream for the Activity screen; LazyColumn controls row composition. */
    @Query("SELECT * FROM transactions ORDER BY occurredAtEpochMillis DESC, id DESC")
    fun observeAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE occurredAtEpochMillis >= :startInclusive AND occurredAtEpochMillis < :endExclusive ORDER BY occurredAtEpochMillis DESC")
    suspend fun findInRange(startInclusive: Long, endExclusive: Long): List<TransactionEntity>

    @Query("SELECT * FROM transactions ORDER BY occurredAtEpochMillis DESC LIMIT :limit")
    suspend fun findRecent(limit: Int): List<TransactionEntity>

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun countAll(): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE importBatchId = :batchId")
    suspend fun countByImportBatch(batchId: Long): Int

    @Query("SELECT * FROM transactions WHERE (txnSubType = 'INCOME' OR (txnKind = 'INTEREST' AND linkedTransferTransactionId IS NULL AND isCreditCardBillPayment = 0 AND paysOffAccountId IS NULL)) ORDER BY occurredAtEpochMillis DESC LIMIT :limit")
    fun observeRecentIncome(limit: Int): Flow<List<TransactionEntity>>

    /** Canonical income list: same predicate as FinancialSummary.isIncomeRow (income semantics,
     *  statistics-included, included accounts, refunds/reversals excluded) so the Income screen
     *  reconciles with the dashboard income tile. */
    @Query(
        "SELECT t.* FROM transactions t INNER JOIN accounts a ON a.id = t.accountId " +
            "WHERE (t.txnSubType = 'INCOME' OR (t.txnKind = 'INTEREST' AND t.linkedTransferTransactionId IS NULL AND t.isCreditCardBillPayment = 0 AND t.paysOffAccountId IS NULL)) AND t.txnKind != 'REFUND_REVERSAL' " +
            "AND t.includeInStatistics = 1 " +
            "AND $INCLUDED_ACCOUNT " +
            "ORDER BY t.occurredAtEpochMillis DESC LIMIT :limit"
    )
    fun observeIncomeList(limit: Int): Flow<List<TransactionEntity>>

    @Query(
        "SELECT * FROM transactions WHERE occurredAtEpochMillis >= :startInclusive AND occurredAtEpochMillis < :endExclusive " +
            "ORDER BY occurredAtEpochMillis DESC"
    )
    fun observeInRange(startInclusive: Long, endExclusive: Long): Flow<List<TransactionEntity>>

    @Query(
        "SELECT * FROM transactions WHERE accountId = :accountId " +
            "AND occurredAtEpochMillis >= :startInclusive AND occurredAtEpochMillis < :endExclusive " +
            "ORDER BY occurredAtEpochMillis DESC"
    )
    fun observeByAccountInRange(accountId: Long, startInclusive: Long, endExclusive: Long): Flow<List<TransactionEntity>>

    /** Duplicate-detection candidate lookup: same account + same day-window + same amounts.
     *  A tight timestamp window (rather than exact match) catches near-duplicates where the
     *  export re-run has slightly different processing timestamps. */
    @Query(
        "SELECT * FROM transactions WHERE accountId = :accountId " +
            "AND creditMinorUnits = :credit AND debitMinorUnits = :debit " +
            "AND occurredAtEpochMillis BETWEEN :windowStart AND :windowEnd"
    )
    suspend fun findPotentialDuplicates(
        accountId: Long,
        credit: Long,
        debit: Long,
        windowStart: Long,
        windowEnd: Long
    ): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE dedupeFingerprint = :fingerprint LIMIT 1")
    suspend fun findByFingerprint(fingerprint: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE linkedTransferTransactionId = :transactionId")
    suspend fun findByLinkedTransferId(transactionId: Long): TransactionEntity?

    /** Fee expense linked to a transfer OUT leg through TransferFeeMetadata. */
    @Query("SELECT * FROM transactions WHERE metadataJson LIKE '%\"transferFeeOwnerTransactionId\":' || :ownerId || '}%' LIMIT 1")
    suspend fun findTransferFeeFor(ownerId: Long): TransactionEntity?

    @Query("SELECT COUNT(*) FROM transactions WHERE accountId = :accountId AND reimbursable = 1 AND reimbursed = 0")
    suspend fun countPendingReimbursementsForAccount(accountId: Long): Int

    @Query("SELECT * FROM transactions WHERE importBatchId = :batchId")
    suspend fun findByImportBatch(batchId: Long): List<TransactionEntity>

    @Query(
        "SELECT t.* FROM transactions t " +
            "LEFT JOIN accounts a ON a.id = t.accountId " +
            "LEFT JOIN categories c ON c.id = t.categoryId " +
            "WHERE t.merchantReceiverSender LIKE '%' || :query || '%' " +
            "OR t.rawCategoryName LIKE '%' || :query || '%' " +
            "OR c.name LIKE '%' || :query || '%' " +
            "OR t.notes LIKE '%' || :query || '%' " +
            "OR t.rawPaymentType LIKE '%' || :query || '%' " +
            "OR t.txnType LIKE '%' || :query || '%' " +
            "OR t.txnSubType LIKE '%' || :query || '%' " +
            "OR t.txnKind LIKE '%' || :query || '%' " +
            "OR a.nickname LIKE '%' || :query || '%' " +
            "OR a.institutionName LIKE '%' || :query || '%' " +
            "OR (:amountMinorUnits IS NOT NULL AND " +
            "ABS(ABS(t.debitMinorUnits - t.creditMinorUnits) - :amountMinorUnits) <= :amountToleranceMinorUnits) " +
            "ORDER BY t.occurredAtEpochMillis DESC LIMIT :limit"
    )
    fun searchTransactions(
        query: String,
        limit: Int = Int.MAX_VALUE,
        amountMinorUnits: Long? = null,
        amountToleranceMinorUnits: Long = 0L
    ): Flow<List<TransactionEntity>>

    // --- Analytics-support queries (Step 12 will build on these) ---

    // Canonical spend/income definitions, matching FinancialSummary exactly: the same
    // active/visible account filter, refund/reversal handling, and Count-in-statistics flag.
    // Credit-card purchases are ordinary spending; card bill payments are transfers and are
    // therefore excluded. These queries back the dashboard, budget, and Spend Areas screens so
    // every view of "spent" reconciles.
    private companion object {
        // A linked debit card is a spending view of its parent bank. Its rows count under the
        // parent (once) so a card purchase is not missing from spend/income; a child whose
        // parent is hidden/deleted stays out.
        const val INCLUDED_ACCOUNT =
            "a.active = 1 AND a.deleted = 0 AND a.hide = 0 AND a.hideAccountTxns = 0 " +
                "AND (a.parentAccountId IS NULL OR EXISTS " +
                "(SELECT 1 FROM accounts p WHERE p.id = a.parentAccountId AND p.active = 1 " +
                "AND p.deleted = 0 AND p.hide = 0 AND p.hideAccountTxns = 0))"
    }

    @Query(
        "SELECT COALESCE(SUM(t.debitMinorUnits - t.creditMinorUnits), 0) " +
            "FROM transactions t INNER JOIN accounts a ON a.id = t.accountId " +
            "WHERE (t.txnSubType = 'EXPENSE' OR t.txnKind = 'REFUND_REVERSAL') " +
            "AND t.includeInStatistics = 1 " +
            "AND $INCLUDED_ACCOUNT " +
            "AND t.occurredAtEpochMillis >= :startInclusive AND t.occurredAtEpochMillis < :endExclusive"
    )
    fun observeTotalSpendInRange(startInclusive: Long, endExclusive: Long): Flow<Long>

    /** Canonical spend totals grouped by local calendar month for an unbounded history chart. */
    @Query(
        "SELECT strftime('%Y-%m', t.occurredAtEpochMillis / 1000, 'unixepoch', '+05:30') AS yearMonth, " +
            "COALESCE(SUM(CASE WHEN " +
            "(t.txnSubType = 'EXPENSE' OR t.txnKind = 'REFUND_REVERSAL') " +
            "AND t.includeInStatistics = 1 AND $INCLUDED_ACCOUNT " +
            "THEN t.debitMinorUnits - t.creditMinorUnits ELSE 0 END), 0) AS total " +
            "FROM transactions t LEFT JOIN accounts a ON a.id = t.accountId " +
            "GROUP BY yearMonth ORDER BY yearMonth DESC"
    )
    fun observeMonthlySpendTotals(): Flow<List<MonthlySpendTotal>>

    /** One date-bounded aggregate for a custom range; callers fill inactive months with zero. */
    @Query(
        "SELECT strftime('%Y-%m', t.occurredAtEpochMillis / 1000, 'unixepoch', '+05:30') AS yearMonth, " +
            "COALESCE(SUM(t.debitMinorUnits - t.creditMinorUnits), 0) AS total " +
            "FROM transactions t INNER JOIN accounts a ON a.id = t.accountId " +
            "WHERE (t.txnSubType = 'EXPENSE' OR t.txnKind = 'REFUND_REVERSAL') " +
            "AND t.includeInStatistics = 1 AND $INCLUDED_ACCOUNT " +
            "AND t.occurredAtEpochMillis >= :startInclusive " +
            "AND t.occurredAtEpochMillis < :endExclusive " +
            "GROUP BY yearMonth ORDER BY yearMonth DESC"
    )
    fun observeMonthlySpendTotalsInRange(
        startInclusive: Long,
        endExclusive: Long
    ): Flow<List<MonthlySpendTotal>>

    @Query(
        "SELECT COALESCE(SUM(t.creditMinorUnits - t.debitMinorUnits), 0) " +
            "FROM transactions t INNER JOIN accounts a ON a.id = t.accountId " +
            "WHERE (t.txnSubType = 'INCOME' OR (t.txnKind = 'INTEREST' AND t.linkedTransferTransactionId IS NULL AND t.isCreditCardBillPayment = 0 AND t.paysOffAccountId IS NULL)) AND t.txnKind != 'REFUND_REVERSAL' " +
            "AND t.includeInStatistics = 1 " +
            "AND $INCLUDED_ACCOUNT " +
            "AND t.occurredAtEpochMillis >= :startInclusive AND t.occurredAtEpochMillis < :endExclusive"
    )
    fun observeTotalIncomeInRange(startInclusive: Long, endExclusive: Long): Flow<Long>

    @Query(
        "SELECT t.categoryId as categoryId, CASE WHEN t.categoryId IS NULL THEN t.rawCategoryName ELSE NULL END as rawCategoryName, COALESCE(SUM(t.debitMinorUnits - t.creditMinorUnits), 0) as total " +
            "FROM transactions t INNER JOIN accounts a ON a.id = t.accountId " +
            "WHERE (t.txnSubType = 'EXPENSE' OR t.txnKind = 'REFUND_REVERSAL') " +
            "AND t.includeInStatistics = 1 " +
            "AND $INCLUDED_ACCOUNT " +
            "AND t.occurredAtEpochMillis >= :startInclusive AND t.occurredAtEpochMillis < :endExclusive " +
            "GROUP BY t.categoryId, CASE WHEN t.categoryId IS NULL THEN t.rawCategoryName ELSE NULL END ORDER BY total DESC"
    )
    fun observeCategoryTotalsInRange(startInclusive: Long, endExclusive: Long): Flow<List<CategoryTotal>>

    @Query("SELECT t.* FROM transactions t INNER JOIN accounts a ON a.id = t.accountId WHERE a.accountType = 'CASH' ORDER BY t.occurredAtEpochMillis DESC")
    fun observeAllCashTransactions(): Flow<List<TransactionEntity>>

    /**
     * Money that reached a credit card (the card-side leg of a card bill payment), newest
     * first. These are the rows that reduce a card's outstanding; the Bills screen uses them
     * to tell the user "a payment for this card is already recorded - mark it as paid?".
     */
    @Query("SELECT * FROM transactions WHERE isCreditCardBillPayment = 1 ORDER BY occurredAtEpochMillis DESC, id DESC")
    fun observeCardPaymentLegs(): Flow<List<TransactionEntity>>

    @Query(
        "SELECT t.categoryId as categoryId, CASE WHEN t.categoryId IS NULL THEN t.rawCategoryName ELSE NULL END as rawCategoryName, COALESCE(SUM(t.debitMinorUnits - t.creditMinorUnits), 0) as total " +
            "FROM transactions t INNER JOIN accounts a ON a.id = t.accountId " +
            "WHERE a.accountType = 'CASH' AND t.txnSubType = 'EXPENSE' AND t.includeInStatistics = 1 " +
            "GROUP BY t.categoryId, CASE WHEN t.categoryId IS NULL THEN t.rawCategoryName ELSE NULL END ORDER BY total DESC"
    )
    fun observeCashCategoryTotals(): Flow<List<CategoryTotal>>

    @Query(
        "SELECT * FROM transactions WHERE ((:categoryId IS NULL AND categoryId IS NULL) OR categoryId = :categoryId) " +
            "AND txnSubType = 'EXPENSE' AND includeInStatistics = 1 " +
            "ORDER BY occurredAtEpochMillis DESC"
    )
    fun observeByCategory(categoryId: Long?): Flow<List<TransactionEntity>>

    /** Month-bounded variant used by the Spend Areas drill-down (selected month only). */
    @Query(
        "SELECT t.* FROM transactions t INNER JOIN accounts a ON a.id = t.accountId " +
            "WHERE ((:categoryId IS NOT NULL AND t.categoryId = :categoryId) OR " +
            "(:categoryId IS NULL AND t.categoryId IS NULL AND (:rawCategoryName IS NULL OR t.rawCategoryName = :rawCategoryName))) " +
            "AND (t.txnSubType = 'EXPENSE' OR t.txnKind = 'REFUND_REVERSAL') " +
            "AND t.includeInStatistics = 1 " +
            "AND $INCLUDED_ACCOUNT " +
            "AND t.occurredAtEpochMillis >= :startInclusive AND t.occurredAtEpochMillis < :endExclusive " +
            "ORDER BY t.occurredAtEpochMillis DESC"
    )
    fun observeByCategoryInRange(
        categoryId: Long?,
        startInclusive: Long,
        endExclusive: Long,
        rawCategoryName: String? = null
    ): Flow<List<TransactionEntity>>


    @Query(
        "SELECT * FROM transactions WHERE reimbursable = 1 AND reimbursed = 0 ORDER BY occurredAtEpochMillis DESC"
    )
    fun observePendingReimbursements(): Flow<List<TransactionEntity>>

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query(
        "SELECT * FROM transactions WHERE accountId = :accountId " +
            "AND occurredAtEpochMillis >= :startInclusive AND occurredAtEpochMillis < :endExclusive " +
            "ORDER BY occurredAtEpochMillis ASC"
    )
    suspend fun findByAccountInRange(accountId: Long, startInclusive: Long, endExclusive: Long): List<TransactionEntity>

    /** Full (unpaged) history for one account, used to compute month/cycle subtotals that must
     *  not depend on how many rows a list page happens to have loaded. */
    @Query("SELECT * FROM transactions WHERE accountId = :accountId ORDER BY occurredAtEpochMillis ASC")
    fun observeFullAccountHistory(accountId: Long): Flow<List<TransactionEntity>>
}

data class CategoryTotal(val categoryId: Long?, val total: Long, val rawCategoryName: String? = null)

data class MonthlySpendTotal(val yearMonth: String, val total: Long)
