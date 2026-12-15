package com.moneymanager.app.ui.importer

import android.net.Uri
import com.moneymanager.app.data.repository.ImportCommitResult
import com.moneymanager.app.data.repository.ImportRepository
import com.moneymanager.app.importer.csv.ImportClassificationCounts
import com.moneymanager.app.importer.csv.ImportPreview
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ImportViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `rapid file picks start only one analysis and keep matching filename`() = runTest(dispatcher) {
        val vm = newVm()
        val firstGate = CompletableDeferred<Unit>()
        var readCalls = 0

        vm.importReader = { uri, _ ->
            readCalls++
            if (readCalls == 1) firstGate.await()
            val name = uri.lastPathSegment ?: "unknown.csv"
            name to preview(total = 5, valid = 4)
        }

        vm.onFilePicked(Uri.parse("content://test/first.csv"))
        vm.onFilePicked(Uri.parse("content://test/second.csv"))

        // only first call was accepted; second ignored while analyzing
        assertTrue(vm.state.value is ImportUiState.Analyzing)
        // let coroutine start and hit the gate
        runCurrent()
        assertEquals(1, readCalls)

        firstGate.complete(Unit)
        advanceUntilIdle()

        val ready = vm.state.value as ImportUiState.PreviewReady
        assertEquals("first.csv", ready.fileName)
        assertEquals(4, ready.preview.semanticallyValidRows)
    }

    @Test
    fun `second selection can proceed after error`() = runTest(dispatcher) {
        val vm = newVm()
        var readCalls = 0
        vm.importReader = { uri, _ ->
            readCalls++
            if (readCalls == 1) error("bad file")
            (uri.lastPathSegment ?: "x.csv") to preview(total = 2, valid = 2)
        }

        vm.onFilePicked(Uri.parse("content://test/bad.csv"))
        advanceUntilIdle()
        assertTrue(vm.state.value is ImportUiState.Error)

        vm.onFilePicked(Uri.parse("content://test/good.csv"))
        advanceUntilIdle()
        val ready = vm.state.value as ImportUiState.PreviewReady
        assertEquals("good.csv", ready.fileName)
    }

    @Test
    fun `repeated confirm triggers single commit`() = runTest(dispatcher) {
        val vm = newVm()
        vm.importReader = { uri, _ -> (uri.lastPathSegment ?: "x.csv") to preview(total = 3, valid = 3) }
        val commitGate = CompletableDeferred<Unit>()
        var commitCalls = 0
        vm.importCommitter = { _, _, _ ->
            commitCalls++
            commitGate.await()
            ImportCommitResult(batchId = 1, rowsImported = 3, rowsSkippedAsDuplicate = 0, rowsWithProblems = 0)
        }

        vm.onFilePicked(Uri.parse("content://test/file.csv"))
        advanceUntilIdle()
        assertTrue(vm.state.value is ImportUiState.PreviewReady)

        vm.confirmImport()
        vm.confirmImport()
        runCurrent()
        assertEquals(1, commitCalls)
        assertTrue(vm.state.value is ImportUiState.Committing)

        commitGate.complete(Unit)
        advanceUntilIdle()
        assertTrue(vm.state.value is ImportUiState.Done)
    }

    @Test
    fun `reset during analysis clears busy state and ignores stale progress`() = runTest(dispatcher) {
        val vm = newVm()
        val gate = CompletableDeferred<Unit>()
        vm.importReader = { uri, publish ->
            publish(10, 20)
            gate.await()
            publish(20, 20)
            (uri.lastPathSegment ?: "x.csv") to preview(total = 20, valid = 20)
        }

        vm.onFilePicked(Uri.parse("content://test/file.csv"))
        advanceUntilIdle()
        assertTrue(vm.state.value is ImportUiState.Analyzing)

        vm.reset()
        assertTrue(vm.state.value is ImportUiState.Idle)

        gate.complete(Unit)
        advanceUntilIdle()
        assertTrue(vm.state.value is ImportUiState.Idle)

        vm.importReader = { uri, _ -> (uri.lastPathSegment ?: "x.csv") to preview(total = 1, valid = 1) }
        vm.onFilePicked(Uri.parse("content://test/next.csv"))
        advanceUntilIdle()
        val ready = vm.state.value as ImportUiState.PreviewReady
        assertEquals("next.csv", ready.fileName)
    }

    @Test
    fun `stale progress from previous operation cannot overwrite newer preview`() = runTest(dispatcher) {
        val vm = newVm()
        val firstGate = CompletableDeferred<Unit>()
        val staleProgress = CompletableDeferred<Unit>()
        var readCalls = 0
        vm.importReader = { uri, publish ->
            readCalls++
            if (readCalls == 1) {
                firstGate.await()
                publish(99, 100)
                staleProgress.complete(Unit)
                (uri.lastPathSegment ?: "x.csv") to preview(total = 1, valid = 1)
            } else {
                (uri.lastPathSegment ?: "x.csv") to preview(total = 2, valid = 2)
            }
        }

        vm.onFilePicked(Uri.parse("content://test/first.csv"))
        vm.reset()
        vm.onFilePicked(Uri.parse("content://test/second.csv"))
        advanceUntilIdle()
        val ready = vm.state.value as ImportUiState.PreviewReady
        assertEquals("second.csv", ready.fileName)

        firstGate.complete(Unit)
        advanceUntilIdle()
        assertTrue(staleProgress.isCompleted)
        val readyAfter = vm.state.value as ImportUiState.PreviewReady
        assertEquals("second.csv", readyAfter.fileName)
    }

    private fun newVm(): ImportViewModel {
        val context = RuntimeEnvironment.getApplication()
        return ImportViewModel(context, null).apply {
            ioDispatcher = dispatcher
        }
    }

    private fun preview(total: Int, valid: Int): ImportPreview {
        return ImportPreview(
            totalRows = total,
            structurallyValidRows = valid,
            semanticallyValidRows = valid,
            problemRows = emptyList(),
            accountsDiscovered = emptyList(),
            categoriesDiscovered = emptyList(),
            dateRangeStartEpochMillis = null,
            dateRangeEndEpochMillis = null,
            transactionTypeCounts = emptyMap(),
            withinFileDuplicateGroups = emptyList(),
            classificationCounts = ImportClassificationCounts(
                totalRows = total,
                expenses = 0,
                income = 0,
                notASpend = 0,
                transfers = 0,
                refunds = 0,
                ambiguous = 0,
                invalid = 0
            ),
            ambiguousRows = emptyList(),
            validCandidates = emptyList()
        )
    }
}
