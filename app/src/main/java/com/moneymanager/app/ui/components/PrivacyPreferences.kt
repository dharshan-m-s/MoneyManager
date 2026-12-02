package com.moneymanager.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.moneymanager.app.ui.settings.SettingsEntryPoint
import dagger.hilt.android.EntryPointAccessors

/** Reads the same privacy preference the dashboard uses, for screens that reveal balances. */
@Composable
fun rememberHideAmounts(): Boolean {
    val context = LocalContext.current
    val preferences = remember {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            SettingsEntryPoint::class.java
        ).homePreferences()
    }
    return preferences.hideAmounts.collectAsState().value
}
