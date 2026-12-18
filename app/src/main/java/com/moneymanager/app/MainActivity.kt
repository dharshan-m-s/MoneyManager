package com.moneymanager.app

import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.moneymanager.app.startup.StartupMaintenance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.moneymanager.app.ui.appearance.AppRoot
import com.moneymanager.app.ui.appearance.AppearancePreferences
import com.moneymanager.app.ui.appearance.MmAppearance
import com.moneymanager.app.ui.appearance.navigationBarColor
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** Shared so a database restore can force the one-time accounting repair to run again. */
object AccountingRepairPrefs {
    const val PREFS_NAME = "moneymanager_settings"
    const val VERSION_KEY = "accounting_repair_version"

    /** Bump when the persisted derived-balance format or accounting formulas change. */
    const val CURRENT_VERSION = 8

    /** Called after a database restore so pre-fix backups get the one-time repair on restart. */
    fun requireRepairOnNextLaunch(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().remove(VERSION_KEY).apply()
    }
}

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    @Inject lateinit var startupMaintenance: StartupMaintenance
    // Appearance is presentation-only: this preference never touches the ledger.
    @Inject lateinit var appearancePreferences: AppearancePreferences

    private val settingsPrefsName = AccountingRepairPrefs.PREFS_NAME
    private val darkModeKey = "dark_mode"
    // Legacy key kept only so older installs that stored it do not break reads; it no longer
    // controls appearance. Dark mode is the single AMOLED-black dark appearance.
    private val legacyAmoledKey = AppearancePreferences.KEY_AMOLED_ENABLED

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Draw edge-to-edge on every supported API level. The status bar is covered by the
        // brand header (which applies its own statusBarsPadding) and the navigation bar inset is
        // handled once in the navigation host, so no content can hide behind system UI.
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // FragmentActivity (a ComponentActivity subclass) is required by BiometricPrompt for the
        // system-lock app-lock method; everything else keeps using the ComponentActivity APIs.

        val prefs = getSharedPreferences(settingsPrefsName, Context.MODE_PRIVATE)

        // Repairs run once when the accounting version changes or after a backup restore.
        // The regular launch path returns immediately after the version preference check.
        lifecycleScope.launch(Dispatchers.IO) {
            startupMaintenance.run()
        }

        // Migration: unified Dark preserves the old effective appearance.
        // Legacy AMOLED only affected appearance when Dark mode was enabled, so
        // Light + legacy AMOLED must remain Light. Keep unrelated preferences untouched.
        val storedDark = prefs.getBoolean(darkModeKey, false)
        val legacyAmoled = prefs.getBoolean(legacyAmoledKey, false)
        val migratedDark = AppearancePreferences.migratedDarkModeEnabled(storedDark, legacyAmoled)
        if (migratedDark != storedDark) {
            prefs.edit().putBoolean(darkModeKey, migratedDark).apply()
        }
        var darkMode by mutableStateOf(migratedDark)
        var appearance by mutableStateOf(MmAppearance.MODERN)
        fun applySystemBarAppearance(isDark: Boolean, look: MmAppearance = MmAppearance.MODERN) {
            // Modern UI is the only UI.
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isStatusBarContrastEnforced = false
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                window.isNavigationBarContrastEnforced = false
            } else {
                window.navigationBarColor = navigationBarColor(MmAppearance.MODERN, isDark)
            }
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == darkModeKey || key == legacyAmoledKey) {
                darkMode = prefs.getBoolean(darkModeKey, false)
                applySystemBarAppearance(darkMode, MmAppearance.MODERN)
            }
        }
        applySystemBarAppearance(darkMode, MmAppearance.MODERN)
        prefs.registerOnSharedPreferenceChangeListener(listener)

        setContent {
            DisposableEffect(Unit) {
                onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
            }
            // Modern UI is the only UI.
            val selectedAppearance = MmAppearance.MODERN
            androidx.compose.runtime.LaunchedEffect(selectedAppearance, darkMode) {
                appearance = selectedAppearance
                applySystemBarAppearance(darkMode, selectedAppearance)
            }
            val glassEnabled by appearancePreferences.glassEnabled.collectAsState()
            AppRoot(
                appearance = selectedAppearance,
                darkTheme = darkMode,
                glassEnabled = glassEnabled
            )
        }
    }
}
