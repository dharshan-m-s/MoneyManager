package com.moneymanager.app.data

import androidx.room.Room
import com.moneymanager.app.data.local.db.MoneyManagerDatabase
import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.data.local.entity.CategoryEntity
import com.moneymanager.app.data.local.entity.CategoryKind
import com.moneymanager.app.data.local.entity.BillEntity
import com.moneymanager.app.data.local.entity.BillInstanceEntity
import com.moneymanager.app.data.local.entity.BillerType
import com.moneymanager.app.data.local.entity.BillingCycle
import com.moneymanager.app.data.local.entity.TransactionEntity
import com.moneymanager.app.data.repository.AccountingService
import com.moneymanager.app.data.repository.AttachmentRepository
import com.moneymanager.app.data.repository.BackupManager
import com.moneymanager.app.data.repository.BillRepository
import com.moneymanager.app.data.repository.TransactionRepository
import com.moneymanager.app.domain.billing.BillRecurrenceService
import com.moneymanager.app.domain.billing.BillSchedule
import com.moneymanager.app.domain.reporting.collapseLinkedTransfers
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.domain.model.BusinessPersonal
import com.moneymanager.app.domain.model.Money
import com.moneymanager.app.domain.model.PaymentType
import com.moneymanager.app.domain.model.TxnKind
import com.moneymanager.app.domain.model.TxnSubType
import com.moneymanager.app.domain.model.TxnType
import com.moneymanager.app.domain.transfer.TransferFeeMetadata
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Section 4 - the linked-transfer editing contract.
 *
 * A pair shares exactly two facts, amount and date: editing either must move BOTH legs inside
 * one database transaction, each leg keeping its own credit/debit placement, so net worth can
 * never change because of an edit. Per-leg facts stay per leg. A leg can be re-pointed to a
 * different account but never onto the receiving account. Credit-card bill-payment pairs keep
 * their amount owned by the bill-payment model and reject amount edits here.
 *
 * These tests also pin the sign-integrity regression: saving an edit without an amount must
 * never invert a stored row (the old fallback recomputed a transfer-out's debit from
 * `-debit`, flipping it negative and corrupting both account balances).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class LinkedTransferEditingTest {

    private lateinit var db: MoneyManagerDatabase
    private lateinit var transactionRepository: TransactionRepository
    private lateinit var billRepository: BillRepository
    private lateinit var accounting: AccountingService
    private lateinit var backupManager: BackupManager
    private lateinit var appContext: android.content.Context

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        appContext = context
        db = Room.inMemoryDatabaseBuilder(context, MoneyManagerDatabase::class.java)
            .allowMainThreadQueries().build()
        accounting = db.accountingService()
        backupManager = BackupManager(
            context, db, db.transactionDao(), db.accountDao(), db.categoryDao()
        )
        billRepository = BillRepository(
            database = db,
            billDao = db.billDao(),
            transactionDao = db.transactionDao(),
            accountDao = db.accountDao(),
            accountingService = accounting,
            billRecurrenceService = db.billRecurrenceService(),
            backupManager = backupManager
        )
        transactionRepository = TransactionRepository(
            db, db.transactionDao(), db.accountDao(), db.categoryDao(), db.billDao(),
            accounting, backupManager,
            AttachmentRepository(context, db.transactionAttachmentDao()),
            billRepository
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun at(day: Int): Long =
        BillSchedule.epochOf(LocalDate.of(2026, 10, day))

    private suspend fun insertAccount(type: AccountType, outstanding: Long? = null): Long =
        db.accountDao().insert(
            AccountEntity(
                sourceAccountId = "acc-${type.name}-${System.nanoTime()}",
                institutionName = "Test",
                nickname = "Test ${type.name}",
                accountType = type,
                businessPersonal = BusinessPersonal.PERSONAL,
                openingBalanceMinorUnits = 0,
                currentBalanceMinorUnits = 0,
                interactionBalanceCheckpointMinorUnits = 0,
                creditLimitMinorUnits = if (type == AccountType.CREDIT_CARD) 100_000L else null,
                outstandingMinorUnits = outstanding,
                outstandingCheckpointMinorUnits = outstanding,
                outstandingCheckpointAtEpochMillis = outstanding?.let { at(1) },
                outstandingAdjustmentMinorUnits = outstanding,
                createdAtEpochMillis = 0,
                updatedAtEpochMillis = 0
            )
        )

    private suspend fun balance(accountId: Long): Long =
        db.accountDao().findById(accountId)!!.currentBalanceMinorUnits

    private suspend fun outstanding(accountId: Long): Long? =
        db.accountDao().findById(accountId)!!.outstandingMinorUnits

    private suspend fun txn(id: Long): TransactionEntity =
        db.transactionDao().findById(id)!!

    private inline fun expectIllegalArgument(message: String, block: () -> Unit) {
        try {
            block()
            fail(message)
        } catch (e: IllegalArgumentException) {
            // expected - the contract rejects this edit outright
        }
    }

    @Test
    fun editingTheDateMovesBothLegsTogetherAndKeepsEverySign() = runBlocking {
        val a = insertAccount(AccountType.BANK)
        val b = insertAccount(AccountType.BANK)
        val (outId, inId) = transactionRepository.createTransfer(at(1), a, b, Money(5_000), "rent move")
        assertEquals(-5_000L, balance(a))
        assertEquals(5_000L, balance(b))

        transactionRepository.updateEditableTransaction(outId, occurredAtEpochMillis = at(5))

        val out = txn(outId)
        val inn = txn(inId)
        assertEquals(at(5), out.occurredAtEpochMillis)
        assertEquals(at(5), inn.occurredAtEpochMillis)
        // Signs and placement intact on both sides - no inversion from an amount-less edit.
        assertEquals(0L, out.creditMinorUnits)
        assertEquals(5_000L, out.debitMinorUnits)
        assertEquals(5_000L, inn.creditMinorUnits)
        assertEquals(0L, inn.debitMinorUnits)
        assertEquals(inId, out.linkedTransferTransactionId)
        assertEquals(outId, inn.linkedTransferTransactionId)
        // An edit is not a movement: both balances stay exactly where they were.
        assertEquals(-5_000L, balance(a))
        assertEquals(5_000L, balance(b))
    }

    @Test
    fun editingTheAmountMovesBothLegsAtomicallyAcrossBothBalances() = runBlocking {
        val a = insertAccount(AccountType.BANK)
        val b = insertAccount(AccountType.BANK)
        val (outId, inId) = transactionRepository.createTransfer(at(1), a, b, Money(5_000), null)

        transactionRepository.updateEditableTransaction(outId, amount = Money(7_000))

        val out = txn(outId)
        val inn = txn(inId)
        assertEquals(7_000L, out.debitMinorUnits)
        assertEquals(0L, out.creditMinorUnits)
        assertEquals(7_000L, inn.creditMinorUnits)
        assertEquals(0L, inn.debitMinorUnits)
        assertEquals(-7_000L, balance(a))
        assertEquals(7_000L, balance(b))

        // Editing from the other leg mirrors identically - the pair has one amount.
        transactionRepository.updateEditableTransaction(inId, amount = Money(6_500))
        assertEquals(6_500L, txn(outId).debitMinorUnits)
        assertEquals(6_500L, txn(inId).creditMinorUnits)
        assertEquals(-6_500L, balance(a))
        assertEquals(6_500L, balance(b))
    }

    @Test
    fun perLegFactsStayPerLegAndAmountlessEditsNeverInvertSigns() = runBlocking {
        val a = insertAccount(AccountType.BANK)
        val b = insertAccount(AccountType.BANK)
        val (outId, inId) = transactionRepository.createTransfer(at(1), a, b, Money(5_000), null)

        transactionRepository.updateEditableTransaction(
            outId,
            notes = "sent via IMPS",
            merchantReceiverSender = "To savings",
            paymentType = PaymentType.IMPS
        )

        val out = txn(outId)
        val inn = txn(inId)
        // This leg took the per-leg edits...
        assertEquals("sent via IMPS", out.notes)
        assertEquals("To savings", out.merchantReceiverSender)
        assertEquals(PaymentType.IMPS, out.paymentType)
        // ...the peer kept its own values entirely.
        assertNull(inn.notes)
        assertEquals("Transfer", inn.merchantReceiverSender)
        assertEquals(PaymentType.ONLINE_TRANSFER, inn.paymentType)
        // Sign integrity: an edit that carries no amount leaves the stored magnitude untouched.
        assertEquals(5_000L, out.debitMinorUnits)
        assertEquals(5_000L, inn.creditMinorUnits)
        assertEquals(-5_000L, balance(a))
        assertEquals(5_000L, balance(b))
    }

    @Test
    fun aLegCannotBeMovedOntoTheAccountReceivingItsOtherSide() = runBlocking {
        val a = insertAccount(AccountType.BANK)
        val b = insertAccount(AccountType.BANK)
        val c = insertAccount(AccountType.BANK)
        val (outId, _) = transactionRepository.createTransfer(at(1), a, b, Money(5_000), null)

        expectIllegalArgument("moving the leg onto the peer's account must be rejected") {
            runBlocking {
                transactionRepository.updateEditableTransaction(outId, accountId = b)
            }
        }
        // Nothing changed anywhere - the rejected edit was atomic.
        assertEquals(a, txn(outId).accountId)
        assertEquals(-5_000L, balance(a))
        assertEquals(5_000L, balance(b))

        // Re-pointing at a THIRD account is legitimate: the pair follows.
        transactionRepository.updateEditableTransaction(outId, accountId = c)
        assertEquals(c, txn(outId).accountId)
        assertEquals(0L, balance(a))
        assertEquals(-5_000L, balance(c))
        assertEquals(5_000L, balance(b))
    }

    @Test
    fun cardBillPaymentPairsRejectAmountEditsButMoveDatesOnBothLegs() = runBlocking {
        val bankId = insertAccount(AccountType.BANK)
        val cardId = insertAccount(AccountType.CREDIT_CARD, outstanding = 5_000)
        val billId = db.billDao().insert(
            BillEntity(
                billerName = "HDFC Card",
                billerType = BillerType.CREDIT_CARD,
                accountReferenceId = "1234",
                nickname = "Card",
                linkedAccountId = cardId,
                billingCycle = BillingCycle.MONTHLY,
                nextDueDateEpochMillis = at(20),
                scheduleAnchorDay = 20,
                estimatedAmountMinorUnits = 5_000,
                businessPersonal = BusinessPersonal.PERSONAL,
                createdAtEpochMillis = 0,
                updatedAtEpochMillis = 0
            )
        )
        val instanceId = db.billDao().insertInstance(
            BillInstanceEntity(billId = billId, dueDateEpochMillis = at(20), amountDueMinorUnits = 5_000)
        )
        val cardLegId = billRepository.recordCreditCardBillPayment(
            instanceId = instanceId,
            sourceAccountId = bankId,
            amountMinorUnits = 5_000,
            occurredAtEpochMillis = at(18)
        )
        val bankLegId = txn(cardLegId).linkedTransferTransactionId!!

        expectIllegalArgument("the bill payment's amount must not change here") {
            runBlocking {
                transactionRepository.updateEditableTransaction(bankLegId, amount = Money(6_000))
            }
        }
        expectIllegalArgument("the card side must not change the amount either") {
            runBlocking {
                transactionRepository.updateEditableTransaction(cardLegId, amount = Money(4_000))
            }
        }
        // Both legs, the allocation and the settlement state all survived untouched.
        assertEquals(5_000L, txn(bankLegId).debitMinorUnits)
        assertEquals(5_000L, txn(cardLegId).creditMinorUnits)
        val allocations = db.billDao().findAllocationsForInstance(instanceId)
        assertEquals(1, allocations.size)
        assertEquals(5_000L, allocations.single().amountMinorUnits)
        assertEquals(5_000L, db.billDao().findInstanceById(instanceId)!!.paidAmountMinorUnits)
        assertEquals(true, db.billDao().findInstanceById(instanceId)!!.paid)

        // The date is still pair-level and moves both legs together.
        transactionRepository.updateEditableTransaction(bankLegId, occurredAtEpochMillis = at(19))
        assertEquals(at(19), txn(bankLegId).occurredAtEpochMillis)
        assertEquals(at(19), txn(cardLegId).occurredAtEpochMillis)
        assertEquals(cardLegId, txn(bankLegId).linkedTransferTransactionId)
        assertEquals(bankLegId, txn(cardLegId).linkedTransferTransactionId)
    }

    private suspend fun insertFeeCategory(name: String): Long = db.categoryDao().insert(
        CategoryEntity(name = name, kind = CategoryKind.EXPENSE, iconKey = "fee", colorHex = "#A8554C")
    )

    private suspend fun transferWithFee(
        source: Long,
        destination: Long,
        amount: Long = 10_000L,
        fee: Long = 500L,
        categoryId: Long? = null
    ): Pair<Long, Long> = transactionRepository.createTransfer(
        at(1), source, destination, Money(amount), "flat move", Money(fee), categoryId
    )

    @Test
    fun transferFeeIsASeparateExpenseAndMovesBalancesExactly() = runBlocking {
        val a = insertAccount(AccountType.BANK)
        val b = insertAccount(AccountType.BANK)
        val gst = insertFeeCategory("GST")
        val (outId, inId) = transferWithFee(a, b, categoryId = gst)

        // Source is debited transfer + fee, destination receives only the transfer.
        assertEquals(-10_500L, balance(a))
        assertEquals(10_000L, balance(b))
        assertEquals(-500L, balance(a) + balance(b))
        // Transfer legs keep the clean amount.
        assertEquals(10_000L, txn(outId).debitMinorUnits)
        assertEquals(10_000L, txn(inId).creditMinorUnits)
        // Fee is a distinct expense on the source account, with its category.
        val fee = db.transactionDao().findTransferFeeFor(outId)!!
        assertEquals(500L, fee.debitMinorUnits)
        assertEquals(0L, fee.creditMinorUnits)
        assertEquals(a, fee.accountId)
        assertEquals(TxnSubType.EXPENSE, fee.txnSubType)
        assertEquals(gst, fee.categoryId)
        // The association is bidirectional through the existing metadata column.
        assertEquals(fee.id, TransferFeeMetadata.feeIdOf(txn(outId).metadataJson))
        assertEquals(outId, TransferFeeMetadata.ownerIdOf(fee.metadataJson))
    }

    @Test
    fun exampleTransferShowsOneGlobalTransferAndOneFeeButDirectionalAccountRows() = runBlocking {
        val source = insertAccount(AccountType.BANK)
        val destination = insertAccount(AccountType.BANK)
        val (outId, inId) = transferWithFee(source, destination, amount = 10_000L, fee = 500L)
        val fee = db.transactionDao().findTransferFeeFor(outId)!!

        assertEquals(-10_500L, balance(source))
        assertEquals(10_000L, balance(destination))
        assertEquals(10_000L, txn(outId).debitMinorUnits)
        assertEquals(10_000L, txn(inId).creditMinorUnits)
        assertEquals(500L, fee.debitMinorUnits)

        val allRows = db.transactionDao().findAllForExport()
        val global = collapseLinkedTransfers(allRows)
        // One ₹100 transfer plus one ₹5 fee globally; account histories keep their own legs.
        assertEquals(2, global.size)
        assertEquals(1, global.count { it is com.moneymanager.app.domain.reporting.TransactionListEntry.Transfer })
        assertEquals(1, global.count {
            it is com.moneymanager.app.domain.reporting.TransactionListEntry.Single && it.txn.id == fee.id
        })
        val transferEntry = global.filterIsInstance<com.moneymanager.app.domain.reporting.TransactionListEntry.Transfer>().single()
        assertEquals(10_000L, transferEntry.transfer.amountMinorUnits)
        // Shared detail resolves these same stored facts into ₹100 transferred, ₹5 fee and
        // ₹105 total source debit.
        assertEquals(10_500L, txn(outId).debitMinorUnits + fee.debitMinorUnits)
        assertEquals(2, db.transactionDao().findByAccount(source).size)
        assertEquals(1, db.transactionDao().findByAccount(destination).size)
    }

    @Test
    fun editingTheFeeUpdatesTheExpenseInPlaceAndBalancesFollow() = runBlocking {
        val a = insertAccount(AccountType.BANK)
        val b = insertAccount(AccountType.BANK)
        val gst = insertFeeCategory("GST")
        val other = insertFeeCategory("Convenience fee")
        val (outId, _) = transferWithFee(a, b, categoryId = gst)
        val oldFeeId = db.transactionDao().findTransferFeeFor(outId)!!.id

        transactionRepository.updateEditableTransaction(
            outId,
            transferFee = Money(700),
            feeCategoryId = other,
            updateTransferFee = true
        )

        val fee = db.transactionDao().findTransferFeeFor(outId)!!
        assertEquals(oldFeeId, fee.id)
        assertEquals(700L, fee.debitMinorUnits)
        assertEquals(other, fee.categoryId)
        assertEquals(-10_700L, balance(a))
        assertEquals(10_000L, balance(b))
        // Still exactly one fee expense, never a duplicate row.
        assertEquals(1, db.transactionDao().findAllForExport().count { it.txnSubType == TxnSubType.EXPENSE })
    }

    /**
     * The shared edit screen sends the loaded fee category back on EVERY transfer save
     * (updateTransferFee = true, feeCategoryId = loaded value). An amount/date/account edit must
     * therefore keep the stored category rather than silently dropping it, with exactly one fee row.
     */
    @Test
    fun feeCategorySurvivesAmountDateAndAccountEditsWithoutDuplicatesOrOrphans() = runBlocking {
        val a = insertAccount(AccountType.BANK)
        val b = insertAccount(AccountType.BANK)
        val c = insertAccount(AccountType.BANK)
        val gst = insertFeeCategory("GST")
        val (outId, inId) = transferWithFee(a, b, categoryId = gst)
        val feeId = db.transactionDao().findTransferFeeFor(outId)!!.id

        transactionRepository.updateEditableTransaction(
            outId,
            amount = Money(12_000),
            occurredAtEpochMillis = at(8),
            transferFromAccountId = c,
            transferFee = Money(600),
            feeCategoryId = gst,
            updateTransferFee = true
        )

        val fee = db.transactionDao().findTransferFeeFor(outId)!!
        assertEquals(feeId, fee.id)
        assertEquals(gst, fee.categoryId)
        assertEquals("GST", fee.rawCategoryName)
        assertEquals(600L, fee.debitMinorUnits)
        assertEquals(at(8), fee.occurredAtEpochMillis)
        assertEquals(c, fee.accountId)
        assertEquals(1, db.transactionDao().findAllForExport().count { it.txnSubType == TxnSubType.EXPENSE })
        assertEquals(feeId, TransferFeeMetadata.feeIdOf(txn(outId).metadataJson))
        assertEquals(-12_600L, balance(c))
        assertEquals(12_000L, balance(b))
        assertEquals(0L, balance(a))
    }

    /** An explicit "No category" in the fee picker clears the category but keeps the fee expense. */
    @Test
    fun clearingTheFeeCategoryExplicitlyKeepsTheFeeExpenseWithoutCategory() = runBlocking {
        val a = insertAccount(AccountType.BANK)
        val b = insertAccount(AccountType.BANK)
        val gst = insertFeeCategory("GST")
        val (outId, _) = transferWithFee(a, b, categoryId = gst)
        val feeId = db.transactionDao().findTransferFeeFor(outId)!!.id

        // Mimics TransactionEditViewModel.save() when originalFeeCategoryId != null and picker is cleared.
        transactionRepository.updateEditableTransaction(
            outId,
            transferFee = Money(500),
            feeCategoryId = null,
            clearFeeCategory = true,
            updateTransferFee = true
        )

        val fee = db.transactionDao().findTransferFeeFor(outId)!!
        assertEquals(feeId, fee.id)
        assertNull(fee.categoryId)
        assertEquals("Transfer fee", fee.rawCategoryName)
        assertEquals(1, db.transactionDao().findAllForExport().count { it.txnSubType == TxnSubType.EXPENSE })
        assertEquals(-10_500L, balance(a))
    }

    @Test
    fun removingTheFeeDeletesTheExpenseAndRestoresTheSourceBalance() = runBlocking {
        val a = insertAccount(AccountType.BANK)
        val b = insertAccount(AccountType.BANK)
        val (outId, _) = transferWithFee(a, b)

        transactionRepository.updateEditableTransaction(
            outId, transferFee = null, updateTransferFee = true
        )

        assertNull(db.transactionDao().findTransferFeeFor(outId))
        assertNull(txn(outId).metadataJson)
        assertEquals(-10_000L, balance(a))
        assertEquals(10_000L, balance(b))
    }

    @Test
    fun editingTheDateMovesTheFeeWithTheTransfer() = runBlocking {
        val a = insertAccount(AccountType.BANK)
        val b = insertAccount(AccountType.BANK)
        val (outId, inId) = transferWithFee(a, b)

        transactionRepository.updateEditableTransaction(outId, occurredAtEpochMillis = at(7))

        assertEquals(at(7), txn(outId).occurredAtEpochMillis)
        assertEquals(at(7), txn(inId).occurredAtEpochMillis)
        assertEquals(at(7), db.transactionDao().findTransferFeeFor(outId)!!.occurredAtEpochMillis)
    }

    @Test
    fun deletingEitherLegRemovesTheFeeAndBothBalancesReturnToZero() = runBlocking {
        val a = insertAccount(AccountType.BANK)
        val b = insertAccount(AccountType.BANK)
        val (outId, inId) = transferWithFee(a, b)

        transactionRepository.deleteTransaction(outId)

        assertNull(db.transactionDao().findById(outId))
        assertNull(db.transactionDao().findById(inId))
        assertNull(db.transactionDao().findTransferFeeFor(outId))
        assertEquals(0L, balance(a))
        assertEquals(0L, balance(b))

        val (outId2, inId2) = transferWithFee(a, b)
        transactionRepository.deleteTransaction(inId2)
        assertNull(db.transactionDao().findById(outId2))
        assertNull(db.transactionDao().findTransferFeeFor(outId2))
        assertEquals(0L, balance(a))
        assertEquals(0L, balance(b))
    }

    @Test
    fun feeLookupDoesNotConfuseAnOwnerIdWithItsNumericPrefix() = runBlocking {
        val a = insertAccount(AccountType.BANK)
        val feeId = db.transactionDao().insert(
            TransactionEntity(
                occurredAtEpochMillis = at(1),
                rawDateString = "",
                txnType = TxnType.DEBIT_TRANSACTION,
                txnSubType = TxnSubType.EXPENSE,
                txnKind = TxnKind.REGULAR,
                paymentType = PaymentType.ONLINE_TRANSFER,
                rawPaymentType = PaymentType.ONLINE_TRANSFER.raw,
                businessPersonal = BusinessPersonal.PERSONAL,
                merchantReceiverSender = "Transfer fee",
                categoryId = null,
                rawCategoryName = "Transfer fee",
                accountId = a,
                creditMinorUnits = 0L,
                debitMinorUnits = 500L,
                balanceSnapshotMinorUnits = null,
                outstandingSnapshotMinorUnits = null,
                availableLimitSnapshotMinorUnits = null,
                notes = null,
                reimbursable = false,
                reimbursed = false,
                isHistoricalImport = false,
                dedupeFingerprint = "fee-prefix-test",
                metadataJson = TransferFeeMetadata.forFee(10L),
                createdAtEpochMillis = 0L,
                updatedAtEpochMillis = 0L
            )
        )

        assertNull(db.transactionDao().findTransferFeeFor(1L))
        assertEquals(feeId, db.transactionDao().findTransferFeeFor(10L)?.id)
    }

    @Test
    fun billPaymentTransferFeeCanBeEditedClearedRemovedAndDeletedWithoutTouchingThePrincipal() = runBlocking {
        val bankId = insertAccount(AccountType.BANK)
        val cardId = insertAccount(AccountType.CREDIT_CARD, outstanding = 5_000)
        val gst = insertFeeCategory("GST")
        val convenience = insertFeeCategory("Convenience fee")
        val initialOutstanding = outstanding(cardId)
        val (outId, inId) = transferWithFee(bankId, cardId, fee = 500L, categoryId = gst)
        val outstandingAfterTransfer = outstanding(cardId)

        assertTrue(txn(inId).isCreditCardBillPayment)
        assertEquals(cardId, txn(inId).paysOffAccountId)
        assertEquals(-10_500L, balance(bankId))
        assertEquals(10_000L, txn(outId).debitMinorUnits)

        // Fee edit is independent: the bill-owned principal, its card semantics and the
        // card's outstanding all stay exactly where they were.
        transactionRepository.updateEditableTransaction(
            outId, transferFee = Money(700), feeCategoryId = convenience, updateTransferFee = true
        )
        assertEquals(700L, db.transactionDao().findTransferFeeFor(outId)!!.debitMinorUnits)
        assertEquals(convenience, db.transactionDao().findTransferFeeFor(outId)!!.categoryId)
        assertEquals(10_000L, txn(outId).debitMinorUnits)
        assertEquals(10_000L, txn(inId).creditMinorUnits)
        assertEquals(outstandingAfterTransfer, outstanding(cardId))
        assertEquals(bankId, db.transactionDao().findTransferFeeFor(outId)!!.accountId)

        // An explicit "No category" must clear the expense's category, not retain the old one.
        transactionRepository.updateEditableTransaction(
            outId, transferFee = Money(700), feeCategoryId = null,
            clearFeeCategory = true, updateTransferFee = true
        )
        val cleared = db.transactionDao().findTransferFeeFor(outId)!!
        assertNull(cleared.categoryId)
        assertEquals("Transfer fee", cleared.rawCategoryName)

        transactionRepository.updateEditableTransaction(
            outId, transferFee = null, updateTransferFee = true
        )
        assertNull(db.transactionDao().findTransferFeeFor(outId))
        assertNull(txn(outId).metadataJson)
        assertEquals(10_000L, txn(outId).debitMinorUnits)
        assertEquals(-10_000L, balance(bankId))

        transactionRepository.deleteTransaction(outId)
        assertNull(db.transactionDao().findById(outId))
        assertNull(db.transactionDao().findById(inId))
        assertEquals(0L, balance(bankId))
        assertEquals(initialOutstanding, outstanding(cardId))
    }

    @Test
    fun changingBothTransferAccountsMovesTheFeeAndUpdatesCardSemantics() = runBlocking {
        val a = insertAccount(AccountType.BANK)
        val b = insertAccount(AccountType.BANK)
        val c = insertAccount(AccountType.BANK)
        val cardId = insertAccount(AccountType.CREDIT_CARD, outstanding = 4_000)
        val initialOutstanding = outstanding(cardId)
        val (outId, inId) = transferWithFee(a, b)
        val feeId = db.transactionDao().findTransferFeeFor(outId)!!.id

        transactionRepository.updateEditableTransaction(
            outId, transferFromAccountId = c, transferToAccountId = cardId
        )

        assertEquals(c, txn(outId).accountId)
        assertEquals(cardId, txn(inId).accountId)
        assertEquals(inId, txn(outId).linkedTransferTransactionId)
        assertEquals(outId, txn(inId).linkedTransferTransactionId)
        assertTrue(txn(inId).isCreditCardBillPayment)
        assertEquals(cardId, txn(inId).paysOffAccountId)
        assertEquals(TxnKind.CC_BILL_PAYMENT, txn(inId).txnKind)
        assertFalse(txn(outId).isCreditCardBillPayment)
        assertEquals(10_000L, txn(outId).debitMinorUnits)
        assertEquals(10_000L, txn(inId).creditMinorUnits)
        // Same expense row, moved to the new source and pointed at the new destination.
        val fee = db.transactionDao().findTransferFeeFor(outId)!!
        assertEquals(feeId, fee.id)
        assertEquals(c, fee.accountId)
        assertTrue(fee.notes!!.contains("CREDIT_CARD"))
        assertEquals(-10_500L, balance(c))
        assertEquals(0L, balance(a))
        assertEquals(0L, balance(b))
        assertTrue("moving onto a card must recalculate its outstanding", outstanding(cardId) != initialOutstanding)
    }

    @Test
    fun changingOnlyTheDestinationKeepsTheSourceFeeAndChangingOnlyTheSourceMovesIt() = runBlocking {
        val a = insertAccount(AccountType.BANK)
        val b = insertAccount(AccountType.BANK)
        val c = insertAccount(AccountType.BANK)
        val cardId = insertAccount(AccountType.CREDIT_CARD, outstanding = 2_000)
        val (outId, inId) = transferWithFee(a, b)

        transactionRepository.updateEditableTransaction(outId, transferToAccountId = cardId)

        assertEquals(a, txn(outId).accountId)
        assertEquals(cardId, txn(inId).accountId)
        assertTrue(txn(inId).isCreditCardBillPayment)
        val feeAfterDestination = db.transactionDao().findTransferFeeFor(outId)!!
        assertEquals(a, feeAfterDestination.accountId)
        assertTrue(feeAfterDestination.notes!!.contains("CREDIT_CARD"))
        assertEquals(-10_500L, balance(a))
        assertEquals(0L, balance(b))

        transactionRepository.updateEditableTransaction(inId, transferFromAccountId = c)

        assertEquals(c, txn(outId).accountId)
        assertEquals(cardId, txn(inId).accountId)
        assertEquals(c, db.transactionDao().findTransferFeeFor(outId)!!.accountId)
        assertEquals(0L, balance(a))
        assertEquals(-10_500L, balance(c))
    }

    @Test
    fun transferAccountsCannotBeMovedWhenThePaymentSettlesABill() = runBlocking {
        val bankId = insertAccount(AccountType.BANK)
        val otherBank = insertAccount(AccountType.BANK)
        val cardId = insertAccount(AccountType.CREDIT_CARD, outstanding = 5_000)
        val billId = db.billDao().insert(
            BillEntity(
                billerName = "HDFC Card", billerType = BillerType.CREDIT_CARD,
                accountReferenceId = "1234", nickname = "Card", linkedAccountId = cardId,
                billingCycle = BillingCycle.MONTHLY, nextDueDateEpochMillis = at(20),
                scheduleAnchorDay = 20, estimatedAmountMinorUnits = 5_000,
                businessPersonal = BusinessPersonal.PERSONAL,
                createdAtEpochMillis = 0, updatedAtEpochMillis = 0
            )
        )
        val instanceId = db.billDao().insertInstance(
            BillInstanceEntity(billId = billId, dueDateEpochMillis = at(20), amountDueMinorUnits = 5_000)
        )
        val cardLegId = billRepository.recordCreditCardBillPayment(
            instanceId = instanceId, sourceAccountId = bankId,
            amountMinorUnits = 5_000, occurredAtEpochMillis = at(18)
        )
        val bankLegId = txn(cardLegId).linkedTransferTransactionId!!

        expectIllegalArgument("an allocated bill payment cannot be re-pointed") {
            runBlocking {
                transactionRepository.updateEditableTransaction(
                    bankLegId, transferFromAccountId = otherBank
                )
            }
        }

        assertEquals(bankId, txn(bankLegId).accountId)
        assertEquals(cardId, txn(cardLegId).accountId)
        assertEquals(1, db.billDao().findAllocationsForInstance(instanceId).size)
        assertEquals(5_000L, db.billDao().findInstanceById(instanceId)!!.paidAmountMinorUnits)
    }

    @Test
    fun deletingTheFeeDirectlyClearsTheTransferMetadataAndDoesNotResurrectOnEdit() = runBlocking {
        val a = insertAccount(AccountType.BANK)
        val b = insertAccount(AccountType.BANK)
        val (outId, inId) = transferWithFee(a, b)
        val feeId = db.transactionDao().findTransferFeeFor(outId)!!.id

        transactionRepository.deleteTransaction(feeId)

        assertNull(db.transactionDao().findById(feeId))
        assertNotNull(db.transactionDao().findById(outId))
        assertNotNull(db.transactionDao().findById(inId))
        assertNull(TransferFeeMetadata.feeIdOf(txn(outId).metadataJson))
        assertNull(db.transactionDao().findTransferFeeFor(outId))
        assertEquals(-10_000L, balance(a))
        assertEquals(10_000L, balance(b))

        transactionRepository.updateEditableTransaction(outId, occurredAtEpochMillis = at(9))

        assertNull(db.transactionDao().findTransferFeeFor(outId))
        assertNull(TransferFeeMetadata.feeIdOf(txn(outId).metadataJson))
        assertEquals(at(9), txn(inId).occurredAtEpochMillis)
        assertEquals(-10_000L, balance(a))
        assertEquals(10_000L, balance(b))
    }
}
