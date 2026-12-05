package com.moneymanager.app.ui.billform

import android.os.Looper
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.moneymanager.app.data.accountingService
import com.moneymanager.app.data.billRecurrenceService
import com.moneymanager.app.data.creditCardBillingService
import com.moneymanager.app.data.local.db.MoneyManagerDatabase
import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.data.local.entity.BillEntity
import com.moneymanager.app.data.local.entity.BillerType
import com.moneymanager.app.data.local.entity.BillingCycle
import com.moneymanager.app.data.repository.BackupManager
import com.moneymanager.app.domain.billing.BillSchedule
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.domain.model.AccountTypeMetadataCodec
import com.moneymanager.app.domain.model.BusinessPersonal
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class BillFormViewModelTest {

    private lateinit var db: MoneyManagerDatabase
    private lateinit var viewModel: BillFormViewModel

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        db = Room.inMemoryDatabaseBuilder(context, MoneyManagerDatabase::class.java)
            .allowMainThreadQueries().build()
        val backup = BackupManager(context, db, db.transactionDao(), db.accountDao(), db.categoryDao())
        viewModel = BillFormViewModel(
            db.billDao(),
            db.accountDao(),
            db,
            db.billRecurrenceService(),
            backup
        )
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        db.close()
    }

    private fun pumpUntil(description: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 15_000
        while (!condition()) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            if (System.currentTimeMillis() > deadline) {
                fail("Timed out waiting for $description; ui=${viewModel.ui.value}")
            }
            Thread.sleep(5)
        }
    }

    private suspend fun insertCardAndBill(): Pair<Long, Long> {
        val due = BillSchedule.startOfDay(System.currentTimeMillis() + 20L * 86_400_000L)
        val cardId = db.accountDao().insert(
            AccountEntity(
                sourceAccountId = "bill-form-card-${System.nanoTime()}",
                institutionName = "HDFC Bank",
                nickname = "HDFC Card",
                accountType = AccountType.CREDIT_CARD,
                businessPersonal = BusinessPersonal.PERSONAL,
                openingBalanceMinorUnits = 0,
                currentBalanceMinorUnits = 0,
                interactionBalanceCheckpointMinorUnits = 0,
                outstandingMinorUnits = 0,
                billingCycleStartDay = 28,
                dueDate = due,
                createdAtEpochMillis = 0,
                updatedAtEpochMillis = 0
            )
        )
        val billId = db.billDao().insert(
            BillEntity(
                billerName = "HDFC Card",
                billerType = BillerType.CREDIT_CARD,
                accountReferenceId = "4321",
                nickname = "HDFC Card",
                linkedAccountId = cardId,
                billingCycle = BillingCycle.MONTHLY,
                nextDueDateEpochMillis = due,
                scheduleAnchorDay = BillSchedule.anchorDay(due, null),
                estimatedAmountMinorUnits = 0L,
                businessPersonal = BusinessPersonal.PERSONAL,
                createdAtEpochMillis = 0,
                updatedAtEpochMillis = 0
            )
        )
        return cardId to billId
    }

    @Test
    fun aTypedBillEstimateSurvivesSaveReconcileAndStartupRefresh() = runBlocking {
        val (cardId, billId) = insertCardAndBill()

        viewModel.loadForEdit(billId)
        pumpUntil("bill loaded") { viewModel.ui.value.editingBillId == billId }
        assertFalse(viewModel.ui.value.estimatedAmountEdited)
        viewModel.onField { copy(estimatedAmount = "999", estimatedAmountEdited = true) }
        viewModel.save()
        pumpUntil("bill saved") { viewModel.ui.value.saved || viewModel.ui.value.error != null }

        assertNull(viewModel.ui.value.error)
        val bill = db.billDao().findById(billId)!!
        val card = db.accountDao().findById(cardId)!!
        val metadata = AccountTypeMetadataCodec.decode(card.metadataJson)
        assertEquals(99_900L, bill.estimatedAmountMinorUnits)
        assertTrue("the bill form records the manual override", metadata.estimatedAmountManuallySet)
        assertEquals(bill.nextDueDateEpochMillis, metadata.estimatedAmountManualForDueDateEpochMillis)

        val now = System.currentTimeMillis()
        db.billRecurrenceService().reconcileAll(now)
        db.creditCardBillingService().refreshAllCards(now)
        assertEquals(99_900L, db.billDao().findById(billId)!!.estimatedAmountMinorUnits)
    }
}
