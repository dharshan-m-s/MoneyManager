package com.moneymanager.app.data.repository

import androidx.room.Room
import com.moneymanager.app.data.accountingService
import com.moneymanager.app.data.local.db.MoneyManagerDatabase
import com.moneymanager.app.importer.csv.ImportPreview
import com.moneymanager.app.importer.csv.ImportPreviewBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ImportRepositoryTest {

    private lateinit var database: MoneyManagerDatabase
    private lateinit var repository: ImportRepository

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, MoneyManagerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val backupManager = BackupManager(
            context,
            database,
            database.transactionDao(),
            database.accountDao(),
            database.categoryDao()
        )
        val accountRepository = AccountRepository(
            database.accountDao(),
            backupManager,
            database.transactionDao(),
            database.billDao(),
            database
        )
        repository = ImportRepository(
            database,
            accountRepository,
            CategoryRepository(database.categoryDao()),
            database.accountingService(),
            database.transactionDao(),
            backupManager
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `identical rows on separate source lines stay distinct and importable`() = runBlocking {
        val preview = previewWithIdenticalRows(3)

        assertEquals(3, preview.semanticallyValidRows)
        assertEquals(1, preview.withinFileMatchGroups.size)
        assertEquals(listOf(2, 3, 4), preview.withinFileMatchGroups.single())
        assertEquals(3, preview.withinFileMatchRowCount)
        assertEquals(3, preview.validCandidates.map { it.dedupeFingerprint }.distinct().size)

        val result = repository.commit(preview, "matching-details.csv")

        assertEquals(3, result.rowsImported)
        assertEquals(0, result.rowsSkippedAsDuplicate)
        assertEquals(3, database.transactionDao().countByImportBatch(result.batchId))
        assertEquals(3, database.transactionDao().countAll())
    }

    @Test
    fun `reimporting the same source rows skips only previously imported rows`() = runBlocking {
        val preview = previewWithIdenticalRows(3)

        val first = repository.commit(preview, "statement.csv")
        val second = repository.commit(preview, "statement.csv")

        assertEquals(3, first.rowsImported)
        assertEquals(0, first.rowsSkippedAsDuplicate)
        assertEquals(0, second.rowsImported)
        assertEquals(3, second.rowsSkippedAsDuplicate)
        assertEquals(3, database.transactionDao().countAll())
    }

    @Test
    fun `cancellation inside the Room transaction rolls back every import write`() = runBlocking {
        val preview = previewWithIdenticalRows(120)
        lateinit var job: Job

        job = launch {
            repository.commit(preview, "cancelled.csv") { processed, _, _, _ ->
                if (processed >= 60) job.cancel()
            }
        }
        job.join()

        assertTrue(job.isCancelled)
        assertEquals(0, database.transactionDao().countAll())
        assertTrue(database.importDao().observeBatches().first().isEmpty())
        assertTrue(database.accountDao().findAll().isEmpty())
        assertTrue(database.categoryDao().findAllForExport().isEmpty())
        assertTrue(database.transactionDao().findAllForExport().all { it.linkedTransferTransactionId == null })
    }

    @Test
    fun `cancellation at final progress rolls back every import write`() = runBlocking {
        val preview = previewWithIdenticalRows(20)
        lateinit var job: Job
        var cancellation: CancellationException? = null

        job = launch {
            try {
                repository.commit(preview, "late-cancel.csv") { processed, total, _, _ ->
                    if (processed == total) job.cancel()
                }
            } catch (ce: CancellationException) {
                cancellation = ce
            }
        }
        job.join()

        assertTrue("cancelled commit must propagate cancellation", cancellation != null)
        assertTrue(job.isCancelled)
        assertEquals(0, database.transactionDao().countAll())
        assertTrue(database.importDao().observeBatches().first().isEmpty())
        assertTrue(database.accountDao().findAll().isEmpty())
        assertTrue(database.categoryDao().findAllForExport().isEmpty())
    }

    private fun previewWithIdenticalRows(rowCount: Int): ImportPreview {
        val header = "Date,Type,SubType,Txn Type,Payment Type,Business/Personal," +
            "Merchant/Receiver/Sender,Category,Bank Name,Account Id,Account Type,Credit,Debit," +
            "Balance,Outstanding,Available Limit,Notes,Reimbursable,Reimbursed"
        val rows = (2..rowCount + 1).joinToString("\n") {
            "2026/Jan/01 10:00:00,debit-transaction,expense,regular,upi,personal," +
                "Test merchant,Food,Test Bank,acc-1,bank,0,100,100000,null,null,,false,false"
        }
        return ImportPreviewBuilder.build(
            ByteArrayInputStream("$header\n$rows\n".toByteArray(Charsets.UTF_8))
        )
    }
}
