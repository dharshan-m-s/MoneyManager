package com.moneymanager.app.startup

import android.content.Context
import com.moneymanager.app.AccountingRepairPrefs
import com.moneymanager.app.data.repository.AccountingService
import com.moneymanager.app.data.repository.BillRepository
import com.moneymanager.app.data.repository.CreditCardBillingService
import com.moneymanager.app.domain.billing.BillRecurrenceService
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber

/**
 * One serialized entry point for everything that has to happen before account screens read
 * persisted balances.
 *
 * Both [com.moneymanager.app.MoneyManagerApp] and [com.moneymanager.app.MainActivity] start a
 * maintenance pass on launch. Without a shared lock those passes can interleave: a pass that
 * read a card before an upgrade repair could write its stale estimate after the repaired value
 * was persisted, leaving the user with the wrong number until the next foreground refresh.
 *
 * The [Mutex] makes the order deterministic. Whoever runs first performs the one-time repair,
 * and every later pass waits for it to finish before reconciling bills and refreshing cards.
 */
@Singleton
class StartupMaintenance @Inject constructor(
    @ApplicationContext private val context: Context,
    private val accountingService: AccountingService,
    private val billRepository: BillRepository,
    private val billRecurrenceService: BillRecurrenceService,
    private val creditCardBillingService: CreditCardBillingService
) {

    private val mutex = Mutex()

    suspend fun run(now: Long = System.currentTimeMillis()) = mutex.withLock {
        val prefs = context.getSharedPreferences(
            AccountingRepairPrefs.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        if (prefs.getInt(AccountingRepairPrefs.VERSION_KEY, 0) <
            AccountingRepairPrefs.CURRENT_VERSION
        ) {
            // Promote card legs of already-settled bills to the full settled amount before
            // the account walk runs, so old offer-adjusted bills stop showing the discount
            // as a remaining balance in the credit-card transaction list.
            billRepository.repairLegacyCardSettlements()
            accountingService.repairAndRecalculateAll()
            prefs.edit()
                .putInt(AccountingRepairPrefs.VERSION_KEY, AccountingRepairPrefs.CURRENT_VERSION)
                .apply()
        } else {
            // Room backups can be restored independently of the companion preference file.
            // Reconciliation is idempotent, so always run the event projection once on startup
            // to initialize any checkpoint columns introduced by a database-only restore.
            accountingService.recalculateAll()
        }

        // Reconcile after any repair has finished. Running this under the same lock prevents
        // another startup pass from replacing freshly calculated card/bill state with a stale
        // full-entity copy.
        runCatching { billRecurrenceService.reconcileAll(now) }
            .onFailure { Timber.e(it, "Bill reconciliation failed during startup") }
        // Card statements follow the card's billing cycle: recompute them from the card's own
        // transactions so the current bill amount can never lag behind the card.
        runCatching { creditCardBillingService.refreshAllCards(now) }
            .onFailure { Timber.e(it, "Credit-card statement refresh failed during startup") }
    }
}
