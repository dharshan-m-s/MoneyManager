package com.moneymanager.app.ui.modern.screens.categories

import android.os.Bundle
import com.moneymanager.app.data.local.entity.CategoryEntity
import com.moneymanager.app.data.local.entity.CategoryKind

/**
 * UI-level rules for the one category that represents a transfer rather than an ordinary
 * income/expense category.
 *
 * The data model already marks it with [CategoryKind.TRANSFER_SYSTEM] when it is seeded from
 * the canonical category list. The historical name check remains as a compatibility fallback
 * for imported rows created before that kind was assigned. Keeping the rule here means Add,
 * Edit and the full browser all agree without duplicating string comparisons in each screen.
 */
fun isTransferCategory(category: CategoryEntity?): Boolean =
    category != null &&
        (category.kind == CategoryKind.TRANSFER_SYSTEM ||
            category.name.equals("A/c to A/c", ignoreCase = true))

/** Saved-state keys shared by the transaction forms and the full category browser. */
const val CATEGORY_SELECTION_KEY = "categorySelection"
const val CATEGORY_PICKER_CURRENT_KEY = "categoryPickerCurrentId"

private const val SELECTION_ID = "id"
private const val SELECTION_TOKEN = "token"

/**
 * One event carries both the chosen id and a monotonically increasing token. The token lets a
 * form distinguish a deliberate "no category" result from stale saved state left by an earlier
 * picker visit, without treating `null` as a signal that cannot be observed.
 */
fun categorySelectionResult(categoryId: Long?): Bundle = Bundle().apply {
    putLong(SELECTION_ID, categoryId ?: -1L)
    putLong(SELECTION_TOKEN, System.nanoTime())
}

fun Bundle.categorySelectionId(): Long? = getLong(SELECTION_ID, -1L).takeIf { it >= 0 }

fun Bundle.categorySelectionToken(): Long = getLong(SELECTION_TOKEN, 0L)
