package com.moneymanager.app.ui.appearance

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearancePreferencesTest {

    @Test
    fun `new installation default remains light`() {
        // Prefs default is false; migration should not force dark.
        assertFalse(AppearancePreferences.migratedDarkModeEnabled(storedDarkMode = false, legacyAmoledEnabled = false))
    }

    @Test
    fun `old dark enabled migrates to unified dark`() {
        assertTrue(AppearancePreferences.migratedDarkModeEnabled(storedDarkMode = true, legacyAmoledEnabled = false))
    }

    @Test
    fun `old light with legacy amoled enabled stays light`() {
        // AMOLED used to apply only when Dark mode was enabled, so this was effectively Light.
        assertFalse(AppearancePreferences.migratedDarkModeEnabled(storedDarkMode = false, legacyAmoledEnabled = true))
    }

    @Test
    fun `old dark with legacy amoled enabled stays dark`() {
        assertTrue(AppearancePreferences.migratedDarkModeEnabled(storedDarkMode = true, legacyAmoledEnabled = true))
    }
}
