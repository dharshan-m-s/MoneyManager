package com.moneymanager.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index

/**
 * The amount a transaction contributed when the account checkpoint was established and its
 * current ledger effect. The balance pipeline sums current minus baseline by account. Keeping
 * the baseline per account lets an account change reverse the old side and add the new side,
 * while retries and startup reconciliation remain idempotent.
 *
 * No foreign key is intentional: deleting a transaction must leave its baseline row available
 * long enough for reconciliation to reverse its effect exactly once.
 */
@Entity(
    tableName = "account_transaction_effects",
    primaryKeys = ["transactionId", "accountId"],
    indices = [Index("accountId")]
)
data class AccountTransactionEffectEntity(
    val transactionId: Long,
    val accountId: Long,
    val baselineBalanceEffectMinorUnits: Long,
    val currentBalanceEffectMinorUnits: Long,
    val baselineLiabilityEffectMinorUnits: Long,
    val currentLiabilityEffectMinorUnits: Long
)
