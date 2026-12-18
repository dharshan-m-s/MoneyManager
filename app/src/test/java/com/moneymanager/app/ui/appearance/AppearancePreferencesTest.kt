package com.moneymanager.app.ui.appearance

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearancePreferencesTest {

    @Test
    fun `unified dark keeps explicit dark mode`() {
        assertTrue(AppearancePreferences.migratedDarkModeEnabled(storedDarkMode = true, legacyAmoledEnabled = false))
    }

    @Test
    fun `unified dark migrates legacy amoled selection`() {
        assertTrue(AppearancePreferences.migratedDarkModeEnabled(storedDarkMode = false, legacyAmoledEnabled = true))
    }

    @Test
    fun `unified dark stays light when neither dark flag was set`() {
        assertFalse(AppearancePreferences.migratedDarkModeEnabled(storedDarkMode = false, legacyAmoledEnabled = false))
    }

    @Test
    fun `unified dark keeps dark when both flags were set`() {
        assertTrue(AppearancePreferences.migratedDarkModeEnabled(storedDarkMode = true, legacyAmoledEnabled = true))
    }
}
