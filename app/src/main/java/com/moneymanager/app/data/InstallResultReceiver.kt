package com.moneymanager.app.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import com.moneymanager.app.updater.data.UpdateCachePolicy

/**
 * Receives the status of a PackageInstaller session committed by [AppUpdateChecker].
 *
 * When a normal (non-privileged) app commits a session, Android does not show the
 * confirmation dialog by itself. It sends `STATUS_PENDING_USER_ACTION` with the
 * dialog intent in [Intent.EXTRA_INTENT]; this receiver must launch it. Without
 * this step the session stays pending and the user never sees the install prompt.
 *
 * A successful install clears the downloaded installer and any partial immediately. This is
 * best-effort because Android may replace and kill this process before the broadcast completes;
 * [UpdateCachePolicy.cleanupAfterUpdateIfNeeded] repeats the wipe once on the next launch.
 */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(
            PackageInstaller.EXTRA_STATUS,
            PackageInstaller.STATUS_FAILURE,
        )
        if (status == PackageInstaller.STATUS_SUCCESS) {
            val pending = goAsync()
            Thread {
                try {
                    UpdateCachePolicy.clear(context.applicationContext)
                } finally {
                    pending.finish()
                }
            }.apply { isDaemon = true }.start()
            return
        }
        if (status != PackageInstaller.STATUS_PENDING_USER_ACTION) return

        val confirm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_INTENT)
        } ?: return

        confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(confirm) }
    }
}
