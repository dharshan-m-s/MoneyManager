package com.moneymanager.app.updater.data

import android.content.Context
import android.content.SharedPreferences
import com.moneymanager.app.BuildConfig
import java.io.File

/**
 * Cache policy for downloaded update packages.
 *
 * Only `cacheDir/updates` is ever touched. Backups, receipts, the database and every user
 * document live outside that directory and are never enumerated here, so cleaning the update
 * cache can never delete them.
 */
object UpdateCachePolicy {
    const val CACHE_SUBDIR = "updates"

    private const val PREFS = "moneymanager_updates"
    private const val KEY_LAST_RUN_VERSION_CODE = "last_run_version_code"

    /**
     * The update cache directory, created on demand.
     *
     * `Context.getCacheDir()` is not guaranteed to exist: Android may evict it while the app is
     * in the background, and the user can wipe it from system settings. Recreating the directory
     * here means the app never opens with a cache path that throws on the next `outputStream()`.
     */
    fun directory(context: Context): File =
        File(context.cacheDir, CACHE_SUBDIR).apply {
            runCatching { if (!isDirectory) mkdirs() }
        }

    /** Safe directory listing: a missing or unreadable directory simply has no children. */
    private fun children(directory: File): List<File> =
        runCatching { if (directory.isDirectory) directory.listFiles()?.toList() else null }
            .getOrNull()
            .orEmpty()

    /** Full wipe of the update cache. Best-effort: a file that cannot be removed is retried later. */
    fun clear(directory: File) {
        children(directory).forEach(::deleteTree)
    }

    fun clear(context: Context) = clear(directory(context))

    /**
     * Keeps the APK and any in-flight partial for [versionName], and removes every other cached
     * artifact. Used before a download so an installer for an older version cannot linger.
     */
    fun pruneExceptVersion(directory: File, versionName: String) {
        val version = versionName.trim().removePrefix("v")
        if (version.isBlank()) return
        children(directory).forEach { file ->
            val belongsToTarget = file.name.contains("-$version-") ||
                file.name.contains("-v$version-")
            if (!belongsToTarget) deleteTree(file)
        }
    }

    /**
     * Drops every cached artifact except the installer that was just handed to Android. The
     * package installer owns its own copy by then, but the source APK is kept until the install
     * succeeds so the user can retry without downloading again.
     */
    fun deleteOldVersions(directory: File, keepFile: File) {
        val keepPath = keepFile.absolutePath
        children(directory).forEach { file ->
            if (file.absolutePath != keepPath) deleteTree(file)
        }
    }

    /**
     * Clears update artifacts once after the installed app version changes.
     *
     * This is the post-update hook: the first launch of a new version removes the installer and
     * any leftover partial. It is deliberately scoped to a version change, not to every process
     * start, so a normal launch never deletes a download or trips install-time scanners.
     */
    fun cleanupAfterUpdateIfNeeded(
        context: Context,
        currentVersionCode: Long = BuildConfig.VERSION_CODE.toLong(),
        prefs: SharedPreferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE),
    ): Boolean {
        if (currentVersionCode <= 0L) return false
        val lastVersionCode = prefs.getLong(KEY_LAST_RUN_VERSION_CODE, 0L)
        if (lastVersionCode == currentVersionCode) return false
        clear(context)
        prefs.edit().putLong(KEY_LAST_RUN_VERSION_CODE, currentVersionCode).apply()
        return true
    }

    private fun deleteTree(file: File) {
        runCatching {
            if (file.isDirectory) file.deleteRecursively() else file.delete()
        }
    }
}
