package com.moneymanager.app.ui.modern.screens.categories

import com.moneymanager.app.data.local.entity.CategoryEntity
import com.moneymanager.app.data.local.entity.CategoryKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CategorySelectionRulesTest {

    @Test
    fun `transfer category recognized by kind`() {
        val cat = CategoryEntity(id = 1, name = "Anything", kind = CategoryKind.TRANSFER_SYSTEM, iconKey = "x", colorHex = "#000", sortOrder = 0, isCustom = false, isImportedOnly = false, active = true)
        assertTrue(isTransferCategory(cat))
    }

    @Test
    fun `transfer category recognized by legacy name fallback`() {
        val cat = CategoryEntity(id = 2, name = "A/c to A/c", kind = CategoryKind.EXPENSE, iconKey = "x", colorHex = "#000", sortOrder = 0, isCustom = false, isImportedOnly = false, active = true)
        assertTrue(isTransferCategory(cat))
    }

    @Test
    fun `normal category is not transfer`() {
        val cat = CategoryEntity(id = 3, name = "Food", kind = CategoryKind.EXPENSE, iconKey = "x", colorHex = "#000", sortOrder = 0, isCustom = false, isImportedOnly = false, active = true)
        assertFalse(isTransferCategory(cat))
        assertFalse(isTransferCategory(null))
    }

    @Test
    fun `selection result carries explicit clear and selection id`() {
        val selected = categorySelectionResult(42L)
        assertEquals(42L, selected.categorySelectionId())
        assertTrue(selected.categorySelectionToken() > 0L)

        val cleared = categorySelectionResult(null)
        assertNull(cleared.categorySelectionId())
        assertTrue(cleared.categorySelectionToken() > 0L)
    }
}
