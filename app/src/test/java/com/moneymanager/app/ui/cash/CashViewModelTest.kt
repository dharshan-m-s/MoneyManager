package com.moneymanager.app.ui.cash

import android.os.Looper
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.moneymanager.app.data.local.db.MoneyManagerDatabase
import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.data.local.entity.TransactionEntity
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.domain.model.BusinessPersonal
import com.moneymanager.app.domain.model.PaymentType
import com.moneymanager.app.domain.model.TxnKind
import com.moneymanager.app.domain.model.TxnSubType
import com.moneymanager.app.domain.model.TxnType
import com.moneymanager.app.domain.reporting.FinancialSummary
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Instant

/**
 * The cash screen's Net is the month's closing balance, not just this month's income minus
 * spending. A month that starts with money forwarded from the previous month must show that
 * money in Net even when it has no income rows at all.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class CashViewModelTest {

    private lateinit var db: MoneyManagerDatabase
    private lateinit var viewModel: CashViewModel
    private lateinit var collectJob: kotlinx.coroutines.Job

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        db = Room.inMemoryDatabaseBuilder(context, MoneyManagerDatabase::class.java)
            .allowMainThreadQueries().build()
        viewModel = CashViewModel(db.accountDao(), db.transactionDao(), db.categoryDao())
        // stateIn(WhileSubscribed) only runs while it has a collector.
        collectJob = viewModel.viewModelScope.launch { viewModel.uiState.collect {} }
    }

    @After
    fun tearDown() {
        collectJob.cancel()
        viewModel.viewModelScope.cancel()
        db.close()
    }

    @Test
    fun currentNetIncludesTheBalanceForwardedFromThePreviousMonth() = runBlocking {
        val period = FinancialSummary.currentMonthPeriod()
        val month = Instant.ofEpochMilli(period.startInclusive)
            .atZone(FinancialSummary.zone).toLocalDate().withDayOfMonth(1)
        val previousMonth = month.minusMonths(1)
        val previousExpenseAt = previousMonth.withDayOfMonth(5)
            .atStartOfDay(FinancialSummary.zone).toInstant().toEpochMilli()
        val currentExpenseAt = month.withDayOfMonth(2)
            .atStartOfDay(FinancialSummary.zone).toInstant().toEpochMilli()

        val cashId = db.accountDao().insert(
            AccountEntity(
                sourceAccountId = "cash-${System.nanoTime()}",
                institutionName = "Cash",
                nickname = "Wallet",
                accountType = AccountType.CASH,
                businessPersonal = BusinessPersonal.PERSONAL,
                openingBalanceMinorUnits = 10_000L,
                currentBalanceMinorUnits = 8_000L,
                createdAtEpochMillis = 0,
                updatedAtEpochMillis = 0
            )
        )
        db.transactionDao().insert(expense(cashId, previousExpenseAt, 1_000L))
        db.transactionDao().insert(expense(cashId, currentExpenseAt, 1_000L))

        val state = awaitState { it.monthFlows.containsKey(month) }

        assertEquals(
            "the previous month closes with 10,000 opened minus 1,000 spent",
            9_000L,
            state.monthFlows.getValue(previousMonth).closingMinorUnits
        )
        assertEquals(
            "the current month opens with exactly what the previous month forwarded",
            state.monthFlows.getValue(previousMonth).closingMinorUnits,
            state.monthFlows.getValue(month).openingMinorUnits
        )
        assertEquals(
            "Net is the closing cash, including the forwarded opening balance",
            8_000L,
            state.monthNet.minorUnits
        )
    }

    private fun expense(accountId: Long, occurredAt: Long, amount: Long) =
        TransactionEntity(
            occurredAtEpochMillis = occurredAt,
            rawDateString = "",
            txnType = TxnType.DEBIT_TRANSACTION,
            txnSubType = TxnSubType.EXPENSE,
            txnKind = TxnKind.REGULAR,
            paymentType = PaymentType.CASH,
            rawPaymentType = PaymentType.CASH.raw,
            businessPersonal = BusinessPersonal.PERSONAL,
            merchantReceiverSender = "Shop",
            categoryId = null,
            rawCategoryName = "General",
            accountId = accountId,
            creditMinorUnits = 0L,
            debitMinorUnits = amount,
            balanceSnapshotMinorUnits = null,
            outstandingSnapshotMinorUnits = null,
            availableLimitSnapshotMinorUnits = null,
            notes = null,
            reimbursable = false,
            reimbursed = false,
            isHistoricalImport = false,
            dedupeFingerprint = "cash-$accountId-$occurredAt-$amount",
            createdAtEpochMillis = 0,
            updatedAtEpochMillis = 0
        )

    private fun awaitState(predicate: (CashUiState) -> Boolean): CashUiState {
        val deadline = System.currentTimeMillis() + 10_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            val state = viewModel.uiState.value
            if (predicate(state)) return state
            Thread.sleep(5)
        }
        return viewModel.uiState.value
    }
}
