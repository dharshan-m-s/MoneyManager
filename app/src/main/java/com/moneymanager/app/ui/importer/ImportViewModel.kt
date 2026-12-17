package com.moneymanager.app.ui.importer

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneymanager.app.data.repository.ImportCommitResult
import com.moneymanager.app.data.repository.ImportRepository
import com.moneymanager.app.importer.csv.ImportPreview
import com.moneymanager.app.importer.csv.ImportPreviewBuilder
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import javax.inject.Inject

sealed class ImportUiState {
    data object Idle : ImportUiState()
    data class Analyzing(val loadedLines: Int = 0, val totalLines: Int = 0) : ImportUiState()
    data class PreviewReady(val preview: ImportPreview, val fileName: String) : ImportUiState()
    data class Committing(val processed: Int = 0, val total: Int = 0, val imported: Int = 0, val duplicates: Int = 0) : ImportUiState()
    data class Done(val result: ImportCommitResult) : ImportUiState()
    data class Error(val message: String) : ImportUiState()
}

/**
 * Drives the importer UX flow from spec section 15:
 *   Select CSV -> Analyze file -> Validate columns -> Show preview -> Detect accounts ->
 *   Detect categories -> Detect transaction types -> Detect duplicates -> Import
 * Analysis (ImportPreviewBuilder) and commit (ImportRepository) are the same split as the
 * data layer - this ViewModel only sequences UI state around them.
 */
@HiltViewModel
class ImportViewModel @Inject internal constructor(
    @ApplicationContext private val context: Context,
    private val importRepository: ImportRepository?
) : ViewModel() {

    private val _state = MutableStateFlow<ImportUiState>(ImportUiState.Idle)
    val state: StateFlow<ImportUiState> = _state

    // Operation ownership: only the active operation may publish state updates.
    private var operationId = 0L
    private val stateLock = Any()
    private var activeJob: Job? = null

    // Overridable for tests to keep execution deterministic.
    internal var ioDispatcher = Dispatchers.IO
    internal var importReader: (suspend (Uri, (Int, Int) -> Unit) -> Pair<String, ImportPreview>)? = null
    internal var importCommitter: (suspend (ImportPreview, String, (Int, Int, Int, Int) -> Unit) -> ImportCommitResult)? = null

    fun onFilePicked(uri: Uri) {
        val opId = synchronized(stateLock) {
            val current = _state.value
            if (current is ImportUiState.Analyzing || current is ImportUiState.Committing) return
            val next = ++operationId
            // Reserve synchronously before async work so rapid callbacks cannot start two analyses.
            _state.value = ImportUiState.Analyzing(0, 0)
            next
        }
        // Register before the coroutine can run so reset/clear between reservation and start
        // still cancels this exact operation instead of losing track of it.
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            val currentJob = coroutineContext[Job]
            try {
                val result = withContext(ioDispatcher) {
                    val reader = importReader
                    if (reader != null) {
                        reader(uri) { loaded, total -> publishAnalyzing(opId, loaded, total) }
                    } else {
                        val fileName = queryDisplayName(uri) ?: DEFAULT_FILE_NAME
                        val stream = context.contentResolver.openInputStream(uri)
                            ?: throw IllegalStateException("Could not open the selected file")
                        val bytes = stream.use { readBounded(it, MAX_IMPORT_BYTES) }
                            ?: throw IllegalStateException("CSV file is too large (maximum 25 MB)")
                        val totalLines = bytes.count { byte -> byte == 10.toByte() }
                        publishAnalyzing(opId, 0, totalLines)
                        val preview = java.io.ByteArrayInputStream(bytes).use { input ->
                            ImportPreviewBuilder.build(input) { loaded ->
                                publishAnalyzing(
                                    opId,
                                    (loaded - 1).coerceAtLeast(0),
                                    (totalLines - 1).coerceAtLeast(0)
                                )
                            }
                        }
                        fileName to preview
                    }
                }
                publishIfCurrent(opId) { ImportUiState.PreviewReady(result.second, result.first) }
            } catch (ce: CancellationException) {
                // Cancellation is expected for reset/cleared VM; never surface as import error.
                throw ce
            } catch (e: Exception) {
                publishIfCurrent(opId) { ImportUiState.Error(e.message ?: "Could not read the selected file") }
            } finally {
                clearActiveJobIfCurrent(currentJob)
            }
        }
        if (registerActiveJob(opId, job)) job.start() else job.cancel()
    }

    private fun publishAnalyzing(opId: Long, loadedLines: Int, totalLines: Int) {
        publishIfCurrent(opId) { ImportUiState.Analyzing(loadedLines = loadedLines, totalLines = totalLines) }
    }

    private fun publishIfCurrent(opId: Long, state: () -> ImportUiState) {
        synchronized(stateLock) {
            if (operationId != opId) return
            _state.value = state()
        }
    }

    fun confirmImport() {
        val (opId, preview, fileName) = synchronized(stateLock) {
            val current = _state.value
            if (current !is ImportUiState.PreviewReady) return
            val next = ++operationId
            _state.value = ImportUiState.Committing(0, current.preview.semanticallyValidRows, 0, 0)
            Triple(next, current.preview, current.fileName)
        }
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            val currentJob = coroutineContext[Job]
            try {
                val committer = importCommitter
                val result = if (committer != null) {
                    committer(preview, fileName) { processed, total, imported, duplicates ->
                        publishIfCurrent(opId) { ImportUiState.Committing(processed, total, imported, duplicates) }
                    }
                } else {
                    requireNotNull(importRepository) { "ImportRepository is required for commit" }.commit(preview, fileName) { processed, total, imported, duplicates ->
                        publishIfCurrent(opId) { ImportUiState.Committing(processed, total, imported, duplicates) }
                    }
                }
                publishIfCurrent(opId) { ImportUiState.Done(result) }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                publishIfCurrent(opId) { ImportUiState.Error(e.message ?: "Import failed") }
            } finally {
                clearActiveJobIfCurrent(currentJob)
            }
        }
        if (registerActiveJob(opId, job)) job.start() else job.cancel()
    }

    fun reset() {
        val jobToCancel = synchronized(stateLock) {
            ++operationId // invalidate in-flight callbacks
            _state.value = ImportUiState.Idle
            activeJob.also { activeJob = null }
        }
        jobToCancel?.cancel()
    }

    override fun onCleared() {
        val jobToCancel = synchronized(stateLock) {
            ++operationId // invalidate in-flight callbacks
            _state.value = ImportUiState.Idle
            activeJob.also { activeJob = null }
        }
        jobToCancel?.cancel()
        super.onCleared()
    }

    internal fun clearForTest() = onCleared()

    private fun registerActiveJob(opId: Long, job: Job): Boolean = synchronized(stateLock) {
        if (operationId != opId) return@synchronized false
        activeJob = job
        true
    }

    private fun clearActiveJobIfCurrent(job: Job?) {
        synchronized(stateLock) {
            if (job != null && activeJob === job) activeJob = null
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) cursor.getString(nameIndex) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    /** Returns null when the file is larger than [maxBytes], so a huge CSV cannot exhaust memory. */
    private fun readBounded(input: InputStream, maxBytes: Int): ByteArray? {
        val buffer = ByteArray(maxBytes + 1)
        var total = 0
        while (total < buffer.size) {
            val read = input.read(buffer, total, buffer.size - total)
            if (read == -1) break
            total += read
        }
        if (total > maxBytes) return null
        return buffer.copyOf(total)
    }

    private companion object {
        const val MAX_IMPORT_BYTES = 25 * 1024 * 1024
        const val DEFAULT_FILE_NAME = "moneyview-consolidated-statement.csv"
    }
}
