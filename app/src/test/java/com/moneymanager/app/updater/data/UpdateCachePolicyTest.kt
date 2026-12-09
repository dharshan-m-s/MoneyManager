package com.moneymanager.app.updater.data

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * The update cache must never keep an old installer or an abandoned partial, and post-update
 * cleanup must run exactly once when the installed version changes.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class UpdateCachePolicyTest {

    private lateinit var context: Application
    private lateinit var dir: File
    private lateinit var prefs: SharedPreferences

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        dir = UpdateCachePolicy.directory(context)
        UpdateCachePolicy.clear(dir)
        dir.mkdirs()
        prefs = context.getSharedPreferences("moneymanager_updates", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
    }

    @After
    fun tearDown() {
        UpdateCachePolicy.clear(dir)
        prefs.edit().clear().commit()
    }

    private fun file(name: String): File = File(dir, name).apply {
        parentFile?.mkdirs()
        writeText("x")
    }

    @Test
    fun pruningKeepsOnlyTheTargetVersionAndItsInFlightPartial() {
        val target = file("moneymanager-2.4.0-abc.apk")
        val targetPart = file("moneymanager-2.4.0-def.apk.part")
        val legacyTargetName = file("MoneyManager-v2.4.0-release.apk")
        val oldApk = file("moneymanager-2.3.0-old.apk")
        val stalePart = file("moneymanager-2.3.0-old.apk.part")

        UpdateCachePolicy.pruneExceptVersion(dir, "2.4.0")

        assertTrue("target APK must be kept", target.exists())
        assertTrue("in-flight partial for the target must be kept", targetPart.exists())
        assertTrue("legacy target filename must be kept", legacyTargetName.exists())
        assertFalse("older installer must be removed", oldApk.exists())
        assertFalse("abandoned partial for an older version must be removed", stalePart.exists())
    }

    @Test
    fun deleteOldVersionsKeepsOnlyTheInstallerHandedToTheSystem() {
        val installer = file("moneymanager-2.4.0-abc.apk")
        val oldApk = file("moneymanager-2.3.0-old.apk")
        val partial = file("moneymanager-2.4.0-def.apk.part")
        val nested = file("nested/leftover.apk")

        UpdateCachePolicy.deleteOldVersions(dir, installer)

        assertTrue(installer.exists())
        assertFalse(oldApk.exists())
        assertFalse(partial.exists())
        assertFalse(nested.exists())
    }

    @Test
    fun clearRemovesEverythingInsideTheUpdateDirectory() {
        val apk = file("moneymanager-2.4.0-abc.apk")
        val partial = file("moneymanager-2.4.0-def.apk.part")
        val nested = file("nested/leftover.apk")

        UpdateCachePolicy.clear(dir)

        assertFalse(apk.exists())
        assertFalse(partial.exists())
        assertFalse(nested.exists())
        assertTrue("the cache directory itself stays available", dir.isDirectory)
    }

    @Test
    fun operationsSurviveAMissingCacheDirectory() {
        // Simulates Android evicting the cache, or the user wiping it from system settings.
        dir.deleteRecursively()
        assertFalse(dir.exists())

        // Every entry point must tolerate the directory being gone instead of throwing.
        UpdateCachePolicy.clear(dir)
        UpdateCachePolicy.pruneExceptVersion(dir, "2.4.0")
        UpdateCachePolicy.deleteOldVersions(dir, File(dir, "moneymanager-2.4.0-abc.apk"))

        val recreated = UpdateCachePolicy.directory(context)
        assertTrue("the cache directory must be recreated on demand", recreated.isDirectory)
    }

    @Test
    fun postUpdateCleanupSurvivesACacheWipe() {
        context.cacheDir.deleteRecursively()
        prefs.edit().remove("last_run_version_code").commit()

        assertTrue(UpdateCachePolicy.cleanupAfterUpdateIfNeeded(context, 1_002_004L, prefs))
        assertTrue("cleanup must leave a usable cache directory behind", dir.isDirectory)
    }

    @Test
    fun postUpdateCleanupRunsOnceForEachNewVersionCode() {
        val firstInstaller = file("moneymanager-2.4.0-first.apk")

        assertTrue(UpdateCachePolicy.cleanupAfterUpdateIfNeeded(context, 1_002_004L, prefs))
        assertFalse(firstInstaller.exists())

        val currentDownload = file("moneymanager-2.4.1-current.apk")
        assertFalse("the same version must not clean again", UpdateCachePolicy.cleanupAfterUpdateIfNeeded(context, 1_002_004L, prefs))
        assertTrue("a normal launch must keep the current download", currentDownload.exists())

        assertTrue("a newer version must clean the old installer", UpdateCachePolicy.cleanupAfterUpdateIfNeeded(context, 1_002_005L, prefs))
        assertFalse(currentDownload.exists())
    }
}
