package com.moneymanager.app

import android.app.Application
import android.util.Log
import com.moneymanager.app.BuildConfig
import com.moneymanager.app.data.repository.BillRecurrenceWorker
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

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        setupTimber()
        val prefs = getSharedPreferences("moneymanager_updates", MODE_PRIVATE)
        UpdateScheduler.setEnabled(this, prefs.getBoolean("auto_update", false))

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
