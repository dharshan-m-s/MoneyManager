package com.moneymanager.app

import android.app.Application
import android.util.Log
import com.moneymanager.app.BuildConfig
import com.moneymanager.app.data.repository.BillRecurrenceWorker
import com.moneymanager.app.startup.StartupMaintenance
import com.moneymanager.app.updater.data.UpdateCachePolicy
import com.moneymanager.app.updater.data.UpdateWorker
import com.moneymanager.app.updater.domain.UpdateScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltAndroidApp
class MoneyManagerApp : Application() {

    @Inject lateinit var startupMaintenance: StartupMaintenance

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        setupTimber()
        val prefs = getSharedPreferences("moneymanager_updates", MODE_PRIVATE)
        UpdateScheduler.setEnabled(this, prefs.getBoolean("auto_update", false))

        // Safety net for process restarts: catch up any bill occurrences that entered their
        // lead window while the app/worker was not running, then keep a periodic worker for
        // when the app is closed. WorkManager timing is best-effort; foreground reconciliation
        // in MainActivity covers delayed executions.
        //
        // Update cleanup runs only when the installed version code changes. Never delete the
        // update cache on an ordinary launch: that v1.1.9 behaviour tripped Play Protect, so the
        // update screen and install receiver handle the normal paths and this hook covers the
        // first launch after an update.
        appScope.launch {
            runCatching {
                if (UpdateCachePolicy.cleanupAfterUpdateIfNeeded(this@MoneyManagerApp)) {
                    prefs.edit().remove(UpdateWorker.PENDING_UPDATE_KEY).apply()
                }
            }.onFailure { Timber.w(it, "Post-update cache cleanup failed") }
            // Repair (when the accounting version changed), reconcile bill occurrences and
            // refresh card statements in one serialized pass. MainActivity runs the same pass
            // on foreground entry; the shared lock prevents the two from racing.
            runCatching { startupMaintenance.run() }
                .onFailure { Timber.e(it, "Startup maintenance failed") }
        }
        BillRecurrenceWorker.schedule(this)
    }

    private fun setupTimber() {
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        } else {
            // In release builds, plant a tree that only logs errors and warnings
            // to avoid leaking sensitive information in logs.
            Timber.plant(ReleaseTree())
        }
    }

    /**
     * Minimal tree for release builds — only logs warnings and errors, never verbose/debug.
     * Production should replace this with a crash reporting tree (Firebase Crashlytics, Sentry, etc.).
     */
    private class ReleaseTree : Timber.Tree() {
        override fun isLoggable(tag: String?, priority: Int): Boolean {
            return priority >= Log.WARN
        }

        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            if (priority < Log.WARN) return

            // Release builds intentionally avoid verbose logging and third-party telemetry.
            if (priority >= Log.ERROR) {
                Log.e(tag, message, t)
            } else {
                Log.w(tag, message)
            }
        }
    }
}
