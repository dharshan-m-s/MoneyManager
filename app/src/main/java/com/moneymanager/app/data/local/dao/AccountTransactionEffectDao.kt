package com.moneymanager.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.moneymanager.app.data.local.entity.AccountTransactionEffectEntity

@Dao
interface AccountTransactionEffectDao {
    @Query("SELECT * FROM account_transaction_effects WHERE accountId IN (:accountIds)")
    suspend fun findForAccounts(accountIds: Set<Long>): List<AccountTransactionEffectEntity>

    @Query("SELECT * FROM account_transaction_effects WHERE accountId = :accountId")
    suspend fun findForAccount(accountId: Long): List<AccountTransactionEffectEntity>

    @Query("SELECT * FROM account_transaction_effects WHERE transactionId IN (:transactionIds)")
    suspend fun findForTransactions(transactionIds: Set<Long>): List<AccountTransactionEffectEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(rows: List<AccountTransactionEffectEntity>)

    @Update
    suspend fun update(rows: List<AccountTransactionEffectEntity>)

    @Query("SELECT COALESCE(SUM(currentBalanceEffectMinorUnits - baselineBalanceEffectMinorUnits), 0) FROM account_transaction_effects WHERE accountId = :accountId")
    suspend fun balanceDeltaForAccount(accountId: Long): Long

    @Query("SELECT COALESCE(SUM(currentLiabilityEffectMinorUnits - baselineLiabilityEffectMinorUnits), 0) FROM account_transaction_effects WHERE accountId = :accountId")
    suspend fun liabilityDeltaForAccount(accountId: Long): Long

    /** Fold the current effects on this account into a newly confirmed checkpoint. */
    @Query("UPDATE account_transaction_effects SET baselineBalanceEffectMinorUnits = currentBalanceEffectMinorUnits, baselineLiabilityEffectMinorUnits = currentLiabilityEffectMinorUnits WHERE accountId = :accountId")
    suspend fun rebaseAccount(accountId: Long)
}
