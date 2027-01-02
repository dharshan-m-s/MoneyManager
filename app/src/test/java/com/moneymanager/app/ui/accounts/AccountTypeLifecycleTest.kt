package com.moneymanager.app.ui.accounts

import android.os.Looper
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.moneymanager.app.data.accountingService
import com.moneymanager.app.data.billRecurrenceService
import com.moneymanager.app.data.local.db.MoneyManagerDatabase
import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.data.repository.AccountRepository
import com.moneymanager.app.data.repository.AccountingService
import com.moneymanager.app.data.repository.AttachmentRepository
import com.moneymanager.app.data.repository.BackupManager
import com.moneymanager.app.data.repository.BillRepository
import com.moneymanager.app.data.repository.TransactionRepository
import com.moneymanager.app.domain.accounting.TransactionClassifier
import com.moneymanager.app.domain.accounting.TransactionSemantics
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.domain.model.AccountTypeFormSpec
import com.moneymanager.app.domain.model.AccountTypeMetadata
import com.moneymanager.app.domain.model.AccountTypeMetadataCodec
import com.moneymanager.app.domain.model.BusinessPersonal
import com.moneymanager.app.data.repository.NewTransactionInput
import com.moneymanager.app.domain.model.Money
import com.moneymanager.app.domain.model.PaymentType
import com.moneymanager.app.domain.model.TxnKind
import com.moneymanager.app.domain.model.TxnSubType
import com.moneymanager.app.domain.reporting.FinancialSummary
import com.moneymanager.app.domain.reporting.TransactionDisplayClass
import com.moneymanager.app.domain.reporting.TransactionDisplayClassifier
import com.moneymanager.app.ui.accountedit.AccountEditViewModel
import com.moneymanager.app.ui.navigation.Destination
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.math.BigDecimal

/**
 * End-to-end lifecycle coverage for every user-creatable account category.
 *
 * These tests use the real Room database and the real ViewModels/repositories so a category that
 * is only reachable through dormant legacy UI cannot pass by accident. The explicit type comes
 * from navigation, is persisted unchanged, and drives fields, balances, transaction semantics and
 * deletion behaviour.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AccountTypeLifecycleTest {

    private lateinit var db: MoneyManagerDatabase
    private lateinit var service: AccountingService
    private lateinit var backupManager: BackupManager
    private lateinit var accountRepository: AccountRepository
    private lateinit var transactionRepository: TransactionRepository
    private val viewModels = mutableListOf<androidx.lifecycle.ViewModel>()

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        db = Room.inMemoryDatabaseBuilder(context, MoneyManagerDatabase::class.java)
            .allowMainThreadQueries().build()
        service = db.accountingService()
        backupManager = BackupManager(context, db, db.transactionDao(), db.accountDao(), db.categoryDao())
        accountRepository = AccountRepository(
            db.accountDao(), backupManager, db.transactionDao(), db.billDao(), db
        )
        transactionRepository = TransactionRepository(
            db, db.transactionDao(), db.accountDao(), db.categoryDao(), db.billDao(),
            service, backupManager, AttachmentRepository(context, db.transactionAttachmentDao()),
            BillRepository(
                database = db,
                billDao = db.billDao(),
                transactionDao = db.transactionDao(),
                accountDao = db.accountDao(),
                accountingService = service,
                billRecurrenceService = db.billRecurrenceService(),
                backupManager = backupManager
            )
        )
    }

    @After
    fun tearDown() {
        viewModels.forEach { vm -> runCatching { vm.viewModelScope.cancel() } }
        db.close()
    }

    private fun pumpUntil(description: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 15_000
        while (!condition()) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            if (System.currentTimeMillis() > deadline) fail("Timed out waiting for $description")
            Thread.sleep(5)
        }
    }

    private fun createViewModel(): AccountCreateViewModel =
        AccountCreateViewModel(db.accountDao(), db, service, backupManager)
            .also { viewModels.add(it) }

    private fun editViewModel(): AccountEditViewModel =
        AccountEditViewModel(db.accountDao(), service, backupManager, db, accountRepository)
            .also { viewModels.add(it) }

    private suspend fun insertAccount(
        type: AccountType,
        source: String = "lifecycle-${type.name}-${System.nanoTime()}",
        balance: Long = 0L,
        parentId: Long? = null,
        active: Boolean = true,
        hide: Boolean = false,
        deleted: Boolean = false,
        metadata: String? = null
    ): Long = db.accountDao().insert(
        AccountEntity(
            sourceAccountId = source,
            institutionName = "Provider ${type.name}",
            nickname = "${type.name} account",
            accountType = type,
            businessPersonal = BusinessPersonal.PERSONAL,
            openingBalanceMinorUnits = balance,
            currentBalanceMinorUnits = balance,
            parentAccountId = parentId,
            metadataJson = metadata,
            active = active,
            hide = hide,
            deleted = deleted,
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L
        )
    )

    @Test
    fun everyCreatableTypeIsPersistedWithItsExplicitTypeAndOnlyItsOwnFields() {
        val types = AccountType.entries.filter { AccountTypeFormSpec.supportsCreation(it) }
        assertEquals(
            setOf(
                AccountType.BANK, AccountType.DEBIT_CARD, AccountType.PREPAID_CARD,
                AccountType.WALLET, AccountType.CASH, AccountType.INVESTMENT, AccountType.LOAN
            ),
            types.toSet()
        )

        types.forEach { type ->
            val vm = createViewModel()
            vm.initialize(type)
            pumpUntil("$type form ready") { vm.state.value.accountType == type }
            vm.nickname("${type.name} account")
            vm.institutionName("Provider ${type.name}")
            vm.reference("REF-${type.name}-1234")
            vm.openingBalance("100")
            when (type) {
                AccountType.DEBIT_CARD, AccountType.PREPAID_CARD -> {
                    // Cards are identified by last four digits only; no duplicate full card number.
                    vm.metadata("cardLast4", "1234")
                    vm.metadata("expiry", "12/29")
                }
                AccountType.INVESTMENT -> vm.metadata("holding", "Nifty index fund")
                AccountType.LOAN -> {
                    vm.metadata("loanReference", "LOAN-9")
                    vm.metadata("interestRate", "8.5")
                    vm.metadata("dueDateLabel", "05 Dec 2026")
                }
                else -> Unit
            }
            vm.save()
            pumpUntil("$type saved") { vm.state.value.saved || vm.state.value.error != null }

            val state = vm.state.value
            assertNull("$type save error", state.error)
            val persisted = runBlocking { db.accountDao().findAll().last { it.accountType == type } }
            assertEquals(type, persisted.accountType)
            assertEquals("${type.name} account", persisted.nickname)
            assertEquals(10_000L, persisted.openingBalanceMinorUnits)
            assertEquals(10_000L, persisted.currentBalanceMinorUnits)
            if (AccountTypeFormSpec.showInstitution(type)) {
                assertEquals("Provider ${type.name}", persisted.institutionName)
            } else {
                assertEquals("Cash", persisted.institutionName)
            }
            val metadata = AccountTypeMetadataCodec.decode(persisted.metadataJson)
            when (type) {
                AccountType.BANK -> assertEquals("1234", metadata.accountNumberLast4)
                AccountType.DEBIT_CARD, AccountType.PREPAID_CARD -> {
                    assertEquals("1234", metadata.cardLast4)
                    assertEquals("12/29", metadata.expiry)
                }
                AccountType.INVESTMENT -> assertEquals("Nifty index fund", metadata.holding)
                AccountType.LOAN -> {
                    assertEquals("LOAN-9", metadata.loanReference)
                    assertEquals("8.5", metadata.interestRate)
                    assertEquals("05 Dec 2026", metadata.dueDateLabel)
                }
                else -> assertNull(persisted.metadataJson)
            }
        }
    }

    @Test
    fun creditCardCannotBeCreatedThroughTheGenericTypedForm() {
        val vm = createViewModel()
        vm.initialize(AccountType.CREDIT_CARD)
        assertNotNull(vm.state.value.error)
        assertTrue(vm.state.value.error!!.contains("credit card form"))
        assertTrue(runBlocking { db.accountDao().findAll() }.none { it.accountType == AccountType.CREDIT_CARD })
    }

    @Test
    fun typedCreationRouteCarriesTheExactEnumName() {
        assertEquals("account_create/LOAN", Destination.AccountCreate.route(AccountType.LOAN))
        assertEquals("account_create/PREPAID_CARD", Destination.AccountCreate.route(AccountType.PREPAID_CARD))
        assertTrue(Destination.AccountCreate.route.contains("{accountType}"))
    }

    @Test
    fun linkedDebitCardStartsFromZeroAndMirrorsItsBank() = runBlocking {
        val parentId = insertAccount(AccountType.BANK, balance = 50_000L)
        val vm = createViewModel()
        vm.initialize(AccountType.DEBIT_CARD)
        pumpUntil("bank options loaded") { vm.state.value.bankOptions.any { it.id == parentId } }
        vm.nickname("ATM card")
        vm.institutionName("Provider BANK")
        vm.metadata("cardLast4", "9999")
        vm.parentBankId(parentId)
        vm.openingBalance("900")
        vm.save()
        pumpUntil("card saved") { vm.state.value.saved || vm.state.value.error != null }

        assertNull(vm.state.value.error)
        val card = db.accountDao().findAll().first { it.accountType == AccountType.DEBIT_CARD }
        assertEquals(parentId, card.parentAccountId)
        assertEquals(0L, card.openingBalanceMinorUnits)
        assertEquals(db.accountDao().findById(parentId)!!.currentBalanceMinorUnits, card.currentBalanceMinorUnits)
    }

    @Test
    fun loanAndInvestmentManualBalancesArePersistedLikeOtherSupportedTypes() {
        listOf(AccountType.LOAN, AccountType.INVESTMENT).forEach { type ->
            val accountId = runBlocking { insertAccount(type) }
            val vm = editViewModel()
            vm.load(accountId)
            pumpUntil("$type editor loaded") { vm.state.value.accountId == accountId }
            vm.manualBalanceEnabled(true)
            vm.currentBalance("1234.56")
            vm.save()
            pumpUntil("$type checkpoint saved") { vm.state.value.saved || vm.state.value.error != null }

            assertNull(vm.state.value.error)
            val persisted = runBlocking { db.accountDao().findById(accountId)!! }
            assertEquals(123_456L, persisted.manualBalanceOverrideMinorUnits)
            assertEquals(123_456L, persisted.currentBalanceMinorUnits)
            assertEquals(type, persisted.accountType)
        }
    }

    @Test
    fun archivedAccountCannotBeResurrectedByAMetadataEditButCanBeRestoredExplicitly() = runBlocking {
        val accountId = insertAccount(AccountType.WALLET)
        db.accountDao().softDeleteById(accountId, 10L)

        val vm = editViewModel()
        vm.load(accountId)
        pumpUntil("archived editor loaded") { vm.state.value.accountId == accountId }
        assertTrue(vm.state.value.archived)
        vm.active(true)
        vm.hide(false)
        vm.save()
        pumpUntil("metadata save completed") { vm.state.value.saved || vm.state.value.error != null }

        val afterEdit = db.accountDao().findById(accountId)!!
        assertTrue("still archived", afterEdit.deleted)
        assertFalse("metadata edit cannot revive it", afterEdit.active)
        assertTrue("metadata edit cannot make it visible", afterEdit.hide)

        assertTrue(accountRepository.restoreAccount(accountId).isSuccess)
        val restored = db.accountDao().findById(accountId)!!
        assertFalse(restored.deleted)
        assertTrue(restored.active)
        assertFalse(restored.hide)
    }

    @Test
    fun archivingAParentBankAlsoArchivesItsLinkedDebitCard() = runBlocking {
        val bankId = insertAccount(AccountType.BANK)
        val cardId = insertAccount(AccountType.DEBIT_CARD, parentId = bankId)

        assertTrue(accountRepository.deleteAccountSafely(bankId).getOrThrow())

        assertTrue(db.accountDao().findById(bankId)!!.deleted)
        assertTrue("linked card must not stay live under an archived parent", db.accountDao().findById(cardId)!!.deleted)
    }

    @Test
    fun transactionPickersOnlyOfferLiveVisibleAccounts() = runBlocking {
        val live = insertAccount(AccountType.WALLET)
        insertAccount(AccountType.CASH, active = false)
        insertAccount(AccountType.PREPAID_CARD, hide = true)
        insertAccount(AccountType.BANK, deleted = true)

        val selectable = db.accountDao().observeSelectable().first()
        assertEquals(listOf(live), selectable.map { it.id })
    }

    @Test
    fun loanPrincipalMovementsAreNotSpendsAndNeverBecomeTransfersOrIncome() = runBlocking {
        val cases = listOf(
            Triple(AccountType.LOAN, true, TxnKind.LOAN_DISBURSEMENT),
            Triple(AccountType.LOAN, false, TxnKind.LOAN_REPAYMENT)
        )
        cases.forEach { (type, isIncome, expectedKind) ->
            val accountId = insertAccount(type)
            val txnId = transactionRepository.addTransaction(
                NewTransactionInput(
                    occurredAtEpochMillis = 1_760_000_000_000L,
                    accountId = accountId,
                    categoryId = null,
                    rawCategoryName = "principal",
                    merchantReceiverSender = "principal",
                    amount = Money.fromRupees(BigDecimal("100")),
                    isIncome = isIncome,
                    paymentType = PaymentType.UPI,
                    businessPersonal = BusinessPersonal.PERSONAL,
                    notes = null,
                    reimbursable = false
                )
            )
            val txn = db.transactionDao().findById(txnId)!!
            assertEquals(expectedKind, txn.txnKind)
            assertEquals(if (isIncome) TxnSubType.TRANSFER_IN else TxnSubType.TRANSFER_OUT, txn.txnSubType)
            assertEquals(TransactionDisplayClass.NOT_A_SPEND, TransactionDisplayClassifier.classify(txn))

            // Even a misleading import correction cannot promote a transfer to spend/income.
            val overridden = txn.copy(reportingClassOverride = if (isIncome) "INCOME" else "EXPENSE")
            val accounts = mapOf(accountId to db.accountDao().findById(accountId)!!)
            assertFalse(FinancialSummary.isIncomeRow(overridden, accounts))
            assertFalse(FinancialSummary.isSpendRow(overridden, accounts))
        }
    }

    @Test
    fun investmentAccountIncomeAndSpendFollowEntryDirectionAndStatisticsToggle() = runBlocking {
        val investmentId = insertAccount(AccountType.INVESTMENT)
        val accounts = mapOf(investmentId to db.accountDao().findById(investmentId)!!)

        suspend fun add(isIncome: Boolean, include: Boolean): com.moneymanager.app.data.local.entity.TransactionEntity {
            val id = transactionRepository.addTransaction(
                NewTransactionInput(
                    occurredAtEpochMillis = 1_760_000_000_000L,
                    accountId = investmentId,
                    categoryId = null,
                    rawCategoryName = if (isIncome) "Interest" else "Fees",
                    merchantReceiverSender = "Investment entry",
                    amount = Money.fromRupees(BigDecimal("100")),
                    isIncome = isIncome,
                    paymentType = PaymentType.UPI,
                    businessPersonal = BusinessPersonal.PERSONAL,
                    notes = null,
                    reimbursable = false,
                    includeInStatistics = include
                )
            )
            return db.transactionDao().findById(id)!!
        }

        val income = add(isIncome = true, include = true)
        assertEquals(TxnKind.REGULAR, income.txnKind)
        assertEquals(TxnSubType.INCOME, income.txnSubType)
        assertEquals(TransactionDisplayClass.INCOME, TransactionDisplayClassifier.classify(income))
        assertTrue(FinancialSummary.isIncomeRow(income, accounts))
        assertFalse(FinancialSummary.isSpendRow(income, accounts))

        val excludedIncome = add(isIncome = true, include = false)
        assertEquals(TxnSubType.INCOME, excludedIncome.txnSubType)
        assertEquals(TransactionDisplayClass.NOT_A_SPEND, TransactionDisplayClassifier.classify(excludedIncome))
        assertFalse(FinancialSummary.isIncomeRow(excludedIncome, accounts))
        assertFalse(FinancialSummary.isSpendRow(excludedIncome, accounts))

        val spend = add(isIncome = false, include = true)
        assertEquals(TxnKind.REGULAR, spend.txnKind)
        assertEquals(TxnSubType.EXPENSE, spend.txnSubType)
        assertEquals(TransactionDisplayClass.EXPENSE, TransactionDisplayClassifier.classify(spend))
        assertFalse(FinancialSummary.isIncomeRow(spend, accounts))
        assertTrue(FinancialSummary.isSpendRow(spend, accounts))

        val excludedSpend = add(isIncome = false, include = false)
        assertEquals(TxnSubType.EXPENSE, excludedSpend.txnSubType)
        assertEquals(TransactionDisplayClass.NOT_A_SPEND, TransactionDisplayClassifier.classify(excludedSpend))
        assertFalse(FinancialSummary.isIncomeRow(excludedSpend, accounts))
        assertFalse(FinancialSummary.isSpendRow(excludedSpend, accounts))
    }

    /**
     * The wallet "Add income" screen is real income. Loading value from another account is a
     * linked transfer and must stay a transfer, so the two gestures never get conflated.
     */
    @Test
    fun walletIncomeIsIncomeWhileATransferIntoTheWalletStaysATransfer() = runBlocking {
        val walletId = insertAccount(AccountType.WALLET)
        val bankId = insertAccount(AccountType.BANK, balance = 100_000L)

        val incomeId = transactionRepository.addTransaction(
            NewTransactionInput(
                occurredAtEpochMillis = 1_760_000_000_000L,
                accountId = walletId,
                categoryId = null,
                rawCategoryName = "Salary",
                merchantReceiverSender = "Employer",
                amount = Money.fromRupees(BigDecimal("100")),
                isIncome = true,
                paymentType = PaymentType.UPI,
                businessPersonal = BusinessPersonal.PERSONAL,
                notes = null,
                reimbursable = false
            )
        )
        val income = db.transactionDao().findById(incomeId)!!
        assertEquals(TxnKind.REGULAR, income.txnKind)
        assertEquals(TxnSubType.INCOME, income.txnSubType)
        assertEquals(TransactionDisplayClass.INCOME, TransactionDisplayClassifier.classify(income))

        val accounts = db.accountDao().findAll().associateBy { it.id }
        assertTrue(FinancialSummary.isIncomeRow(income, accounts))
        assertFalse(FinancialSummary.isSpendRow(income, accounts))

        val (outId, inId) = transactionRepository.createTransfer(
            occurredAtEpochMillis = 1_760_000_000_000L,
            fromAccountId = bankId,
            toAccountId = walletId,
            amount = Money.fromRupees(BigDecimal("100")),
            notes = null
        )
        val transferIn = db.transactionDao().findById(inId)!!
        assertEquals(walletId, transferIn.accountId)
        assertEquals(TxnSubType.TRANSFER_IN, transferIn.txnSubType)
        assertEquals(outId, transferIn.linkedTransferTransactionId)
        assertEquals(TransactionDisplayClass.TRANSFER, TransactionDisplayClassifier.classify(transferIn))
        val refreshed = db.accountDao().findAll().associateBy { it.id }
        assertFalse(FinancialSummary.isIncomeRow(transferIn, refreshed))
        assertFalse(FinancialSummary.isSpendRow(transferIn, refreshed))
    }

    @Test
    fun changingAccountTypeKeepsTheSameRowAndItsTransactions() = runBlocking {
        val walletId = insertAccount(AccountType.WALLET)
        val bankId = insertAccount(AccountType.BANK, balance = 100_000L)
        val incomeId = transactionRepository.addTransaction(
            NewTransactionInput(
                occurredAtEpochMillis = 1_760_000_000_000L,
                accountId = walletId,
                categoryId = null,
                rawCategoryName = "Salary",
                merchantReceiverSender = "Employer",
                amount = Money.fromRupees(BigDecimal("250")),
                isIncome = true,
                paymentType = PaymentType.UPI,
                businessPersonal = BusinessPersonal.PERSONAL,
                notes = null,
                reimbursable = false
            )
        )
        val (_, transferInId) = transactionRepository.createTransfer(
            occurredAtEpochMillis = 1_760_000_000_000L,
            fromAccountId = bankId,
            toAccountId = walletId,
            amount = Money.fromRupees(BigDecimal("50")),
            notes = null
        )
        val balanceBeforeMigration = db.accountDao().findById(walletId)!!.currentBalanceMinorUnits

        val vm = editViewModel()
        vm.load(walletId)
        pumpUntil("wallet editor loaded") { vm.state.value.accountId == walletId }
        vm.accountType(AccountType.PREPAID_CARD)
        vm.metadata("cardLast4", "1234")
        vm.save()
        pumpUntil("type migration saved") { vm.state.value.saved || vm.state.value.error != null }

        assertNull(vm.state.value.error)
        val migrated = db.accountDao().findById(walletId)!!
        assertEquals("the same account id is reused", AccountType.PREPAID_CARD, migrated.accountType)
        assertEquals("1234", AccountTypeMetadataCodec.decode(migrated.metadataJson).cardLast4)
        // Every existing row still points at the migrated account, including the transfer side.
        assertEquals(walletId, db.transactionDao().findById(incomeId)!!.accountId)
        assertEquals(walletId, db.transactionDao().findById(transferInId)!!.accountId)
        assertNotNull(db.transactionDao().findById(transferInId)!!.linkedTransferTransactionId)
        // Migration must not move money or double-count: the displayed balance is unchanged.
        assertEquals(balanceBeforeMigration, migrated.currentBalanceMinorUnits)
        // The income row is still income under the new (still cash-like) type.
        assertEquals(
            TransactionDisplayClass.INCOME,
            TransactionDisplayClassifier.classify(db.transactionDao().findById(incomeId)!!)
        )
    }

    @Test
    fun changingAccountTypeRequiresTheNewTypesRequiredFields() = runBlocking {
        val walletId = insertAccount(AccountType.WALLET)
        val vm = editViewModel()
        vm.load(walletId)
        pumpUntil("wallet editor loaded") { vm.state.value.accountId == walletId }

        vm.accountType(AccountType.DEBIT_CARD)
        // A debit card needs its last four digits; the type change must prompt for them.
        vm.save()
        pumpUntil("validation completes") { vm.state.value.saved || vm.state.value.error != null }

        assertNotNull(vm.state.value.error)
        assertTrue(vm.state.value.error!!.contains("last 4"))
        assertEquals(
            "the persisted row is untouched until the new type is complete",
            AccountType.WALLET,
            db.accountDao().findById(walletId)!!.accountType
        )
    }

    @Test
    fun cardBillPaymentWithExpenseSubtypeIsASettlementNotAPurchase() = runBlocking {
        assertEquals(
            TransactionSemantics.CARD_PAYMENT,
            TransactionClassifier.classify(TxnSubType.EXPENSE, TxnKind.CC_BILL_PAYMENT, AccountType.CREDIT_CARD)
        )
        assertEquals(
            TransactionSemantics.TRANSFER_OUT,
            TransactionClassifier.classify(TxnSubType.EXPENSE, TxnKind.CC_BILL_PAYMENT, AccountType.BANK)
        )

        val cardId = insertAccount(AccountType.CREDIT_CARD)
        val card = db.accountDao().findById(cardId)!!
        val payment = com.moneymanager.app.data.local.entity.TransactionEntity(
            occurredAtEpochMillis = 1L,
            rawDateString = "",
            txnType = com.moneymanager.app.domain.model.TxnType.DEBIT_TRANSACTION,
            txnSubType = TxnSubType.EXPENSE,
            txnKind = TxnKind.CC_BILL_PAYMENT,
            paymentType = PaymentType.UPI,
            rawPaymentType = PaymentType.UPI.raw,
            businessPersonal = BusinessPersonal.PERSONAL,
            merchantReceiverSender = null,
            categoryId = null,
            rawCategoryName = null,
            accountId = cardId,
            creditMinorUnits = 0L,
            debitMinorUnits = 10_000L,
            balanceSnapshotMinorUnits = null,
            outstandingSnapshotMinorUnits = null,
            availableLimitSnapshotMinorUnits = null,
            notes = null,
            reimbursable = false,
            reimbursed = false,
            isHistoricalImport = false,
            dedupeFingerprint = "cc-expense-leg",
            reportingClassOverride = "EXPENSE",
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L
        )
        val accounts = mapOf(cardId to card)
        assertFalse(FinancialSummary.isSpendRow(payment, accounts))
        assertFalse(FinancialSummary.isIncomeRow(payment, accounts))
    }

    @Test
    fun institutionCatalogProvidesTypedIssuerDirectories() {
        assertEquals("State Bank of India", com.moneymanager.app.domain.model.InstitutionCatalog.resolve("SBI"))
        assertTrue(
            com.moneymanager.app.domain.model.InstitutionCatalog.forType(AccountType.CREDIT_CARD)
                .any { it.name == "HDFC Bank" }
        )
        assertTrue(
            com.moneymanager.app.domain.model.InstitutionCatalog.forType(AccountType.PREPAID_CARD)
                .any { it.name == "SBI Metro Card" }
        )
        assertTrue(
            com.moneymanager.app.domain.model.InstitutionCatalog.forType(AccountType.WALLET)
                .none { it.kind == com.moneymanager.app.domain.model.InstitutionKind.BANK }
        )
    }

    @Test
    fun issuerOnlyPrepaidCardDoesNotCreateOrLinkABankAccount() {
        val vm = createViewModel()
        vm.initialize(AccountType.PREPAID_CARD)
        pumpUntil("prepaid form ready") { vm.state.value.accountType == AccountType.PREPAID_CARD }
        vm.nickname("SBI Metro card")
        vm.institutionName("SBI Metro Card")
        vm.metadata("cardLast4", "4821")
        vm.openingBalance("500")

        vm.save()
        pumpUntil("prepaid saved") { vm.state.value.saved || vm.state.value.error != null }

        assertNull(vm.state.value.error)
        val cards = runBlocking { db.accountDao().findAll() }
        assertEquals(1, cards.size)
        val card = cards.single()
        assertEquals(AccountType.PREPAID_CARD, card.accountType)
        assertEquals("SBI Metro Card", card.institutionName)
        assertNull(card.parentAccountId)
        val metadata = AccountTypeMetadataCodec.decode(card.metadataJson)
        assertEquals("4821", metadata.cardLast4)
        assertEquals("", metadata.fundingBankAccountId)
        assertEquals(50_000L, card.currentBalanceMinorUnits)
    }

    @Test
    fun prepaidCardCanLinkAFundingBankWithoutMirroringItsBalance() = runBlocking {
        val bankId = insertAccount(AccountType.BANK, source = "hdfc-linked", balance = 500_000L)
        db.accountDao().update(db.accountDao().findById(bankId)!!.copy(institutionName = "HDFC Bank"))
        val vm = createViewModel()
        vm.initialize(AccountType.PREPAID_CARD)
        pumpUntil("prepaid form ready") { vm.state.value.bankOptions.any { it.id == bankId } }
        vm.nickname("HDFC prepaid")
        vm.institutionName("HDFC Bank")
        vm.metadata("cardLast4", "7712")
        vm.parentBankId(bankId)
        vm.openingBalance("800")

        vm.save()
        pumpUntil("prepaid saved") { vm.state.value.saved || vm.state.value.error != null }

        assertNull(vm.state.value.error)
        val card = db.accountDao().findAll().first { it.accountType == AccountType.PREPAID_CARD }
        assertNull("prepaid is not a spending child of the bank", card.parentAccountId)
        assertEquals(bankId.toString(), AccountTypeMetadataCodec.decode(card.metadataJson).fundingBankAccountId)
        assertEquals(80_000L, card.currentBalanceMinorUnits)
        assertEquals(500_000L, db.accountDao().findById(bankId)!!.currentBalanceMinorUnits)
    }

    @Test
    fun debitCardCanCreateItsBankAccountInTheSameExplicitFlow() {
        val vm = createViewModel()
        vm.initialize(AccountType.DEBIT_CARD)
        pumpUntil("debit form ready") { vm.state.value.accountType == AccountType.DEBIT_CARD }
        vm.nickname("ATM card")
        vm.institutionName("HDFC Bank")
        vm.metadata("cardLast4", "2468")
        vm.bankAccountMode(BankAccountLinkMode.CREATE_NEW)
        vm.newBankAccountNumber("9876543210")
        vm.newBankAccountName("Salary account")
        vm.openingBalance("25000")

        vm.save()
        pumpUntil("debit with new bank saved") { vm.state.value.saved || vm.state.value.error != null }

        assertNull(vm.state.value.error)
        val accounts = runBlocking { db.accountDao().findAll() }
        val bank = accounts.first { it.accountType == AccountType.BANK }
        val card = accounts.first { it.accountType == AccountType.DEBIT_CARD }
        assertEquals("HDFC Bank", bank.institutionName)
        assertEquals("Salary account", bank.nickname)
        assertEquals("3210", AccountTypeMetadataCodec.decode(bank.metadataJson).accountNumberLast4)
        assertEquals(2_500_000L, bank.currentBalanceMinorUnits)
        assertEquals(bank.id, card.parentAccountId)
        assertEquals(0L, card.openingBalanceMinorUnits)
        assertEquals(bank.currentBalanceMinorUnits, card.currentBalanceMinorUnits)
    }

    @Test
    fun debitCardCannotLinkAnAccountFromADifferentBank() = runBlocking {
        val bankId = insertAccount(AccountType.BANK, source = "other-bank")
        db.accountDao().update(db.accountDao().findById(bankId)!!.copy(institutionName = "Provider BANK"))
        val vm = createViewModel()
        vm.initialize(AccountType.DEBIT_CARD)
        pumpUntil("debit form ready") { vm.state.value.bankOptions.any { it.id == bankId } }
        vm.nickname("Wrong bank card")
        vm.institutionName("HDFC Bank")
        vm.metadata("cardLast4", "1357")
        vm.parentBankId(bankId)

        vm.save()
        pumpUntil("validation completed") { vm.state.value.error != null || vm.state.value.saved }

        assertNotNull(vm.state.value.error)
        assertTrue(db.accountDao().findAll().none { it.accountType == AccountType.DEBIT_CARD })
    }

    @Test
    fun prepaidCardCanMigrateToWalletAndBackToPrepaid() = runBlocking {
        val metadata = AccountTypeMetadataCodec.encode(
            AccountTypeMetadata(cardLast4 = "1234", expiry = "12/30")
        )
        val id = insertAccount(AccountType.PREPAID_CARD, metadata = metadata)

        val first = editViewModel()
        first.load(id)
        pumpUntil("prepaid editor loaded") { first.state.value.accountId == id }
        first.accountType(AccountType.WALLET)
        first.save()
        pumpUntil("wallet migration saved") { first.state.value.saved || first.state.value.error != null }
        assertNull(first.state.value.error)
        assertEquals(AccountType.WALLET, db.accountDao().findById(id)!!.accountType)

        val second = editViewModel()
        second.load(id)
        pumpUntil("wallet editor loaded") { second.state.value.accountId == id }
        assertEquals(AccountType.WALLET, second.state.value.accountType)
        second.accountType(AccountType.PREPAID_CARD)
        second.save()
        pumpUntil("prepaid migration saved") { second.state.value.saved || second.state.value.error != null }
        assertNull(second.state.value.error)
        assertEquals(AccountType.PREPAID_CARD, db.accountDao().findById(id)!!.accountType)
    }

    @Test
    fun prepaidRoundTripKeepsFundingBankLink() = runBlocking {
        val bankId = insertAccount(AccountType.BANK, source = "funding-bank")
        val metadata = AccountTypeMetadataCodec.encode(
            AccountTypeMetadata(cardLast4 = "4321", fundingBankAccountId = bankId.toString())
        )
        val id = insertAccount(AccountType.PREPAID_CARD, metadata = metadata)

        val first = editViewModel()
        first.load(id)
        pumpUntil("prepaid loaded") { first.state.value.accountId == id }
        first.accountType(AccountType.WALLET)
        first.save()
        pumpUntil("wallet saved") { first.state.value.saved || first.state.value.error != null }
        assertNull(first.state.value.error)

        val second = editViewModel()
        second.load(id)
        pumpUntil("wallet loaded") { second.state.value.accountId == id }
        second.accountType(AccountType.PREPAID_CARD)
        second.save()
        pumpUntil("prepaid saved") { second.state.value.saved || second.state.value.error != null }
        assertNull(second.state.value.error)
        val restored = db.accountDao().findById(id)!!
        assertEquals(AccountType.PREPAID_CARD, restored.accountType)
        assertEquals(
            bankId.toString(),
            AccountTypeMetadataCodec.decode(restored.metadataJson).fundingBankAccountId
        )
    }

    @Test
    fun legacyPrepaidWithoutCardDigitsCanStillReturnToPrepaid() = runBlocking {
        val id = insertAccount(AccountType.PREPAID_CARD, metadata = null)
        val first = editViewModel()
        first.load(id)
        pumpUntil("prepaid loaded") { first.state.value.accountId == id }
        first.accountType(AccountType.WALLET)
        first.save()
        pumpUntil("wallet saved") { first.state.value.saved || first.state.value.error != null }
        assertNull(first.state.value.error)

        val second = editViewModel()
        second.load(id)
        pumpUntil("wallet loaded") { second.state.value.accountId == id }
        second.accountType(AccountType.PREPAID_CARD)
        second.save()
        pumpUntil("prepaid save attempted") { second.state.value.saved || second.state.value.error != null }
        assertNull(second.state.value.error)
        assertEquals(AccountType.PREPAID_CARD, db.accountDao().findById(id)!!.accountType)
    }

    @Test
    fun legacyPrepaidFundingLinkMigratesToMetadataWithoutMovingEitherBalance() = runBlocking {
        val bankId = insertAccount(AccountType.BANK, source = "legacy-hdfc", balance = 500_000L)
        val cardId = insertAccount(
            AccountType.PREPAID_CARD,
            source = "legacy-prepaid",
            balance = 80_000L,
            parentId = bankId
        )

        service.repairAndRecalculateAll()

        val bank = db.accountDao().findById(bankId)!!
        val card = db.accountDao().findById(cardId)!!
        assertNull("prepaid no longer mirrors the bank ledger", card.parentAccountId)
        assertEquals(bankId.toString(), AccountTypeMetadataCodec.decode(card.metadataJson).fundingBankAccountId)
        assertEquals(500_000L, bank.currentBalanceMinorUnits)
        assertEquals(80_000L, card.currentBalanceMinorUnits)
    }
}
