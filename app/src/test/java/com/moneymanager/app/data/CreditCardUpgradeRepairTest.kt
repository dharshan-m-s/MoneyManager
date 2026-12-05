package com.moneymanager.app.data

import android.content.Context
import androidx.room.Room
import com.moneymanager.app.AccountingRepairPrefs
import com.moneymanager.app.data.local.db.MoneyManagerDatabase
import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.data.local.entity.BillEntity
import com.moneymanager.app.data.local.entity.BillInstanceEntity
import com.moneymanager.app.data.local.entity.BillerType
import com.moneymanager.app.data.local.entity.BillingCycle
import com.moneymanager.app.data.repository.BackupManager
import com.moneymanager.app.data.repository.BillRepository
import com.moneymanager.app.data.repository.NewTransactionInput
import com.moneymanager.app.data.repository.TransactionRepository
import com.moneymanager.app.domain.billing.BillSchedule
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.domain.model.AccountTypeMetadataCodec
import com.moneymanager.app.domain.model.BusinessPersonal
import com.moneymanager.app.domain.model.Money
import com.moneymanager.app.domain.model.PaymentType
import com.moneymanager.app.startup.StartupMaintenance
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Upgrading from the broken release must repair the wrong numbers that release persisted.
 *
 * The broken build stored the card's whole outstanding as "Statement due", let reconciliation
 * overwrite the linked bill's estimate, and could leave a closed-cycle occurrence equal to the
 * running total. None of that is user-authored data, so the one-time startup repair recomputes
 * it from the ledger without touching manual checkpoints or paid history.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class CreditCardUpgradeRepairTest {

    private lateinit var context: Context
    private lateinit var db: MoneyManagerDatabase
    private lateinit var transactions: TransactionRepository
    private lateinit var maintenance: StartupMaintenance

    private val now = at(2026, 12, 1)

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        db = Room.inMemoryDatabaseBuilder(context, MoneyManagerDatabase::class.java)
            .allowMainThreadQueries().build()
        val accounting = db.accountingService()
        val backup = BackupManager(context, db, db.transactionDao(), db.accountDao(), db.categoryDao())
        val bills = BillRepository(
            database = db,
            billDao = db.billDao(),
            transactionDao = db.transactionDao(),
            accountDao = db.accountDao(),
            accountingService = accounting,
            billRecurrenceService = db.billRecurrenceService(),
            backupManager = backup
        )
        transactions = TransactionRepository(
            database = db,
            transactionDao = db.transactionDao(),
            accountDao = db.accountDao(),
            categoryDao = db.categoryDao(),
            billDao = db.billDao(),
            accountingService = accounting,
            backupManager = backup,
            attachmentRepository = com.moneymanager.app.data.repository.AttachmentRepository(
                context, db.transactionAttachmentDao()
            ),
            billRepository = bills
        )
        maintenance = StartupMaintenance(
            context = context,
            accountingService = accounting,
            billRepository = bills,
            billRecurrenceService = db.billRecurrenceService(),
            creditCardBillingService = db.creditCardBillingService()
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun at(year: Int, month: Int, day: Int): Long =
        BillSchedule.epochOf(LocalDate.of(year, month, day))

    private suspend fun purchase(cardId: Long, amount: Long, whenMillis: Long) {
        transactions.addTransaction(
            NewTransactionInput(
                occurredAtEpochMillis = whenMillis,
                accountId = cardId,
                categoryId = null,
                rawCategoryName = "Shopping",
                merchantReceiverSender = "Amazon",
                amount = Money(amount),
                isIncome = false,
                paymentType = PaymentType.CREDIT_CARD,
                businessPersonal = BusinessPersonal.PERSONAL,
                notes = null,
                reimbursable = false
            )
        )
    }

    private suspend fun insertCardWithBrokenStoredValues(): Long {
        // 28 Oct - 27 Nov closes with 5,000 + 2,000 = 7,000 and falls due on 18 Dec.
        // The 3,000 purchase on 28 Nov belongs to the running 28 Nov - 27 Dec cycle.
        val cardId = db.accountDao().insert(
            AccountEntity(
                sourceAccountId = "upgrade-card-${System.nanoTime()}",
                institutionName = "HDFC Regalia",
                nickname = "Regalia",
                accountType = AccountType.CREDIT_CARD,
                businessPersonal = BusinessPersonal.PERSONAL,
                openingBalanceMinorUnits = 0,
                currentBalanceMinorUnits = 0,
                interactionBalanceCheckpointMinorUnits = 0,
                creditLimitMinorUnits = 100_000L,
                availableLimitMinorUnits = 90_000L,
                outstandingMinorUnits = 0L,
                billAmountMinorUnits = 0L,
                billingCycleStartDay = 28,
                dueDate = at(2026, 12, 18),
                createdAtEpochMillis = 0,
                updatedAtEpochMillis = 0
            )
        )
        purchase(cardId, 5_000L, at(2026, 10, 29))
        purchase(cardId, 2_000L, at(2026, 11, 27))
        purchase(cardId, 3_000L, at(2026, 11, 28))
        // The broken release had already persisted the card's running total and the total as
        // its bill amount; no user checkpoint exists on this card.
        val broken = db.accountDao().findById(cardId)!!
        db.accountDao().update(
            broken.copy(
                outstandingMinorUnits = 10_000L,
                billAmountMinorUnits = 10_000L,
                outstandingCheckpointMinorUnits = null,
                outstandingCheckpointAtEpochMillis = null,
                outstandingCheckpointTransactionId = null,
                outstandingAdjustmentMinorUnits = null
            )
        )
        return cardId
    }

    private suspend fun insertBrokenLinkedBill(cardId: Long): Long {
        val due = at(2026, 12, 18)
        val billId = db.billDao().insert(
            BillEntity(
                billerName = "HDFC Regalia",
                billerType = BillerType.CREDIT_CARD,
                accountReferenceId = "4321",
                nickname = "Regalia",
                linkedAccountId = cardId,
                billingCycle = BillingCycle.MONTHLY,
                nextDueDateEpochMillis = due,
                scheduleAnchorDay = BillSchedule.anchorDay(due, null),
                // The broken release left the estimate either overwritten or at the total
                // outstanding instead of the running cycle's new spending.
                estimatedAmountMinorUnits = 10_000L,
                businessPersonal = BusinessPersonal.PERSONAL,
                createdAtEpochMillis = 0,
                updatedAtEpochMillis = 0
            )
        )
        db.billDao().insertInstanceIgnore(
            BillInstanceEntity(
                billId = billId,
                dueDateEpochMillis = due,
                // Leaked the post-cycle purchase into the closed statement.
                amountDueMinorUnits = 10_000L
            )
        )
        return billId
    }

    @Test
    fun oneTimeRepairRebuildsTheBrokenCardBillAndEstimateFromTheLedger() = runBlocking {
        val cardId = insertCardWithBrokenStoredValues()
        val billId = insertBrokenLinkedBill(cardId)
        val prefs = context.getSharedPreferences(
            AccountingRepairPrefs.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        prefs.edit().putInt(AccountingRepairPrefs.VERSION_KEY, 6).apply()

        maintenance.run(now)

        val card = db.accountDao().findById(cardId)!!
        assertEquals("the card still owes every purchase", 10_000L, card.outstandingMinorUnits)
        assertEquals(
            "Statement due is the closed-cycle statement, not total debt",
            7_000L,
            card.billAmountMinorUnits
        )
        val bill = db.billDao().findById(billId)!!
        assertEquals(
            "the estimate is the following cycle's new spending",
            3_000L,
            bill.estimatedAmountMinorUnits
        )
        val occurrence = db.billDao().findInstance(billId, at(2026, 12, 18))!!
        assertEquals(7_000L, occurrence.amountDueMinorUnits)
        assertFalse(
            "repaired estimates stay auto-managed",
            AccountTypeMetadataCodec.decode(card.metadataJson).estimatedAmountManuallySet
        )
        assertEquals(
            "the repair marker advances so it runs only once",
            AccountingRepairPrefs.CURRENT_VERSION,
            prefs.getInt(AccountingRepairPrefs.VERSION_KEY, 0)
        )
    }

    @Test
    fun repairLeavesAnAlreadyCorrectManualEstimateAloneOnSubsequentLaunches() = runBlocking {
        val cardId = insertCardWithBrokenStoredValues()
        val billId = insertBrokenLinkedBill(cardId)
        maintenance.run(now)

        // The user then types an estimate for the active occurrence. Force the repair to run
        // again (as a restored backup or a later version bump would) and prove it does not
        // treat the user's valid override as stale stored data.
        viewModelStyleManualEdit(cardId, billId, amountMinorUnits = 4_200L)
        context.getSharedPreferences(AccountingRepairPrefs.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putInt(AccountingRepairPrefs.VERSION_KEY, 6).apply()
        maintenance.run(now)

        val bill = db.billDao().findById(billId)!!
        assertEquals("a later launch must not overwrite the typed value", 4_200L, bill.estimatedAmountMinorUnits)
        val card = db.accountDao().findById(cardId)!!
        assertEquals(7_000L, card.billAmountMinorUnits)
        assertTrue(
            AccountTypeMetadataCodec.decode(card.metadataJson).estimatedAmountManuallySet
        )
    }

    /** Mirrors what the card/bill forms persist for a user-typed estimate. */
    private suspend fun viewModelStyleManualEdit(cardId: Long, billId: Long, amountMinorUnits: Long) {
        val bill = db.billDao().findById(billId)!!
        db.billDao().update(bill.copy(estimatedAmountMinorUnits = amountMinorUnits))
        val card = db.accountDao().findById(cardId)!!
        val metadata = AccountTypeMetadataCodec.decode(card.metadataJson).copy(
            estimatedAmountManuallySet = true,
            estimatedAmountManualForDueDateEpochMillis = bill.nextDueDateEpochMillis
        )
        db.accountDao().update(card.copy(metadataJson = AccountTypeMetadataCodec.encode(metadata)))
    }
}
