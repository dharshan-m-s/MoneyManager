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
    fun `reset during active commit cancels work and allows a new import`() = runTest(dispatcher) {
        val vm = newVm()
        vm.importReader = { uri, _ -> (uri.lastPathSegment ?: "x.csv") to preview(total = 3, valid = 3) }
        val commitGate = CompletableDeferred<Unit>()
        var commitCalls = 0
        vm.importCommitter = { _, _, _ ->
            commitCalls++
            commitGate.await()
            ImportCommitResult(1, 3, 0, 0)
        }

        vm.onFilePicked(Uri.parse("content://test/first.csv"))
        advanceUntilIdle()
        vm.confirmImport()
        runCurrent()
        assertTrue(vm.state.value is ImportUiState.Committing)

        vm.reset()
        assertTrue(vm.state.value is ImportUiState.Idle)

        commitGate.complete(Unit)
        advanceUntilIdle()
        assertEquals(1, commitCalls)
        assertTrue(vm.state.value is ImportUiState.Idle)

        vm.importCommitter = { _, _, _ -> ImportCommitResult(2, 2, 0, 0) }
        vm.onFilePicked(Uri.parse("content://test/after-cancel.csv"))
        advanceUntilIdle()
        assertTrue(vm.state.value is ImportUiState.PreviewReady)

        vm.confirmImport()
        advanceUntilIdle()
        val done = vm.state.value as ImportUiState.Done
        assertEquals(2L, done.result.batchId)
    }

    @Test
    fun `viewmodel clear during active commit cancels work without done or error`() = runTest(dispatcher) {
        val vm = newVm()
        vm.importReader = { uri, _ -> (uri.lastPathSegment ?: "x.csv") to preview(total = 3, valid = 3) }
        val commitGate = CompletableDeferred<Unit>()
        vm.importCommitter = { _, _, _ ->
            commitGate.await()
            ImportCommitResult(1, 3, 0, 0)
        }

        vm.onFilePicked(Uri.parse("content://test/file.csv"))
        advanceUntilIdle()
        vm.confirmImport()
        runCurrent()
        assertTrue(vm.state.value is ImportUiState.Committing)

        vm.clearForTest()
        assertTrue(vm.state.value is ImportUiState.Idle)

        commitGate.complete(Unit)
        advanceUntilIdle()
        assertTrue(vm.state.value !is ImportUiState.Done)
        assertTrue(vm.state.value !is ImportUiState.Error)
    }

    @Test
    fun `cancelled commit cannot publish done or error after its gate completes`() = runTest(dispatcher) {
        val vm = newVm()
        vm.importReader = { uri, _ -> (uri.lastPathSegment ?: "x.csv") to preview(total = 3, valid = 3) }
        val commitGate = CompletableDeferred<Unit>()
        val publishSink = CompletableDeferred<(Int, Int, Int, Int) -> Unit>()
        vm.importCommitter = { _, _, publish ->
            publishSink.complete(publish)
            commitGate.await()
            ImportCommitResult(1, 3, 0, 0)
        }

        vm.onFilePicked(Uri.parse("content://test/file.csv"))
        advanceUntilIdle()
        vm.confirmImport()
        runCurrent()
        val stalePublish = publishSink.await()

        vm.reset()
        commitGate.complete(Unit)
        stalePublish(99, 99, 99, 99)
        advanceUntilIdle()

        assertTrue(vm.state.value is ImportUiState.Idle)
    }

    @Test
    fun `stale commit progress cannot overwrite a newer commit`() = runTest(dispatcher) {
        val vm = newVm()
        val oldGate = CompletableDeferred<Unit>()
        val oldPublishSink = CompletableDeferred<(Int, Int, Int, Int) -> Unit>()
        val newGate = CompletableDeferred<Unit>()
        var commitCalls = 0
        vm.importCommitter = { _, _, publish ->
            val call = ++commitCalls
            if (call == 1) {
                oldPublishSink.complete(publish)
                oldGate.await()
            } else {
                newGate.await()
            }
            ImportCommitResult(call.toLong(), 3, 0, 0)
        }

        vm.importReader = { uri, _ -> (uri.lastPathSegment ?: "x.csv") to preview(total = 3, valid = 3) }
        vm.onFilePicked(Uri.parse("content://test/old.csv"))
        advanceUntilIdle()
        vm.confirmImport()
        runCurrent()

        vm.reset()
        vm.onFilePicked(Uri.parse("content://test/new.csv"))
        advanceUntilIdle()
        vm.confirmImport()
        runCurrent()

        oldPublishSink.await()(99, 99, 99, 99)
        val committing = vm.state.value as ImportUiState.Committing
        assertEquals(0, committing.processed)
        assertEquals(3, committing.total)
        assertEquals(0, committing.imported)
        assertEquals(0, committing.duplicates)

        newGate.complete(Unit)
        advanceUntilIdle()
        val done = vm.state.value as ImportUiState.Done
        assertEquals(2L, done.result.batchId)

        oldGate.complete(Unit)
        advanceUntilIdle()
        assertEquals(2L, (vm.state.value as ImportUiState.Done).result.batchId)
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
        var readCalls = 0
        vm.importReader = { uri, publish ->
            readCalls++
            if (readCalls == 1) {
                firstGate.await()
                publish(99, 100)
                (uri.lastPathSegment ?: "x.csv") to preview(total = 1, valid = 1)
            } else {
                (uri.lastPathSegment ?: "x.csv") to preview(total = 2, valid = 2)
            }
        }

        vm.onFilePicked(Uri.parse("content://test/first.csv"))
        runCurrent() // first reader reaches the gate and registers as active job
        vm.reset()
        vm.onFilePicked(Uri.parse("content://test/second.csv"))
        advanceUntilIdle()
        val ready = vm.state.value as ImportUiState.PreviewReady
        assertEquals("second.csv", ready.fileName)

        firstGate.complete(Unit)
        advanceUntilIdle()
        val readyAfter = vm.state.value as ImportUiState.PreviewReady
        assertEquals("second.csv", readyAfter.fileName)
    }

    @Test
    fun `cancellation during analysis does not publish error and allows new selection`() = runTest(dispatcher) {
        val vm = newVm()
        val gate = CompletableDeferred<Unit>()
        vm.importReader = { _, _ ->
            gate.await()
            "never.csv" to preview(total = 1, valid = 1)
        }

        vm.onFilePicked(Uri.parse("content://test/first.csv"))
        runCurrent()
        assertTrue(vm.state.value is ImportUiState.Analyzing)

        vm.reset() // cancels active job and invalidates operation
        assertTrue(vm.state.value is ImportUiState.Idle)

        gate.complete(Unit)
        advanceUntilIdle()
        assertTrue("cancellation must not surface as error", vm.state.value is ImportUiState.Idle)

        vm.importReader = { uri, _ -> (uri.lastPathSegment ?: "x.csv") to preview(total = 2, valid = 2) }
        vm.onFilePicked(Uri.parse("content://test/after-cancel.csv"))
        advanceUntilIdle()
        val ready = vm.state.value as ImportUiState.PreviewReady
        assertEquals("after-cancel.csv", ready.fileName)
    }

    @Test
    fun `viewmodel clear during analysis cancels work without error`() = runTest(dispatcher) {
        val vm = newVm()
        val gate = CompletableDeferred<Unit>()
        var reached = false
        vm.importReader = { _, _ ->
            reached = true
            gate.await()
            "never.csv" to preview(total = 1, valid = 1)
        }

        vm.onFilePicked(Uri.parse("content://test/file.csv"))
        runCurrent()
        assertTrue(reached)
        assertTrue(vm.state.value is ImportUiState.Analyzing)

        // Simulate ViewModel destruction via the public ViewModel clearing hook.
        vm.clearForTest()

        gate.complete(Unit)
        advanceUntilIdle()
        // No error or preview state is published after clear; the operation is invalidated.
        assertTrue(vm.state.value !is ImportUiState.Error)
        assertTrue(vm.state.value !is ImportUiState.PreviewReady)
    }

    @Test
    fun `stale completion after cancellation cannot overwrite reset state`() = runTest(dispatcher) {
        val vm = newVm()
        val gate = CompletableDeferred<Unit>()
        vm.importReader = { uri, _ ->
            gate.await()
            (uri.lastPathSegment ?: "x.csv") to preview(total = 1, valid = 1)
        }

        vm.onFilePicked(Uri.parse("content://test/old.csv"))
        runCurrent()
        vm.reset()
        assertTrue(vm.state.value is ImportUiState.Idle)

        gate.complete(Unit) // would complete old op if not guarded
        advanceUntilIdle()
        assertTrue(vm.state.value is ImportUiState.Idle)
    }

    @Test
    fun `progress updates report known and unknown totals`() = runTest(dispatcher) {
        val vm = newVm()
        val gate = CompletableDeferred<Unit>()
        val seen = mutableListOf<ImportUiState>()
        vm.importReader = { uri, publish ->
            publish(0, 0) // unknown total
            seen += vm.state.value
            publish(5, 10) // known total
            seen += vm.state.value
            gate.await()
            (uri.lastPathSegment ?: "x.csv") to preview(total = 10, valid = 10)
        }

        vm.onFilePicked(Uri.parse("content://test/file.csv"))
        runCurrent()

        val unknown = seen.filterIsInstance<ImportUiState.Analyzing>().first { it.totalLines == 0 }
        assertEquals(0, unknown.loadedLines)
        assertEquals(0, unknown.totalLines)

        val known = seen.filterIsInstance<ImportUiState.Analyzing>().first { it.totalLines == 10 }
        assertEquals(5, known.loadedLines)
        assertEquals(10, known.totalLines)

        gate.complete(Unit)
        advanceUntilIdle()
        assertTrue(vm.state.value is ImportUiState.PreviewReady)
    }

    @Test
    fun `reset after error allows fresh selection`() = runTest(dispatcher) {
        val vm = newVm()
        var calls = 0
        vm.importReader = { uri, _ ->
            calls++
            if (calls == 1) error("boom")
            (uri.lastPathSegment ?: "x.csv") to preview(total = 1, valid = 1)
        }

        vm.onFilePicked(Uri.parse("content://test/bad.csv"))
        advanceUntilIdle()
        assertTrue(vm.state.value is ImportUiState.Error)

        vm.reset()
        assertTrue(vm.state.value is ImportUiState.Idle)

        vm.onFilePicked(Uri.parse("content://test/good.csv"))
        advanceUntilIdle()
        val ready = vm.state.value as ImportUiState.PreviewReady
        assertEquals("good.csv", ready.fileName)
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
            withinFileMatchGroups = emptyList(),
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
