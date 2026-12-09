package com.moneymanager.app.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.moneymanager.app.BuildConfig
import com.moneymanager.app.updater.data.ChecksumParser
import com.moneymanager.app.updater.data.UpdateCachePolicy
import com.moneymanager.app.updater.data.UpdateUrlPolicy
import com.moneymanager.app.updater.model.ReleaseUpdate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.Executors

/**
 * BitChord-style in-app updater: the release check and notes come from the app's normal
 * [com.moneymanager.app.updater.data.UpdateRepository], and this object handles the actual
 * APK download and hand-off to Android's package installer.
 *
 * Security pass: an APK is never installed until it has passed all three checks below.
 *  1. SHA-256 matches the digest published with the GitHub release.
 *  2. Package name is this app's package and the version is not older than the release.
 *  3. The APK is signed by the official MoneyManager release certificate.
 */
object AppUpdateChecker {

    data class UpdateInfo(
        val version: String,
        val versionCode: Long,
        val apkUrl: String,
        val apkName: String,
        /** Normalized as `sha256:<lowercase hex>`, or null when GitHub published no digest. */
        val expectedSha256: String?,
        val releaseUrl: String? = null,
        val notes: String? = null,
    )

    /** Explicit action for the install-status receiver declared in the manifest. */
    const val INSTALL_STATUS_ACTION = "${BuildConfig.APPLICATION_ID}.INSTALL_STATUS"

    /**
     * Streaming an APK into a PackageInstaller session is disk I/O, so it runs off the main
     * thread. A single thread is enough because only one update can be installed at a time.
     */
    private val installerExecutor = Executors.newSingleThreadExecutor()

    /** SHA-256 of the production signing certificate; a downloaded APK must match this exactly. */
    private const val OFFICIAL_SIGNER_SHA256 =
        "d205e23d648bf790d081f4f9df9653392b3dd1b22d4a84a9810533224930a0db"

    private val _available = MutableStateFlow<UpdateInfo?>(null)
    val available = _available.asStateFlow()

    /** Where this update's APK download currently stands, for the dialog's progress row. */
    sealed interface DownloadState {
        data object Idle : DownloadState
        data class Downloading(val fraction: Float) : DownloadState
        data class Ready(val file: File) : DownloadState
        data class Failed(val message: String) : DownloadState
    }

    private val _download = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val download = _download.asStateFlow()

    /** Set from the UI thread when the user cancels; polled between network reads. */
    @Volatile
    private var downloadCancelled = false

    /** The in-flight OkHttp call, so cancellation interrupts a blocked read instead of just flagging it. */
    @Volatile
    private var activeCall: Call? = null

    /**
     * Called after the repository has selected and verified a release candidate. Keeping this
     * separate from the network fetch means the download path cannot be pointed at an arbitrary
     * URL by the UI, and it reuses the checksum already resolved by [UpdateRepository].
     */
    fun prepare(update: ReleaseUpdate) {
        _available.value = UpdateInfo(
            version = update.versionName,
            versionCode = update.versionCode,
            apkUrl = update.apkUrl,
            apkName = update.apkName,
            expectedSha256 = ChecksumParser.normalizeDigest(update.expectedSha256),
            releaseUrl = null,
            notes = update.releaseNotes,
        )
    }

    /** Forgets the prepared update so a stale candidate cannot be downloaded later. */
    fun clearPrepared() {
        _available.value = null
    }

    /**
     * Wipes any APK left over from a previous update attempt. Call this only from the
     * update screen (or immediately before a new download), never from Application.onCreate
     * or another process-start path: automatic APK deletion at startup is what made the
     * v1.1.9 build get flagged by Play Protect.
     */
    suspend fun clearCache(context: Context) = withContext(Dispatchers.IO) {
        UpdateCachePolicy.clear(context)
    }

    /**
     * Streams the prepared release's APK into a `.part` file while hashing the bytes. The file is
     * atomically renamed to its final name only after checksum, archive, package, version and
     * signature checks pass, so a tampered or partial download can never reach the installer.
     */
    suspend fun downloadApk(context: Context): Unit = withContext(Dispatchers.IO) {
        val info = _available.value
        if (info == null) {
            _download.value = DownloadState.Failed("No update was selected. Check for updates again.")
            return@withContext
        }
        val expectedSha256 = info.expectedSha256
        if (expectedSha256 == null) {
            _download.value = DownloadState.Failed(
                "This release has no published SHA-256 checksum. Use Open release page instead."
            )
            return@withContext
        }

        UpdateUrlPolicy.requireAllowedAssetUrl(info.apkUrl)
        downloadCancelled = false
        _download.value = DownloadState.Downloading(0f)

        var partFile: File? = null
        runCatching {
            val dir = UpdateCachePolicy.directory(context).apply { mkdirs() }
            // Keep this release's APK/partial (if any) but drop installers for other versions.
            UpdateCachePolicy.pruneExceptVersion(dir, info.version)
            val token = safeFileToken(info.version)
            val finalFile = File(dir, "moneymanager-$token-${UUID.randomUUID()}.apk")
            val downloadFile = File(dir, "${finalFile.name}.part")
            partFile = downloadFile
            val digest = MessageDigest.getInstance("SHA-256")

            val request = Request.Builder().url(info.apkUrl).build()
            val call = Http.client.newCall(request)
            activeCall = call
            call.execute().use { response ->
                if (!UpdateUrlPolicy.isAllowedAssetUrl(response.request.url.toString())) {
                    throw SecurityException("Redirect left the official GitHub asset hosts")
                }
                if (!response.isSuccessful) {
                    throw IllegalStateException("Download failed: HTTP ${response.code}")
                }
                val body = response.body
                val total = body.contentLength().takeIf { it > 0 }

                body.byteStream().use { input ->
                    downloadFile.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var readTotal = 0L
                        while (true) {
                            if (downloadCancelled) throw CancellationException("Download cancelled")
                            val read = input.read(buffer)
                            if (read == -1) break
                            digest.update(buffer, 0, read)
                            output.write(buffer, 0, read)
                            readTotal += read
                            total?.let {
                                _download.value =
                                    DownloadState.Downloading((readTotal.toFloat() / it).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
            }
            if (downloadCancelled) throw CancellationException("Download cancelled")

            // Reject HTML error pages and truncated files before doing any crypto or install work.
            val header = ByteArray(4)
            downloadFile.inputStream().use { input ->
                check(input.read(header) == header.size) { "Downloaded APK was empty" }
            }
            check(header.contentEquals(byteArrayOf(0x50, 0x4b, 0x03, 0x04))) {
                "Downloaded file is not a valid APK archive"
            }

            val actualSha256 = "sha256:${digest.digest().toHex()}"
            val expectedBytes = expectedSha256.removePrefix("sha256:").toByteArray(Charsets.UTF_8)
            val actualBytes = actualSha256.removePrefix("sha256:").toByteArray(Charsets.UTF_8)
            if (!MessageDigest.isEqual(expectedBytes, actualBytes)) {
                throw SecurityException("APK SHA-256 checksum did not match the published release")
            }

            verifyApk(context, downloadFile, info)?.let { problem -> throw SecurityException(problem) }

            check(downloadFile.renameTo(finalFile)) { "Could not finalize the downloaded APK" }
            // This is now the only installer in the cache; older attempts are unreachable.
            UpdateCachePolicy.deleteOldVersions(dir, finalFile)
            _download.value = DownloadState.Ready(finalFile)
        }.onFailure { error ->
            _download.value = if (downloadCancelled || error is CancellationException) {
                DownloadState.Idle
            } else {
                DownloadState.Failed(error.message ?: "Download failed")
            }
        }.also {
            activeCall = null
            partFile?.takeIf { it.exists() }?.delete()
        }
    }

    /** Stops an in-flight download immediately, including a blocked network read. */
    fun cancelDownload() {
        downloadCancelled = true
        activeCall?.cancel()
    }

    /** Back to square one after a failure, so the dialog offers Download again. */
    fun resetDownload() {
        cancelDownload()
        _download.value = DownloadState.Idle
    }

    /**
     * Re-checks a [DownloadState.Ready] file before the UI offers Install. The APK lives in the
     * OS cache, so Android (or the user clearing storage) can delete it while this process is
     * alive. Transitions to [DownloadState.Failed] instead of leaving a dead Install button.
     */
    fun validateReadyDownload() {
        val ready = _download.value as? DownloadState.Ready ?: return
        if (!ready.file.isFile || ready.file.length() <= 0L) {
            runCatching { ready.file.delete() }
            _download.value = DownloadState.Failed(
                "The downloaded update is no longer available. Download it again."
            )
        }
    }

    /**
     * Verifies the downloaded APK before it is handed to the system installer. This is also
     * called again in [installApk] in case the ready file was touched after the download.
     */
    private fun verifyApk(context: Context, file: File, info: UpdateInfo): String? {
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val packageInfo = context.packageManager.getPackageArchiveInfo(file.absolutePath, flags)
            ?: return "APK could not be read as a valid package"

        if (packageInfo.packageName != BuildConfig.APPLICATION_ID) {
            return "APK package name does not match Money Manager"
        }
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            packageInfo.versionCode.toLong()
        }
        if (versionCode != info.versionCode || versionCode <= BuildConfig.VERSION_CODE.toLong()) {
            return "APK version does not match the announced release"
        }

        val signerBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo.signingInfo?.apkContentsSigners?.map { it.toByteArray() }.orEmpty()
        } else {
            @Suppress("DEPRECATION")
            packageInfo.signatures?.map { it.toByteArray() }.orEmpty()
        }
        if (signerBytes.size != 1) {
            return "APK must have exactly one official signing certificate"
        }
        val signerSha256 = "sha256:${signerBytes.single().sha256Hex()}"
        if (!signerSha256.equals("sha256:$OFFICIAL_SIGNER_SHA256", ignoreCase = true)) {
            return "APK is not signed by the official Money Manager release certificate"
        }
        return null
    }

    /**
     * Hands a verified APK to the system installer.
     *
     * The APK is streamed into a PackageInstaller session that names this same
     * package, matching the self-update flow used by NexaDrive. Android's own
     * confirmation dialog is launched by [InstallResultReceiver] when the session
     * is committed. Sideloaded apps still need the user's "install unknown apps"
     * blessing first, so without it the user is sent to that switch and taps
     * Install again afterwards.
     */
    @Suppress("DEPRECATION")
    fun installApk(context: Context, file: File): Boolean {
        val info = _available.value
        if (info == null) {
            _download.value = DownloadState.Failed("No update was selected. Check for updates again.")
            return false
        }
        val expectedSha256 = info.expectedSha256
        // The ready file lives in the OS cache, which Android or the user may wipe while the
        // app sits in the background. Never let a missing file throw from the tap handler:
        // fail closed and let the dialog offer a fresh download instead.
        if (!file.isFile || file.length() <= 0L) {
            runCatching { file.delete() }
            _download.value = DownloadState.Failed(
                "The downloaded update is no longer available. Download it again."
            )
            return false
        }
        val actualSha256 = runCatching { file.sha256Hex() }.getOrNull()
        if (expectedSha256 == null || actualSha256 == null ||
            !MessageDigest.isEqual(
                expectedSha256.removePrefix("sha256:").toByteArray(Charsets.UTF_8),
                actualSha256.removePrefix("sha256:").toByteArray(Charsets.UTF_8),
            )
        ) {
            runCatching { file.delete() }
            _download.value = if (actualSha256 == null) {
                DownloadState.Failed("The downloaded update could not be read. Download it again.")
            } else {
                DownloadState.Failed("Update verification failed: checksum changed")
            }
            return false
        }
        verifyApk(context, file, info)?.let { problem ->
            file.delete()
            _download.value = DownloadState.Failed("Update verification failed: $problem")
            return false
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val opened = runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                        .setData(Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }.isSuccess
            // Verification passed; the user just needs to grant the install permission first.
            return opened
        }
        // NexaDrive-style hand-off: stage the verified APK in a PackageInstaller session that
        // explicitly names this package, then let the system show its confirmation dialog via
        // InstallResultReceiver. No FileProvider URI is exposed for the APK itself.
        installerExecutor.execute {
            val staged = stageAndCommit(context.applicationContext, file)
            if (staged) {
                // The session owns the package now; keep only its source until install succeeds.
                UpdateCachePolicy.deleteOldVersions(UpdateCachePolicy.directory(context), file)
            } else {
                Handler(Looper.getMainLooper()).post {
                    _download.value =
                        DownloadState.Failed("Android could not stage the package installer")
                }
            }
        }
        return true
    }

    private fun stageAndCommit(context: Context, file: File): Boolean {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        // Declares the target package so Android treats this as a self-update rather than
        // one app trying to install an unrelated package.
        params.setAppPackageName(context.packageName)

        val sessionId = try {
            installer.createSession(params)
        } catch (_: SecurityException) {
            return false
        } catch (_: IllegalStateException) {
            return false
        }

        val statusIntent = Intent(context, InstallResultReceiver::class.java)
            .setAction(INSTALL_STATUS_ACTION)
        val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val statusReceiver = PendingIntent.getBroadcast(
            context,
            sessionId,
            statusIntent,
            pendingIntentFlags,
        )

        val session = try {
            installer.openSession(sessionId)
        } catch (_: Exception) {
            runCatching { installer.abandonSession(sessionId) }
            return false
        }

        try {
            FileInputStream(file).use { input ->
                session.openWrite("moneymanager-update", 0, file.length()).use { output ->
                    input.copyTo(output, 64 * 1024)
                    session.fsync(output)
                }
            }
            session.commit(statusReceiver.intentSender)
            return true
        } catch (_: Exception) {
            runCatching { session.abandon() }
            return false
        } finally {
            runCatching { session.close() }
        }
    }

    /** Version strings come from a parser, but a filename must never trust remote text verbatim. */
    private fun safeFileToken(raw: String): String =
        raw.filter { it.isDigit() || it == '.' || it == '-' || it == '_' }
            .take(40)
            .ifBlank { "update" }

    private fun File.sha256Hex(): String {
        val digest = MessageDigest.getInstance("SHA-256")
        inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().toHex()
    }

    private fun ByteArray.sha256Hex(): String =
        MessageDigest.getInstance("SHA-256").digest(this).toHex()

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
}
