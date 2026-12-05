package com.moneymanager.app.data.repository

import androidx.room.withTransaction
import com.moneymanager.app.data.local.dao.AccountDao
import com.moneymanager.app.data.local.dao.AccountTransactionEffectDao
import com.moneymanager.app.data.local.dao.BillDao
import com.moneymanager.app.data.local.dao.TransactionDao
import com.moneymanager.app.data.local.db.MoneyManagerDatabase
import com.moneymanager.app.data.local.entity.AccountBalanceSource
import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.data.local.entity.AccountTransactionEffectEntity
import com.moneymanager.app.data.local.entity.TransactionEntity
import com.moneymanager.app.domain.accounting.AccountingEngine
import com.moneymanager.app.domain.accounting.AccountingEngine.AccountBalanceState
import com.moneymanager.app.domain.accounting.AccountingEngine.LedgerRow
import com.moneymanager.app.domain.accounting.TransactionClassifier
import com.moneymanager.app.domain.accounting.TransactionSemantics
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.domain.model.AccountTypeMetadataCodec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The persistence-facing wrapper around [AccountingEngine].
 *
 * All transaction writes funnel through this service. AccountingEngine classifies each row's
 * financial effect; a stable transaction-effect projection applies edits/deletes idempotently.
 * Current balances use interaction checkpoints, while transaction dates remain inputs to
 * reports and statement-cycle calculations.
 */
@Singleton
class AccountingService @Inject constructor(
    private val accountDao: AccountDao,
    private val effectDao: AccountTransactionEffectDao,
    private val transactionDao: TransactionDao,
    private val billDao: BillDao,
    private val creditCardBillingService: CreditCardBillingService,
    private val database: MoneyManagerDatabase
) {

    /**
     * A linked debit card is a spending view of its parent bank, not a second pot of money.
     * [owner] is the account whose ledger/checkpoint owns the balance; [ledgerAccounts] is the
     * parent plus all of its linked children, so the same rows are walked for either account.
     */
    private data class LedgerContext(
        val owner: AccountEntity,
        val ledgerAccounts: List<AccountEntity>
    )

    private fun TransactionEntity.from(accountType: AccountType, seq: Int) =
        AccountingEngine.LedgerRow.of(
            occurredAtEpochMillis = occurredAtEpochMillis,
            sequence = seq,
            creditMinorUnits = creditMinorUnits,
            debitMinorUnits = debitMinorUnits,
            semantics = TransactionClassifier.classify(txnSubType, txnKind, accountType),
            accountType = accountType,
            reportedBalanceMinorUnits = balanceSnapshotMinorUnits,
            reportedOutstandingMinorUnits = outstandingSnapshotMinorUnits,
            reportedAvailableLimitMinorUnits = availableLimitSnapshotMinorUnits
        )

    private fun ownerOf(account: AccountEntity, byId: Map<Long, AccountEntity>): AccountEntity {
        val parent = account.parentAccountId?.let { byId[it] }
        // A deleted parent no longer owns live money. Treat the child as its own owner so an
        // archived bank cannot keep resurrecting a hidden ledger for a visible linked card.
        return if (parent != null && !parent.deleted) parent else account
    }

    private fun contextFor(account: AccountEntity, all: List<AccountEntity>): LedgerContext {
        val byId = all.associateBy { it.id }
        val owner = ownerOf(account, byId)
        val ledgerAccounts = (listOf(owner) + all.filter { it.parentAccountId == owner.id })
            .distinctBy { it.id }
        return LedgerContext(owner, ledgerAccounts)
    }

    /** Engine-ledger rows for one account's own history (reconciliation reports only). */
    suspend fun ledgerRowsFor(account: AccountEntity): List<LedgerRow> =
        ledgerRowsFor(transactionDao.findByAccount(account.id), account.accountType)

    /** Convenience: build the ledger rows without a persisted account (used by the importer /
     *  reconciliation harness on candidate data). */
    fun ledgerRowsFor(
        rows: List<TransactionEntity>,
        accountType: AccountType
    ): List<LedgerRow> =
        rows.sortedWith(compareBy<TransactionEntity> { it.occurredAtEpochMillis }.thenBy { it.id })
            .mapIndexed { seq, txn -> txn.from(accountType, seq) }

    /**
     * The ledger rows for the money pool an account belongs to. Parent bank rows and linked
     * debit-card rows are merged exactly once and classified with the OWNER's account type, so a
     * card purchase is an ordinary asset movement instead of a phantom credit-card purchase.
     */
    private suspend fun consolidatedLedgerRowsFor(
        account: AccountEntity,
        all: List<AccountEntity>
    ): List<LedgerRow> {
        val context = contextFor(account, all)
        val rows = context.ledgerAccounts.flatMap { transactionDao.findByAccount(it.id) }
        return ledgerRowsFor(rows, context.owner.accountType)
    }

    /** Clock-equivalent of the engine's deterministic walk for the account's money pool. */
    suspend fun balanceStateFor(account: AccountEntity): AccountBalanceState =
        balanceStateFor(account, accountDao.findAll())

    private suspend fun balanceStateFor(
        account: AccountEntity,
        all: List<AccountEntity>
    ): AccountBalanceState =
        AccountingEngine.balanceState(consolidatedLedgerRowsFor(account, all))

    /** Every write that touches one member of a linked family must refresh the whole family. */
    private fun affectedAccountIds(
        requested: List<AccountEntity>,
        all: List<AccountEntity>
    ): Set<Long> {
        val result = mutableSetOf<Long>()
        for (account in requested) {
            result += account.id
            val parentId = account.parentAccountId
            if (parentId != null) {
                result += parentId
                result += all.filter { it.parentAccountId == parentId }.map { it.id }
            } else {
                result += all.filter { it.parentAccountId == account.id }.map { it.id }
            }
        }
        return result
    }

    /** Recomputed derived-state for one or more accounts, persisted. Deterministic. */
    suspend fun recalculateAccounts(accountIds: Set<Long>) {
        if (accountIds.isEmpty()) return
        database.withTransaction {
            val all = accountDao.findAll()
            val affected = affectedAccountIds(accountDao.findByIds(accountIds), all)
            recalculate(all.filter { it.id in affected }, all)
        }
    }

    /** Establish a user-confirmed asset balance and fold all current transaction effects into it. */
    suspend fun establishBalanceCheckpoint(accountId: Long, amountMinorUnits: Long) {
        database.withTransaction {
            val all = accountDao.findAll()
            val target = all.firstOrNull { it.id == accountId } ?: error("Account no longer exists")
            val owner = contextFor(target, all).owner
            effectDao.rebaseAccount(owner.id)
            val current = accountDao.findById(owner.id) ?: owner
            accountDao.update(
                current.copy(
                    currentBalanceMinorUnits = amountMinorUnits,
                    interactionBalanceCheckpointMinorUnits = amountMinorUnits,
                    manualBalanceOverrideMinorUnits = amountMinorUnits,
                    manualBalanceOverrideAtEpochMillis = System.currentTimeMillis(),
                    updatedAtEpochMillis = System.currentTimeMillis()
                )
            )
        }
    }

    /** Establish a user-confirmed card liability without folding it into the asset balance. */
    suspend fun establishOutstandingCheckpoint(accountId: Long, amountMinorUnits: Long) {
        database.withTransaction {
            val card = accountDao.findById(accountId) ?: error("Credit card no longer exists")
            require(card.accountType == AccountType.CREDIT_CARD) { "Account is not a credit card" }
            effectDao.rebaseAccount(card.id)
            val current = accountDao.findById(card.id) ?: card
            accountDao.update(
                current.copy(
                    outstandingMinorUnits = amountMinorUnits,
                    interactionOutstandingCheckpointMinorUnits = amountMinorUnits,
                    availableLimitMinorUnits = current.creditLimitMinorUnits?.minus(amountMinorUnits)
                        ?: current.availableLimitMinorUnits,
                    updatedAtEpochMillis = System.currentTimeMillis()
                )
            )
        }
    }

    /**
     * Apply a newly imported reported snapshot as an explicit baseline. Historical imported
     * movements after that snapshot are replayed by transaction date, while already-applied
     * user interaction deltas are carried forward regardless of their transaction dates.
     */
    suspend fun rebaseImportedSnapshot(
        accountId: Long,
        balanceSnapshotMinorUnits: Long?,
        outstandingSnapshotMinorUnits: Long?,
        snapshotAtEpochMillis: Long?
    ) {
        if (balanceSnapshotMinorUnits == null && outstandingSnapshotMinorUnits == null) return
        database.withTransaction {
            val all = accountDao.findAll()
            val account = all.firstOrNull { it.id == accountId } ?: return@withTransaction
            val owner = contextFor(account, all).owner
            val context = contextFor(owner, all)
            val rows = context.ledgerAccounts.flatMap { transactionDao.findByAccount(it.id) }
                .distinctBy { it.id }
            val allAccountIds = context.ledgerAccounts.map { it.id }.toSet()
            val allTransactions = transactionDao.findAllForExport()
            // Query by the single owner account rather than binding every transaction ID.
            // Large historical imports can exceed SQLite's host-parameter limit (999 on many
            // devices), which otherwise aborts the entire CSV import during snapshot rebasing.
            val existingEffects = effectDao.findForAccount(owner.id)
                .associateBy { it.transactionId to it.accountId }
            val priorBalanceDelta = if (snapshotAtEpochMillis == null) {
                effectDao.balanceDeltaForAccount(owner.id)
            } else {
                allTransactions.asSequence()
                    .filter { it.createdAtEpochMillis > snapshotAtEpochMillis || it.updatedAtEpochMillis > snapshotAtEpochMillis }
                    .mapNotNull { existingEffects[it.id to owner.id] }
                    .sumOf { it.currentBalanceEffectMinorUnits - it.baselineBalanceEffectMinorUnits }
            }
            val priorLiabilityDelta = if (snapshotAtEpochMillis == null) {
                effectDao.liabilityDeltaForAccount(owner.id)
            } else {
                allTransactions.asSequence()
                    .filter { it.createdAtEpochMillis > snapshotAtEpochMillis || it.updatedAtEpochMillis > snapshotAtEpochMillis }
                    .mapNotNull { existingEffects[it.id to owner.id] }
                    .sumOf { it.currentLiabilityEffectMinorUnits - it.baselineLiabilityEffectMinorUnits }
            }
            val legacySettlementAdjustment = if (outstandingSnapshotMinorUnits != null) {
                billDao.sumUnreflectedSettlementAdjustmentsForAccount(
                    owner.id,
                    afterEpochMillis = snapshotAtEpochMillis ?: Long.MIN_VALUE
                )
            } else 0L
            var postSnapshotBalance = 0L
            var postSnapshotLiability = 0L
            if (snapshotAtEpochMillis != null) {
                for (txn in rows) {
                    if (!txn.isHistoricalImport || txn.occurredAtEpochMillis <= snapshotAtEpochMillis) continue
                    val semantics = TransactionClassifier.classify(txn.txnSubType, txn.txnKind, owner.accountType)
                    val movement = AccountingEngine.movementFor(semantics, txn.creditMinorUnits, txn.debitMinorUnits)
                    val baseline = existingEffects[txn.id to owner.id]
                    postSnapshotBalance += baseline?.baselineBalanceEffectMinorUnits
                        ?: movement.ledgerDeltaMinorUnits
                    postSnapshotLiability += baseline?.baselineLiabilityEffectMinorUnits
                        ?: movement.cardOutstandingDeltaMinorUnits
                }
            }
            val now = System.currentTimeMillis()
            val updatedOwner = owner.copy(
                currentBalanceMinorUnits = balanceSnapshotMinorUnits?.plus(postSnapshotBalance)?.plus(priorBalanceDelta)
                    ?: owner.currentBalanceMinorUnits,
                interactionBalanceCheckpointMinorUnits = balanceSnapshotMinorUnits
                    ?.plus(postSnapshotBalance)?.plus(priorBalanceDelta)
                    ?: owner.interactionBalanceCheckpointMinorUnits,
                outstandingMinorUnits = outstandingSnapshotMinorUnits?.plus(postSnapshotLiability)
                    ?.plus(priorLiabilityDelta)?.minus(legacySettlementAdjustment)
                    ?: owner.outstandingMinorUnits,
                interactionOutstandingCheckpointMinorUnits = outstandingSnapshotMinorUnits
                    ?.plus(postSnapshotLiability)?.plus(priorLiabilityDelta)?.minus(legacySettlementAdjustment)
                    ?: owner.interactionOutstandingCheckpointMinorUnits,
                lastReportedBalanceMinorUnits = balanceSnapshotMinorUnits ?: owner.lastReportedBalanceMinorUnits,
                lastReportedAtEpochMillis = snapshotAtEpochMillis ?: owner.lastReportedAtEpochMillis,
                updatedAtEpochMillis = now
            )
            accountDao.update(updatedOwner)
            syncTransactionEffects(
                accounts = context.ledgerAccounts,
                all = all,
                previousAccounts = all.filter { it.id in allAccountIds }
                    .associateBy { it.id }
            )
            effectDao.rebaseAccount(owner.id)
        }
    }

    private suspend fun recalculate(accounts: List<AccountEntity>, all: List<AccountEntity>) {
        if (accounts.isEmpty()) return
        val requestedIds = accounts.map { it.id }.toSet()
        val refreshIds = affectedAccountIds(accounts, all)
        val refreshAccounts = accountDao.findByIds(refreshIds)
        val beforeSyncById = refreshAccounts.associateBy { it.id }
        val ownersToInitialize = refreshAccounts.map { ownerOf(it, beforeSyncById) }.distinctBy { it.id }
        for (owner in ownersToInitialize) {
            if (owner.interactionBalanceCheckpointMinorUnits == null ||
                (owner.accountType == AccountType.CREDIT_CARD && owner.interactionOutstandingCheckpointMinorUnits == null)
            ) {
                accountDao.update(
                    owner.copy(
                        // Preserve the balance the user already had. Historical rows cannot
                        // prove whether an old stored value is correct, so startup never
                        // replaces it with a reconstruction.
                        interactionBalanceCheckpointMinorUnits = owner.interactionBalanceCheckpointMinorUnits
                            ?: owner.currentBalanceMinorUnits,
                        interactionOutstandingCheckpointMinorUnits = if (owner.accountType == AccountType.CREDIT_CARD) {
                            owner.interactionOutstandingCheckpointMinorUnits ?: owner.outstandingMinorUnits ?: 0L
                        } else owner.interactionOutstandingCheckpointMinorUnits
                    )
                )
            }
        }
        val refreshedAll = accountDao.findAll()
        val refreshedById = refreshedAll.associateBy { it.id }
        val accountsToRefresh = refreshedAll.filter { it.id in refreshIds }
        syncTransactionEffects(accountsToRefresh, refreshedAll, beforeSyncById)
        val byId = refreshedById
        val persistAccounts = refreshedAll.filter { it.id in requestedIds || it.id in refreshIds }
        val owners = persistAccounts.map { ownerOf(it, byId) }.distinctBy { it.id }
        val states = owners.associateWith { balanceStateFor(it, refreshedAll) }
        for (account in persistAccounts) {
            val owner = ownerOf(account, byId)
            persist(account, owner, states.getValue(owner), refreshedAll)
        }
        refreshCreditCardStatements(persistAccounts)
    }

    /**
     * Reconcile transaction effects by stable transaction ID, independently of occurrence
     * dates. Baseline effects are immutable until the user establishes a new checkpoint;
     * current effects follow transaction edits, account moves and deletions.
     */
    private suspend fun syncTransactionEffects(
        accounts: List<AccountEntity>,
        all: List<AccountEntity>,
        previousAccounts: Map<Long, AccountEntity>
    ) {
        if (accounts.isEmpty()) return
        val accountIds = accounts.map { it.id }.toSet()
        val transactions = accounts.flatMap { transactionDao.findByAccount(it.id) }.distinctBy { it.id }
        val existing = effectDao.findForAccounts(accountIds)
        val effectsByTransaction = existing.groupBy { it.transactionId }
        val inserts = mutableListOf<AccountTransactionEffectEntity>()
        val updates = mutableListOf<AccountTransactionEffectEntity>()
        val processed = mutableSetOf<Long>()

        for (transaction in transactions) {
            processed += transaction.id
            val source = all.firstOrNull { it.id == transaction.accountId } ?: continue
            val owner = contextFor(source, all).owner
            val semantics = TransactionClassifier.classify(
                transaction.txnSubType, transaction.txnKind, owner.accountType
            )
            val movement = AccountingEngine.movementFor(
                semantics, transaction.creditMinorUnits, transaction.debitMinorUnits
            )
            val current = mapOf(owner.id to (movement.ledgerDeltaMinorUnits to movement.cardOutstandingDeltaMinorUnits))
            val oldRows = effectsByTransaction[transaction.id].orEmpty().associateBy { it.accountId }
            val targetIds = oldRows.keys + current.keys
            val isUninitializedAccount = previousAccounts[owner.id]?.interactionBalanceCheckpointMinorUnits == null
            for (targetId in targetIds) {
                val old = oldRows[targetId]
                val newEffect = current[targetId] ?: (0L to 0L)
                if (old == null) {
                    val baseline = if (isUninitializedAccount) newEffect else (0L to 0L)
                    inserts += AccountTransactionEffectEntity(
                        transactionId = transaction.id,
                        accountId = targetId,
                        baselineBalanceEffectMinorUnits = baseline.first,
                        currentBalanceEffectMinorUnits = newEffect.first,
                        baselineLiabilityEffectMinorUnits = baseline.second,
                        currentLiabilityEffectMinorUnits = newEffect.second
                    )
                } else if (old.currentBalanceEffectMinorUnits != newEffect.first ||
                    old.currentLiabilityEffectMinorUnits != newEffect.second
                ) {
                    updates += old.copy(
                        currentBalanceEffectMinorUnits = newEffect.first,
                        currentLiabilityEffectMinorUnits = newEffect.second
                    )
                }
            }
        }

        // A missing transaction means it was deleted. Keep its baseline row and clear only the
        // current effect so retries cannot reverse the deletion more than once.
        existing.filter { it.transactionId !in processed }.forEach { old ->
            if (old.currentBalanceEffectMinorUnits != 0L || old.currentLiabilityEffectMinorUnits != 0L) {
                updates += old.copy(
                    currentBalanceEffectMinorUnits = 0L,
                    currentLiabilityEffectMinorUnits = 0L
                )
            }
        }
        if (inserts.isNotEmpty()) effectDao.insertIgnore(inserts)
        if (updates.isNotEmpty()) effectDao.update(updates.distinctBy { it.transactionId to it.accountId })
    }

    /**
     * A credit card's "current bill amount" IS its current statement, so it is refreshed from
     * the card's ledger right after the balances moved - and the card's linked bill is
     * reconciled with it. This is the single funnel every account-changing write goes through,
     * so no path can leave a card's statement behind the card's transactions.
     */
    private suspend fun refreshCreditCardStatements(accounts: List<AccountEntity>) {
        for (account in accounts) {
            if (account.accountType != AccountType.CREDIT_CARD) continue
            creditCardBillingService.refreshCard(account.id)
        }
    }

    /**
     * Old builds kept a linked debit card's spending out of the parent bank's balance. Capture
     * the value the user already sees as a checkpoint BEFORE switching to the consolidated
     * ledger, so enabling this model never makes historical card spending disappear twice.
     */
    suspend fun preserveExistingLinkedBalances() {
        database.withTransaction {
            val all = accountDao.findAll()
            // On first startup there is no interaction projection yet. Let migration bootstrap
            // each account from its stored value and baseline the ledger instead of turning a
            // possibly stale display into a new checkpoint here.
            if (all.any { it.interactionBalanceCheckpointMinorUnits == null }) return@withTransaction
            syncTransactionEffects(all, all, all.associateBy { it.id })
            for (account in all) {
                effectDao.rebaseAccount(account.id)
                if (account.parentAccountId != null) continue
                accountDao.update(
                    account.copy(
                        interactionBalanceCheckpointMinorUnits = account.currentBalanceMinorUnits,
                        interactionOutstandingCheckpointMinorUnits = if (account.accountType == AccountType.CREDIT_CARD) {
                            account.outstandingMinorUnits
                        } else account.interactionOutstandingCheckpointMinorUnits,
                        updatedAtEpochMillis = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    /**
     * Older builds treated a prepaid card's funding bank as `parentAccountId`, which made the
     * card mirror the bank's ledger. A prepaid card owns its own stored value, so move that link
     * into metadata and freeze the balance the user already sees before recalculation. The bank
     * row is never duplicated, deleted or credited by this migration.
     */
    suspend fun repairPrepaidFundingLinks() {
        val all = accountDao.findAll()
        val byId = all.associateBy { it.id }
        val now = System.currentTimeMillis()
        for (card in all.filter {
            it.accountType == AccountType.PREPAID_CARD && it.parentAccountId != null
        }) {
            val bank = card.parentAccountId?.let { byId[it] }
            if (bank == null || bank.accountType != AccountType.BANK) continue
            val metadata = AccountTypeMetadataCodec.decode(card.metadataJson)
            accountDao.update(
                card.copy(
                    parentAccountId = null,
                    metadataJson = AccountTypeMetadataCodec.encode(
                        metadata.copy(
                            fundingBankAccountId = metadata.fundingBankAccountId
                                .takeIf { it.isNotBlank() } ?: bank.id.toString()
                        )
                    ),
                    // Leave the interaction checkpoint unset so first reconciliation captures
                    // this preserved value and baselines the detached historical ledger once.
                    interactionBalanceCheckpointMinorUnits = null,
                    updatedAtEpochMillis = now
                )
            )
        }
    }

    /** Repair legacy imported account metadata before any screen reads derived balances. */
    suspend fun repairAndRecalculateAll() {
        database.withTransaction {
            accountDao.repairMoneyviewCashAccount()
            repairPrepaidFundingLinks()
            recalculateAll()
        }
    }

    suspend fun recalculateAll() {
        database.withTransaction {
            val all = accountDao.findAll()
            recalculate(all, all)
        }
    }

    /**
     * Persists a derived state computed for [owner] onto [target]. For an ordinary account both
     * are the same row; for a linked debit card the parent's balance/checkpoint is mirrored so
     * every screen, edit form and export sees one shared number without duplicating a ledger.
     */
    private suspend fun persist(
        target: AccountEntity,
        owner: AccountEntity,
        state: AccountBalanceState,
        all: List<AccountEntity>
    ) {
        val now = System.currentTimeMillis()
        val isCard = owner.accountType == AccountType.CREDIT_CARD
        val context = contextFor(owner, all)
        val ledger = if (isCard) consolidatedLedgerRowsFor(owner, all) else emptyList()

        // ----------------------------------------------------------------
        // Balance (non-card accounts)
        // ----------------------------------------------------------------
        // Keep the chronological calculation as a diagnostic/reporting value. It never
        // overwrites the interaction-driven current balance below.
        val autoBalance = when (owner.balanceSource) {
            AccountBalanceSource.ESTIMATED -> if (state.lastReportedBalanceMinorUnits != null) {
                state.lastReportedBalanceMinorUnits + state.adjustedCreditMinorUnits - state.adjustedDebitMinorUnits
            } else {
                state.calculatedBalanceMinorUnits
            }
            AccountBalanceSource.REPORTED -> owner.lastReportedBalanceMinorUnits ?: state.calculatedBalanceMinorUnits
        }

        // Preserve legacy fields for backup compatibility. They no longer drive current balance.
        var balanceAdjustment = owner.manualBalanceAdjustmentMinorUnits
        if (!isCard && owner.manualBalanceOverrideMinorUnits != null && balanceAdjustment == null) {
            balanceAdjustment = AccountingEngine.checkpointAdjustment(
                enteredBalanceMinorUnits = owner.currentBalanceMinorUnits,
                derivedBalanceMinorUnits = autoBalance
            )
        }
        val interactionCheckpoint = owner.interactionBalanceCheckpointMinorUnits
            ?: owner.currentBalanceMinorUnits
        val displayedBalance = interactionCheckpoint + effectDao.balanceDeltaForAccount(owner.id)

        // ----------------------------------------------------------------
        // Credit-card outstanding
        // ----------------------------------------------------------------
        // Keep the old chronological outstanding walk for migration diagnostics only. The
        // interaction checkpoint plus transaction effects below drives live card liability.
        var checkpointAmount = owner.outstandingCheckpointMinorUnits
        var checkpointAt = owner.outstandingCheckpointAtEpochMillis
        val checkpointWatermark = owner.outstandingCheckpointTransactionId
        val historicalOutstanding = if (isCard) {
            if (checkpointAmount != null && checkpointWatermark != null) {
                val postCheckpoint = context.ledgerAccounts
                    .flatMap { transactionDao.findByAccount(it.id) }
                    .filter { it.id > checkpointWatermark && !it.isHistoricalImport }
                checkpointAmount + ledgerRowsFor(postCheckpoint, owner.accountType)
                    .sumOf { it.movement.cardOutstandingDeltaMinorUnits }
            } else {
                state.outstandingMinorUnits ?: ledger.sumOf { it.movement.cardOutstandingDeltaMinorUnits }
            }
        } else 0L
        var checkoutAdjustment = owner.outstandingAdjustmentMinorUnits
        if (isCard && checkpointWatermark == null && checkoutAdjustment == null && owner.outstandingMinorUnits != null) {
            // One-time capture of the value an existing user already sees.
            checkoutAdjustment = AccountingEngine.checkpointAdjustment(
                enteredBalanceMinorUnits = owner.outstandingMinorUnits,
                derivedBalanceMinorUnits = historicalOutstanding
            )
            checkpointAmount = owner.outstandingMinorUnits
            checkpointAt = owner.updatedAtEpochMillis
        }
        // A full-settlement discount is included in the card-side credit on current builds.
        // Only legacy rows where the card leg still equals the smaller bank debit are
        // subtracted here, so the same bill never reduces the outstanding twice.
        val baseOutstanding = if (isCard) {
            owner.interactionOutstandingCheckpointMinorUnits
                ?: owner.outstandingMinorUnits
                ?: historicalOutstanding
        } else owner.outstandingMinorUnits
        val baseEffectiveOutstanding = if (isCard && baseOutstanding != null) {
            baseOutstanding + effectDao.liabilityDeltaForAccount(owner.id)
        } else baseOutstanding
        // Legacy settlements credited only the bank debit to the card. Subtract the discount
        // that is still missing from the card leg exactly once; current builds already credit the
        // full settled amount, so the helper returns zero for those rows.
        val legacySettlementAdjustments = if (isCard) {
            billDao.sumUnreflectedSettlementAdjustmentsForAccount(
                owner.id,
                afterEpochMillis = checkpointAt ?: Long.MIN_VALUE
            )
        } else 0L
        val effectiveOutstanding = baseEffectiveOutstanding?.minus(legacySettlementAdjustments)
        // The limit the USER typed wins over the one the engine can derive from imported
        // statement snapshots - otherwise an imported card's limit could never be corrected.
        val creditLimit = if (isCard) {
            owner.creditLimitOverrideMinorUnits
                ?: state.creditLimitMinorUnits
                ?: owner.creditLimitMinorUnits
        } else owner.creditLimitMinorUnits
        val availableLimit = if (isCard && creditLimit != null && effectiveOutstanding != null) {
            creditLimit - effectiveOutstanding
        } else {
            owner.availableLimitMinorUnits
        }
        // The card is a view of the parent's money: it must never keep its own manual override.
        val linkedChild = owner.id != target.id

        val updated = target.copy(
            startingBalanceMinorUnits = state.startingBalanceMinorUnits,
            calculatedBalanceMinorUnits = state.calculatedBalanceMinorUnits,
            calculatedBalanceFromHistoryMinorUnits = state.calculatedBalanceFromHistoryMinorUnits,
            currentBalanceMinorUnits = displayedBalance,
            totalCreditMinorUnits = state.totalCreditMinorUnits,
            totalDebitMinorUnits = state.totalDebitMinorUnits,
            transferInMinorUnits = state.transferInMinorUnits,
            transferOutMinorUnits = state.transferOutMinorUnits,
            adjustedCreditMinorUnits = state.adjustedCreditMinorUnits,
            adjustedDebitMinorUnits = state.adjustedDebitMinorUnits,
            lastReportedBalanceMinorUnits = state.lastReportedBalanceMinorUnits
                ?: owner.lastReportedBalanceMinorUnits,
            lastReportedAtEpochMillis = state.lastReportedAtEpochMillis
                ?: owner.lastReportedAtEpochMillis,
            // The override is the value the user entered, not the running balance: later
            // movements still change currentBalanceMinorUnits without rewriting the checkpoint.
            manualBalanceOverrideMinorUnits = when {
                linkedChild -> null
                else -> target.manualBalanceOverrideMinorUnits
            },
            manualBalanceOverrideAtEpochMillis = if (linkedChild) null else target.manualBalanceOverrideAtEpochMillis,
            manualBalanceAdjustmentMinorUnits = if (isCard) target.manualBalanceAdjustmentMinorUnits else balanceAdjustment,
            outstandingCheckpointMinorUnits = if (isCard) checkpointAmount else target.outstandingCheckpointMinorUnits,
            outstandingCheckpointAtEpochMillis = if (isCard) checkpointAt else target.outstandingCheckpointAtEpochMillis,
            outstandingCheckpointTransactionId = if (isCard) owner.outstandingCheckpointTransactionId else target.outstandingCheckpointTransactionId,
            outstandingAdjustmentMinorUnits = if (isCard) checkoutAdjustment else target.outstandingAdjustmentMinorUnits,
            outstandingMinorUnits = if (isCard) effectiveOutstanding else target.outstandingMinorUnits,
            availableLimitMinorUnits = if (isCard) availableLimit else target.availableLimitMinorUnits,
            creditLimitMinorUnits = if (isCard) creditLimit else target.creditLimitMinorUnits,
            updatedAtEpochMillis = now
        )
        accountDao.update(updated)
    }

    /** Highest transaction id currently recorded for an account. */
    suspend fun transactionWatermarkFor(accountId: Long): Long =
        transactionDao.maxIdForAccount(accountId)

    /** The engine-derived balance/outstanding BEFORE any user checkpoint. Screens that save a
     *  new checkpoint use this as the offset baseline. A linked card resolves to its parent. */
    suspend fun derivedBalancesFor(account: AccountEntity): DerivedAccountBalances =
        derivedBalancesFor(account, accountDao.findAll())

    private suspend fun derivedBalancesFor(
        account: AccountEntity,
        all: List<AccountEntity>
    ): DerivedAccountBalances {
        val owner = contextFor(account, all).owner
        val state = balanceStateFor(owner, all)
        val autoBalance = when (owner.balanceSource) {
            AccountBalanceSource.ESTIMATED -> if (state.lastReportedBalanceMinorUnits != null) {
                state.lastReportedBalanceMinorUnits + state.adjustedCreditMinorUnits - state.adjustedDebitMinorUnits
            } else {
                state.calculatedBalanceMinorUnits
            }
            AccountBalanceSource.REPORTED -> owner.lastReportedBalanceMinorUnits ?: state.calculatedBalanceMinorUnits
        }
        val baseOutstanding = state.outstandingMinorUnits
            ?: consolidatedLedgerRowsFor(owner, all).sumOf { it.movement.cardOutstandingDeltaMinorUnits }
        return DerivedAccountBalances(autoBalance, baseOutstanding)
    }

    data class DerivedAccountBalances(
        val autoBalanceMinorUnits: Long,
        val baseOutstandingMinorUnits: Long
    )

    /** Full reconciliation across every account - the Data-Integrity report source. */
    suspend fun fullReconciliation(): List<AccountingEngine.AccountReconciliation> {
        val result = mutableListOf<AccountingEngine.AccountReconciliation>()
        for (account in accountDao.findAll()) {
            val rows = ledgerRowsFor(account)
            result.add(
                AccountingEngine.reconcile(
                    sourceAccountId = account.sourceAccountId,
                    institutionName = account.institutionName,
                    accountType = account.accountType,
                    active = account.active,
                    hidden = account.hide,
                    rows = rows
                )
            )
        }
        return result.sortedBy { it.accountType.name }
    }

    /** Number of transactions whose classification hit the Ambiguous fallback, for auditing. */
    suspend fun ambiguousClassificationCount(): Int {
        var ambiguous = 0
        for (account in accountDao.findAll()) {
            ledgerRowsFor(account).forEach { if (it.semantics == TransactionSemantics.AMBIGUOUS) ambiguous++ }
        }
        return ambiguous
    }
}
