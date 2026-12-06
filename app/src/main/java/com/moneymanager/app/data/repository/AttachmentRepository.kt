package com.moneymanager.app.data.repository

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.moneymanager.app.data.local.dao.TransactionAttachmentDao
import com.moneymanager.app.data.local.entity.TransactionAttachmentEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * A bill picked or captured before its transaction exists. The file already lives in private
 * storage; only the database row waits until the transaction is created.
 */
data class PendingAttachment(
    val relativePath: String,
    val mimeType: String?,
    val displayName: String?,
    val sizeBytes: Long
)

/**
 * Owns receipt/bill attachments: copies the user's picked or captured image into the app's
 * private storage (so it survives the source being deleted and app restarts) and records one
 * row per attachment against the transaction id. The image bytes are not part of a database
 * backup; the backup/restore UI warns about this explicitly.
 */
@Singleton
class AttachmentRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val attachmentDao: TransactionAttachmentDao
) {
    private val receiptsDir: File
        get() = File(context.filesDir, RECEIPTS_DIR).apply { if (!exists()) mkdirs() }

    fun observeForTransaction(transactionId: Long): Flow<List<TransactionAttachmentEntity>> =
        attachmentDao.observeForTransaction(transactionId)

    suspend fun findByTransaction(transactionId: Long): List<TransactionAttachmentEntity> =
        attachmentDao.findByTransaction(transactionId)

    /**
     * Resolves an attachment to a direct child of `files/receipts`. The stored relative path comes
     * from a database that can be restored from a user-selected backup, so only its file name is
     * trusted; `..`, absolute paths and symlinks that escape the directory are never followed.
     */
    fun absoluteFile(attachment: TransactionAttachmentEntity): File =
        resolveReceipt(attachment.relativePath, "invalid_${attachment.id}")

    /** Resolves a staged file to the same safe directory as a persisted attachment. */
    fun absoluteFile(pending: PendingAttachment): File =
        resolveReceipt(pending.relativePath, "invalid_pending")

    private fun resolveReceipt(relativePath: String, fallbackName: String): File {
        val receipts = receiptsDir.canonicalFile
        val fileName = File(relativePath).name
        val candidate = File(receipts, fileName.ifBlank { fallbackName }).canonicalFile
        if (candidate.parentFile?.canonicalPath != receipts.canonicalPath) {
            return File(receipts, fallbackName)
        }
        return candidate
    }

    /** Shareable content URI for viewing/opening an attachment. */
    fun contentUri(attachment: TransactionAttachmentEntity): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", absoluteFile(attachment))

    fun contentUri(pending: PendingAttachment): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", absoluteFile(pending))

    /**
     * Destination URI for the camera. Returned pre-created so the capture result lands in the
     * app's own storage without needing WRITE_EXTERNAL_STORAGE or CAMERA permissions.
     */
    fun newCaptureTarget(): Uri {
        val pending = File(receiptsDir, "capture_${UUID.randomUUID()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pending)
    }

    /** Copies [source] into private storage and links it to [transactionId]. */
    suspend fun attach(transactionId: Long, source: Uri, displayName: String? = null): Long =
        withContext(Dispatchers.IO) {
            val mime = context.contentResolver.getType(source)
            val target = copyToReceipts(source, mime)
            insert(transactionId, target, mime ?: "image/jpeg", displayName)
        }

    /**
     * Records an attachment for a file already written into the receipts directory (the camera
     * capture path). Files of zero length are treated as a cancelled capture and cleaned up.
     */
    suspend fun attachCaptured(transactionId: Long, capturedUri: Uri, displayName: String? = null): Long? =
        withContext(Dispatchers.IO) {
            val file = resolveCapturedFile(capturedUri) ?: return@withContext null
            if (!file.exists() || file.length() == 0L) {
                file.delete()
                return@withContext null
            }
            insert(transactionId, file, context.contentResolver.getType(capturedUri) ?: "image/jpeg", displayName)
        }

    /**
     * Copies a picked image/video into private storage before its transaction has been saved.
     * The returned descriptor can be previewed immediately and committed once the transaction id
     * exists; it is never inserted against a fake/zero id.
     */
    suspend fun stage(source: Uri, displayName: String? = null): PendingAttachment =
        withContext(Dispatchers.IO) {
            val mime = context.contentResolver.getType(source)
            val target = copyToReceipts(source, mime)
            pending(target, mime ?: "image/jpeg", displayName)
        }

    /** Stages a file already written by the camera launcher into private storage. */
    suspend fun stageCaptured(capturedUri: Uri, displayName: String? = null): PendingAttachment? =
        withContext(Dispatchers.IO) {
            val file = resolveCapturedFile(capturedUri) ?: return@withContext null
            if (!file.exists() || file.length() == 0L) {
                file.delete()
                return@withContext null
            }
            pending(file, context.contentResolver.getType(capturedUri) ?: "image/jpeg", displayName)
        }

    /**
     * The camera returns our own FileProvider `content://…` URI, not a `file://` path, so
     * [Uri.getPath] must never be treated as a filesystem path. The capture target is always a
     * direct child of the receipts directory; only its file name is used.
     */
    private fun resolveCapturedFile(capturedUri: Uri): File? {
        if (capturedUri.scheme == "file") return capturedUri.path?.let(::File)
        val name = capturedUri.lastPathSegment
            ?.substringAfterLast('/')
            ?.takeIf { it.isNotBlank() }
            ?: return null
        val receipts = receiptsDir.canonicalFile
        val candidate = File(receipts, File(name).name).canonicalFile
        return if (candidate.parentFile?.canonicalPath == receipts.canonicalPath) candidate else null
    }

    /** Links every staged bill to the newly created transaction. */
    suspend fun commit(transactionId: Long, pending: List<PendingAttachment>) = withContext(Dispatchers.IO) {
        pending.forEach { staged ->
            val file = absoluteFile(staged)
            if (file.exists() && file.length() > 0L) {
                insert(transactionId, file, staged.mimeType, staged.displayName)
            }
        }
    }

    /** Removes a staged file that will never be committed. */
    suspend fun discard(pending: PendingAttachment) = withContext(Dispatchers.IO) {
        absoluteFile(pending).delete()
        Unit
    }

    private fun copyToReceipts(source: Uri, mime: String?): File {
        val extension = when {
            mime?.startsWith("video/") == true && mime.contains("webm") -> "webm"
            mime?.startsWith("video/") == true && mime.contains("3gpp") -> "3gp"
            mime?.startsWith("video/") == true && mime.contains("quicktime") -> "mov"
            mime?.startsWith("video/") == true -> "mp4"
            mime?.contains("png") == true -> "png"
            mime?.contains("webp") == true -> "webp"
            mime?.contains("pdf") == true -> "pdf"
            else -> "jpg"
        }
        val target = File(receiptsDir, "${UUID.randomUUID()}.$extension")
        context.contentResolver.openInputStream(source).use { input ->
            requireNotNull(input) { "Unable to read the selected file" }
            target.outputStream().use { output -> input.copyTo(output) }
        }
        return target
    }

    private fun pending(file: File, mime: String?, displayName: String?) = PendingAttachment(
        relativePath = "$RECEIPTS_DIR/${file.name}",
        mimeType = mime,
        displayName = displayName ?: file.name,
        sizeBytes = file.length()
    )

    private suspend fun insert(transactionId: Long, file: File, mime: String?, displayName: String?): Long {
        val relative = "$RECEIPTS_DIR/${file.name}"
        return attachmentDao.insert(
            TransactionAttachmentEntity(
                transactionId = transactionId,
                relativePath = relative,
                mimeType = mime,
                displayName = displayName ?: file.name,
                sizeBytes = file.length(),
                createdAtEpochMillis = System.currentTimeMillis()
            )
        )
    }

    /** Removes one attachment and its backing file. */
    suspend fun delete(attachmentId: Long) = withContext(Dispatchers.IO) {
        val attachment = attachmentDao.findById(attachmentId) ?: return@withContext
        attachmentDao.deleteById(attachmentId)
        absoluteFile(attachment).delete()
    }

    /** Removes every attachment file belonging to a transaction that is being deleted. */
    suspend fun deleteFilesFor(transactionId: Long) = withContext(Dispatchers.IO) {
        attachmentDao.findByTransaction(transactionId).forEach { absoluteFile(it).delete() }
    }

    /** Best-effort cleanup of orphaned receipt files (e.g. an aborted capture). */
    suspend fun pruneOrphanFiles() = withContext(Dispatchers.IO) {
        val known = attachmentDao.allRelativePaths().toSet()
        receiptsDir.listFiles()?.forEach { file ->
            val relative = "$RECEIPTS_DIR/${file.name}"
            if (relative !in known && System.currentTimeMillis() - file.lastModified() > ORPHAN_GRACE_MS) {
                file.delete()
            }
        }
    }

    companion object {
        const val RECEIPTS_DIR = "receipts"
        private const val ORPHAN_GRACE_MS = 60L * 60L * 1000L
    }
}
