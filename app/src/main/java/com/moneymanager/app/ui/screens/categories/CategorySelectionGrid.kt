package com.moneymanager.app.ui.screens.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import com.moneymanager.app.data.local.entity.CategoryEntity
import com.moneymanager.app.ui.components.MmTextField
import com.moneymanager.app.ui.components.mmSquircle
import com.moneymanager.app.ui.components.pressableClick
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType

enum class TransferCategoryAction { ADD_FLOW, EDIT_DISABLED }

/**
 * Compact, grid-based category selector used by Add/Edit transaction flows.
 *
 * Shows a small preview so the form stays scannable, while always exposing "View all" for the
 * full searchable browser (which has no arbitrary category cap). The selected category is
 * highlighted even when it falls outside the preview. Inactive selections are never silently
 * changed: they are called out and remain selected until the user chooses a replacement.
 */
@Composable
fun CategorySelectionGrid(
    categories: List<CategoryEntity>,
    selectedCategoryId: Long?,
    onSelect: (CategoryEntity) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
    onClear: (() -> Unit)? = null,
    onTransferSelected: (CategoryEntity) -> Unit = {},
    transferAction: TransferCategoryAction = TransferCategoryAction.ADD_FLOW,
    title: String = "Category",
    emptyHint: String = "Tap one to classify this transaction"
) {
    val activeCategories = remember(categories) { categories.filter { it.active } }
    val selectedCategory = remember(categories, selectedCategoryId) {
        categories.firstOrNull { it.id == selectedCategoryId }
    }
    val selectedIsInactive = selectedCategory != null && !selectedCategory.active
    val searchBringIntoViewRequester = remember { BringIntoViewRequester() }
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    LaunchedEffect(imeVisible) {
        if (imeVisible) searchBringIntoViewRequester.bringIntoView()
    }
    var query by rememberSaveable { mutableStateOf("") }
    val filteredCategories = remember(activeCategories, query) {
        val q = query.trim()
        if (q.isBlank()) activeCategories else activeCategories.filter { it.name.contains(q, ignoreCase = true) }
    }
    // Preview capacity is responsive: up to 12 (4x3) on normal phones, 9 (3x3) on narrow widths.
    fun previewLimit(maxWidthDp: Int): Int = if (maxWidthDp < 340) 9 else 12

    fun buildPreview(limit: Int, source: List<CategoryEntity>): List<CategoryEntity> {
        if (source.isEmpty()) return emptyList()
        val base = source.take(limit).toMutableList()
        val selected = source.firstOrNull { it.id == selectedCategoryId }
        if (selected != null && base.none { it.id == selected.id }) {
            if (base.isNotEmpty()) base[base.lastIndex] = selected else base.add(selected)
        }
        return base
    }

    Column(
        modifier
            .fillMaxWidth()
            .clip(mmSquircle(24.dp))
            .background(MmColors.surface)
            .border(0.8.dp, MmColors.outline.copy(alpha = 0.38f), mmSquircle(24.dp))
            .padding(vertical = MmSpacing.lg)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = MmSpacing.card),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MmType.sectionTitle, color = MmColors.textPrimary)
                Text(
                    selectedCategory?.name ?: emptyHint,
                    style = MmType.caption,
                    color = when {
                        selectedIsInactive -> MmColors.warning
                        selectedCategory != null -> MmColors.textSecondary
                        else -> MmColors.textTertiary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onClear != null && selectedCategoryId != null) {
                Row(
                    Modifier
                        .clip(mmSquircle(10.dp))
                        .pressableClick(onClick = onClear)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Clear category",
                        tint = MmColors.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Clear", style = MmType.caption, color = MmColors.textSecondary)
                }
                Spacer(Modifier.width(4.dp))
            }
            Text(
                "View all",
                style = MmType.caption.copy(fontWeight = FontWeight.SemiBold),
                color = MmColors.brand,
                modifier = Modifier
                    .clip(mmSquircle(10.dp))
                    .pressableClick(onClick = onViewAll)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }

        Spacer(Modifier.height(MmSpacing.md))
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = MmSpacing.card)
                .bringIntoViewRequester(searchBringIntoViewRequester)
        ) {
            MmTextField(
                value = query,
                onValueChange = { query = it },
                label = "Search categories",
                placeholder = "Type to find a category"
            )
        }

        if (selectedIsInactive) {
            Spacer(Modifier.height(MmSpacing.sm))
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MmSpacing.card)
                    .clip(mmSquircle(14.dp))
                    .background(MmColors.warning.copy(alpha = 0.09f))
                    .border(0.7.dp, MmColors.warning.copy(alpha = 0.20f), mmSquircle(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    Icons.Filled.Info,
                    contentDescription = null,
                    tint = MmColors.warning,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "This category is inactive. Your existing selection is kept — choose an active category below to replace it.",
                    style = MmType.caption,
                    color = MmColors.textPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(MmSpacing.md))
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = MmSpacing.card)) {
            val maxWidthDp = this@BoxWithConstraints.maxWidth.value.toInt()
            val columns = if (maxWidthDp < 340) 3 else 4
            // A search searches ALL eligible categories, never just the idle preview.
            val limit = if (query.isBlank()) previewLimit(maxWidthDp) else Int.MAX_VALUE
            val previewCategories = remember(filteredCategories, selectedCategoryId, limit) { buildPreview(limit, filteredCategories) }
            // The grid and its supporting caption are in one vertical layout so the caption
            // follows the last row instead of sharing the same Box space with it.
            Column(Modifier.fillMaxWidth()) {
                if (activeCategories.isEmpty()) {
                    Text(
                        "No active categories yet. Create one in Categories, then return here.",
                        style = MmType.caption,
                        color = MmColors.textSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (filteredCategories.isEmpty()) {
                    Text(
                        "No category matches \"${query.trim()}\".",
                        style = MmType.caption,
                        color = MmColors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    val rows = (previewCategories.size + columns - 1) / columns
                    Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                        for (row in 0 until rows) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm)
                            ) {
                                for (col in 0 until columns) {
                                    val index = row * columns + col
                                    if (index < previewCategories.size) {
                                        val category = previewCategories[index]
                                        val selected = category.id == selectedCategoryId
                                        Column(
                                            Modifier
                                                .weight(1f)
                                                .clip(mmSquircle(14.dp))
                                                .background(if (selected) MmColors.selection else Color.Transparent)
                                                .border(
                                                    1.dp,
                                                    if (selected) MmColors.brand.copy(alpha = 0.34f) else Color.Transparent,
                                                    mmSquircle(14.dp)
                                                )
                                                .pressableClick(enabled = !(isTransferCategory(category) && transferAction == TransferCategoryAction.EDIT_DISABLED)) {
                                                    if (isTransferCategory(category)) {
                                                        if (transferAction == TransferCategoryAction.ADD_FLOW) {
                                                            onTransferSelected(category)
                                                        }
                                                    } else {
                                                        onSelect(category)
                                                    }
                                                }
                                                .padding(horizontal = 2.dp, vertical = MmSpacing.sm),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            CategoryVisual(category = category, size = 36.dp)
                                            Spacer(Modifier.height(5.dp))
                                            val isTransfer = isTransferCategory(category)
                                            val transferDisabled = isTransfer && transferAction == TransferCategoryAction.EDIT_DISABLED
                                            Text(
                                                category.name,
                                                fontSize = 11.sp,
                                                lineHeight = 14.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center,
                                                color = when {
                                                    selected -> MmColors.brand
                                                    transferDisabled -> MmColors.textTertiary
                                                    else -> MmColors.textSecondary
                                                },
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                            if (transferDisabled) {
                                                Text(
                                                    "Use Transfer",
                                                    fontSize = 9.sp,
                                                    lineHeight = 11.sp,
                                                    color = MmColors.textTertiary,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    } else {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                    if (filteredCategories.size > previewCategories.size) {
                        Spacer(Modifier.height(MmSpacing.xs))
                        Text(
                            if (query.isBlank()) "Showing ${previewCategories.size} of ${filteredCategories.size} categories · View all for full list"
                            else "Showing ${previewCategories.size} of ${filteredCategories.size} matches",
                            style = MmType.caption,
                            color = MmColors.textTertiary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
