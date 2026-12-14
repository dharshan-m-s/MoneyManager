package com.moneymanager.app.ui.modern.screens.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneymanager.app.data.local.entity.CategoryEntity
import com.moneymanager.app.ui.components.mmSquircle
import com.moneymanager.app.ui.components.pressableClick
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType

/**
 * Compact, grid-based category selector used by Add/Edit transaction flows.
 *
 * Shows a small preview (no arbitrary cap in the full browser) so the form stays scannable,
 * while always exposing "View all" for the full searchable browser. The selected category is
 * kept visible even if it falls outside the preview.
 */
@Composable
fun CategorySelectionGrid(
    categories: List<CategoryEntity>,
    selectedCategoryId: Long?,
    onSelect: (Long) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
    onClear: (() -> Unit)? = null,
    title: String = "Category",
    emptyHint: String = "Tap one to classify this transaction"
) {
    val activeCategories = remember(categories) { categories.filter { it.active } }
    val selectedCategory = remember(activeCategories, categories, selectedCategoryId) {
        categories.firstOrNull { it.id == selectedCategoryId }
    }
    val previewCategories = remember(activeCategories, selectedCategoryId) {
        val limit = 8
        val base = activeCategories.take(limit).toMutableList()
        val selected = activeCategories.firstOrNull { it.id == selectedCategoryId }
        if (selected != null && base.none { it.id == selected.id }) {
            if (base.isNotEmpty()) base[base.lastIndex] = selected else base.add(selected)
        }
        base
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
                    color = if (selectedCategory != null) MmColors.textSecondary else MmColors.textTertiary,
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
                    Icon(Icons.Filled.Close, contentDescription = "Clear category", tint = MmColors.textSecondary, modifier = Modifier.size(14.dp))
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
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = MmSpacing.card)) {
            val columns = if (maxWidth < 340.dp) 3 else 4
            val rows = (previewCategories.size + columns - 1) / columns
            Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                for (row in 0 until rows) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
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
                                        .pressableClick { onSelect(category.id) }
                                        .padding(horizontal = 2.dp, vertical = MmSpacing.sm),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CategoryVisual(category = category, size = 36.dp)
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        category.name,
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        color = if (selected) MmColors.brand else MmColors.textSecondary,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            if (activeCategories.size > previewCategories.size) {
                Spacer(Modifier.height(MmSpacing.xs))
                Text(
                    "Showing ${previewCategories.size} of ${activeCategories.size} · View all to search",
                    style = MmType.caption,
                    color = MmColors.textTertiary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}
