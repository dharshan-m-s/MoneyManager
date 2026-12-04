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
 * The foreground activity starts this pass. Expensive full reconciliation is only needed after
 * a schema/accounting repair or when restoring a database without its companion preferences;
 * ordinary launches must not rescan every bill and card before screens can use the database.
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
        if (prefs.getInt(AccountingRepairPrefs.VERSION_KEY, 0) >=
            AccountingRepairPrefs.CURRENT_VERSION
        ) return@withLock

        // Database restore paths clear this repair version, so normal launches can trust the
        // cached projection and avoid opening a transaction just to scan account checkpoints.
        // Promote card legs of already-settled bills before the one-time account walk so legacy
        // offer-adjusted bills stop showing the discount as a card-side payment.
        billRepository.repairLegacyCardSettlements()
        accountingService.repairAndRecalculateAll()
        prefs.edit()
            .putInt(AccountingRepairPrefs.VERSION_KEY, AccountingRepairPrefs.CURRENT_VERSION)
            .apply()

        // A repair can change balances and due amounts, so reconcile after the one-time rebuild.
        runCatching { billRecurrenceService.reconcileAll(now) }
            .onFailure { Timber.e(it, "Bill reconciliation failed during startup") }
        // Card statements follow the card's billing cycle: recompute them from the card's own
        // transactions so the current bill amount can never lag behind the card.
        runCatching { creditCardBillingService.refreshAllCards(now) }
            .onFailure { Timber.e(it, "Credit-card statement refresh failed during startup") }
    }
}
