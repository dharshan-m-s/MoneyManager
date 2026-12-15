package com.moneymanager.app.ui.modern.screens.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import com.moneymanager.app.data.local.entity.CategoryEntity
import com.moneymanager.app.ui.categories.CategoryManagerViewModel
import com.moneymanager.app.ui.components.LocalDockContentPadding
import com.moneymanager.app.ui.components.LocalMmGlassBackdrop
import com.moneymanager.app.ui.components.LocalMmGlassEnabled
import com.moneymanager.app.ui.components.MmAnchoredMenu
import com.moneymanager.app.ui.components.MmCard
import com.moneymanager.app.ui.components.MmEmptyState
import com.moneymanager.app.ui.components.MmMenuRow
import com.moneymanager.app.ui.components.MmPill
import com.moneymanager.app.ui.components.MmSearchField
import com.moneymanager.app.ui.components.MmTextButton
import com.moneymanager.app.ui.components.MoneyManagerTopBar
import com.moneymanager.app.ui.components.glass.backdrop.backdrops.layerBackdrop
import com.moneymanager.app.ui.components.mmPageBackdrop
import com.moneymanager.app.ui.components.overlayWithoutLayoutSpace
import com.moneymanager.app.ui.components.pressableClick
import com.moneymanager.app.ui.components.rememberScrollChromeState
import com.moneymanager.app.ui.components.rememberVisiblePageGlassBackdrop
import com.moneymanager.app.ui.components.revealOnAppear
import com.moneymanager.app.ui.components.scrollCompactField
import com.moneymanager.app.ui.components.scrollCompactHeight
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType
import kotlin.math.abs

enum class TransferPickerAction { ADD_FLOW, EDIT_DISABLED }

@Composable
fun CategoryManagerScreen(
    onBack: () -> Unit,
    onCategorySelected: ((Long) -> Unit)? = null,
    onTransferSelected: ((Long) -> Unit)? = null,
    transferAction: TransferPickerAction = TransferPickerAction.ADD_FLOW,
    selectedCategoryId: Long? = null,
    onClearSelection: (() -> Unit)? = null,
    onCreateCategory: () -> Unit = {},
    onEditCategory: (Long) -> Unit = { },
    viewModel: CategoryManagerViewModel = hiltViewModel()
) {
    val categories by viewModel.categories.collectAsState()
    val usageCount by viewModel.usageCount.collectAsState()
    val reassignTargets by viewModel.reassignTargets.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var deleting by remember { mutableStateOf<CategoryEntity?>(null) }
    var showHidden by rememberSaveable { mutableStateOf(false) }

    val selectionMode = onCategorySelected != null
    val visible = remember(categories, query, showHidden, selectionMode) {
        categories
            .filter { if (selectionMode) it.active else showHidden || it.active }
            .filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }
    }
    val hiddenCount = remember(categories) { categories.count { !it.active } }
    val scrollChrome = rememberScrollChromeState()
    val pageGlassBackdrop = androidx.compose.runtime.key(LocalMmGlassBackdrop.current) { rememberVisiblePageGlassBackdrop() }
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val headerInset = with(LocalDensity.current) { headerHeightPx.toDp() }
    val listState = rememberLazyListState()
    val canReorder = !selectionMode && query.isBlank() && !showHidden
    var draggedCategoryId by remember { mutableStateOf<Long?>(null) }
    var dragStartY by remember { mutableFloatStateOf(0f) }
    var dragCurrentY by remember { mutableFloatStateOf(0f) }

    Box(Modifier.fillMaxSize()) {
    Box(Modifier.fillMaxSize().layerBackdrop(pageGlassBackdrop).mmPageBackdrop()) {
        Column(Modifier.fillMaxSize()) {
            if (visible.isEmpty()) {
                MmEmptyState(
                    icon = Icons.Filled.Search,
                    title = if (query.isBlank()) "No categories yet" else "No match for \"$query\"",
                    message = if (query.isBlank()) "Create your first category to classify transactions."
                    else "Try a shorter search, or create a new one.",
                    actionLabel = if (query.isBlank()) "Create category" else "Clear search",
                    onAction = if (query.isBlank()) onCreateCategory else ({ query = "" }),
                    modifier = Modifier.fillMaxSize().padding(top = headerInset)
                )
            } else if (selectionMode) {
                // Picker mode: a responsive grid so every category is visible at once (no hidden
                // horizontal strip, no arbitrary cap). Search above still filters the full set.
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 84.dp),
                    modifier = Modifier.nestedScroll(scrollChrome.connection),
                    contentPadding = PaddingValues(
                        start = MmSpacing.screen,
                        top = headerInset + MmSpacing.sm,
                        end = MmSpacing.screen,
                        bottom = maxOf(96.dp, LocalDockContentPadding.current)
                    ),
                    horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)
                ) {
                    items(visible, key = { it.id }) { category ->
                        val transferDisabled = isTransferCategory(category) && transferAction == TransferPickerAction.EDIT_DISABLED
                        CategoryPickCell(
                            category = category,
                            selected = category.id == selectedCategoryId,
                            enabled = !transferDisabled,
                            note = if (transferDisabled) "Use Transfer screen" else null,
                            onSelect = {
                                if (isTransferCategory(category) && onTransferSelected != null) {
                                    if (!transferDisabled) onTransferSelected(category.id)
                                } else {
                                    onCategorySelected?.invoke(category.id)
                                }
                            }
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.nestedScroll(scrollChrome.connection),
                    contentPadding = PaddingValues(
                        start = MmSpacing.lg,
                        top = headerInset + MmSpacing.sm,
                        end = MmSpacing.screen,
                        bottom = maxOf(96.dp, LocalDockContentPadding.current)
                    ),
                    verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)
                ) {
                    itemsIndexed(visible, key = { _, item -> item.id }) { index, category ->
                        val dragModifier = if (canReorder) Modifier.pointerInput(category.id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { pointerOffset ->
                                    val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == category.id }
                                    if (item != null) {
                                        draggedCategoryId = category.id
                                        dragStartY = item.offset.toFloat() + pointerOffset.y
                                        dragCurrentY = dragStartY
                                    }
                                },
                                onDragEnd = {
                                    val movingId = draggedCategoryId
                                    if (movingId != null) {
                                        val target = listState.layoutInfo.visibleItemsInfo.minByOrNull { item ->
                                            abs(item.offset + item.size / 2f - dragCurrentY)
                                        }
                                        if (target != null) viewModel.moveToIndex(movingId, target.index)
                                    }
                                    draggedCategoryId = null
                                },
                                onDragCancel = { draggedCategoryId = null },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    if (draggedCategoryId == category.id) dragCurrentY += dragAmount.y
                                }
                            )
                        } else Modifier
                        val rowModifier = Modifier.revealOnAppear(index = index)
                            .then(dragModifier)
                            .graphicsLayer {
                                val dragging = draggedCategoryId == category.id
                                translationY = if (dragging) dragCurrentY - dragStartY else 0f
                                scaleX = if (dragging) 1.015f else 1f
                                scaleY = if (dragging) 1.015f else 1f
                                shadowElevation = if (dragging) 9.dp.toPx() else 0f
                            }
                        CategoryRow(
                            category = category,
                            modifier = rowModifier,
                            selectionMode = selectionMode,
                            onSelect = {
                                if (isTransferCategory(category) && onTransferSelected != null) {
                                    onTransferSelected(category.id)
                                } else {
                                    onCategorySelected?.invoke(category.id)
                                }
                            },
                            onEdit = { onEditCategory(category.id) },
                            onToggle = { viewModel.toggleActive(category, !category.active) },
                            onDelete = {
                                viewModel.beginDelete(category)
                                deleting = category
                            }
                        )
                    }
                }
            }
        }


      }
        androidx.compose.runtime.CompositionLocalProvider(
            LocalMmGlassBackdrop provides pageGlassBackdrop,
            LocalMmGlassEnabled provides true
        ) {
          MoneyManagerTopBar(
              title = if (selectionMode) "Choose category" else "Categories",
              subtitle = if (selectionMode) "Pick a category for your transaction"
                  else "${categories.count { it.active }} active • $hiddenCount hidden",
              onBack = onBack,
              collapseProgress = scrollChrome.progress,
              keepTitleOnCollapse = true,
              modifier = Modifier.fillMaxWidth().zIndex(3f).onSizeChanged { headerHeightPx = it.height },
              bottomContent = {
                  Column(
                      Modifier.padding(horizontal = MmSpacing.screen, vertical = MmSpacing.xs),
                      verticalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                      Row(
                          Modifier.fillMaxWidth()
                              .scrollCompactHeight(
                                  scrollChrome.progress,
                                  expandedHeight = 56.dp,
                                  compactHeight = 52.dp
                              )
                              .padding(horizontal = 4.dp, vertical = 2.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm)
                      ) {
                          Box(Modifier.weight(1f)) {
                              MmSearchField(
                                  value = query,
                                  onValueChange = { query = it },
                                  hint = "Search categories",
                                  glassField = true,
                                  modifier = Modifier.scrollCompactField(scrollChrome.progress)
                              )
                          }
                          if (!selectionMode) {
                              androidx.compose.material.IconButton(
                                  onClick = onCreateCategory,
                                  modifier = Modifier.size(48.dp)
                              ) {
                                  Icon(Icons.Filled.Add, contentDescription = "Create category", tint = MmColors.textPrimary)
                              }
                          }
                      }
                      AnimatedVisibility(visible = selectionMode && selectedCategoryId != null) {
                          Row(
                              Modifier.fillMaxWidth(),
                              verticalAlignment = Alignment.CenterVertically
                          ) {
                              Text(
                                  "Selected: ${categories.firstOrNull { it.id == selectedCategoryId }?.name ?: "category"}",
                                  style = MmType.caption,
                                  color = MmColors.textSecondary,
                                  maxLines = 1,
                                  overflow = TextOverflow.Ellipsis,
                                  modifier = Modifier.weight(1f)
                              )
                              if (onClearSelection != null) {
                                  MmTextButton(text = "Clear", onClick = onClearSelection)
                              }
                          }
                      }
                      AnimatedVisibility(visible = !scrollChrome.collapsed.value && !selectionMode) {
                          Row(verticalAlignment = Alignment.CenterVertically) {
                              Text(
                                  if (showHidden) "Showing hidden categories too" else "Hidden categories are excluded",
                                  style = MmType.caption,
                                  color = MmColors.textSecondary,
                                  modifier = Modifier.weight(1f)
                              )
                              MmTextButton(
                                  text = if (showHidden) "Hide them" else "Show hidden",
                                  onClick = { showHidden = !showHidden }
                              )
                          }
                      }
                  }
              }
          )
    }
    }

    deleting?.let { category ->
        DeleteCategoryDialog(
            category = category,
            usageCount = usageCount,
            targets = reassignTargets,
            onDismiss = { deleting = null },
            onConfirm = { target ->
                deleting = null
                viewModel.delete(category, target)
            }
        )
    }
}

@Composable
private fun CategoryPickCell(
    category: CategoryEntity,
    onSelect: () -> Unit,
    selected: Boolean = false,
    enabled: Boolean = true,
    note: String? = null
) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
    Box(Modifier.fillMaxWidth()) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) MmColors.selection else MmColors.surfaceContainer.copy(alpha = 0.55f))
            .border(
                if (selected) 1.2.dp else 0.7.dp,
                if (selected) MmColors.brand else MmColors.outline.copy(alpha = 0.35f),
                shape
            )
            .pressableClick(enabled = enabled, onClick = onSelect)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CategoryVisual(category = category, size = 40.dp)
        Spacer(Modifier.padding(top = 6.dp))
        Text(
            category.name,
            style = MmType.caption,
            color = when {
                selected -> MmColors.brand
                !enabled -> MmColors.textTertiary
                else -> MmColors.textPrimary
            },
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            lineHeight = 14.sp
        )
        if (note != null) {
            Spacer(Modifier.padding(top = 2.dp))
            Text(note, style = MmType.caption, color = MmColors.textTertiary, maxLines = 2, textAlign = TextAlign.Center, lineHeight = 12.sp)
        }
    }
    if (selected) {
        Icon(
            Icons.Filled.Check,
            contentDescription = "Selected",
            tint = MmColors.brand,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(16.dp)
        )
    }
    }
}

@Composable
private fun CategoryRow(
    category: CategoryEntity,
    selectionMode: Boolean,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    MmCard(
        modifier = modifier,
        onClick = if (selectionMode && category.active) onSelect else onEdit,
        contentPadding = PaddingValues(horizontal = MmSpacing.md, vertical = MmSpacing.sm)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryVisual(category = category, size = 46.dp)
            Spacer(Modifier.width(MmSpacing.md))
            Column(Modifier.weight(1f)) {
                Text(
                    category.name,
                    style = MmType.body,
                    color = MmColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.padding(top = 2.dp))
                when {
                    !category.active -> MmPill("Hidden", tint = MmColors.textSecondary)
                    category.isCustom -> MmPill("Custom", tint = MmColors.textSecondary)
                    category.isImportedOnly -> MmPill("Imported", tint = MmColors.textSecondary)
                    else -> MmPill("Default", tint = MmColors.textSecondary)
                }
            }
            if (selectionMode) {
                Icon(Icons.Filled.ChevronRight, contentDescription = "Select ${category.name}", tint = MmColors.textTertiary)
            } else {
                Icon(Icons.Filled.DragHandle, contentDescription = "Long press and drag to reorder", tint = MmColors.textTertiary, modifier = Modifier.padding(horizontal = 5.dp))
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit ${category.name}", tint = MmColors.textSecondary)
                }
                MmAnchoredMenu(
                    expanded = menu,
                    onDismiss = { menu = false },
                    menuContent = {
                        MmMenuRow(
                            label = if (category.active) "Hide category" else "Show category",
                            icon = if (category.active) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            onClick = { menu = false; onToggle() }
                        )
                        MmMenuRow(
                            label = "Delete category",
                            icon = Icons.Filled.Delete,
                            destructive = true,
                            onClick = { menu = false; onDelete() }
                        )
                    }
                ) {
                    IconButton(onClick = { menu = true }) {
                        Icon(
                            Icons.Filled.MoreVert,
                            contentDescription = "More actions",
                            tint = MmColors.textSecondary
                        )
                    }
                }
            }
        }
    }
}
