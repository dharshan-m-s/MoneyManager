package com.moneymanager.app.ui.screens.transactions

import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.zIndex
import com.moneymanager.app.ui.components.MmAnimatedAmount
import com.moneymanager.app.ui.components.mmPageBackdrop
import com.moneymanager.app.ui.components.mmFrostTopBar
import com.moneymanager.app.ui.components.mmLiquidGlass
import com.moneymanager.app.ui.components.glass.backdrop.backdrops.layerBackdrop
import com.moneymanager.app.ui.components.glass.backdrop.backdrops.rememberLayerBackdrop
import com.moneymanager.app.ui.components.MoneyFormat
import com.moneymanager.app.ui.theme.MmShape
import com.moneymanager.app.domain.model.Money
import androidx.hilt.navigation.compose.hiltViewModel
import com.moneymanager.app.ui.transactions.TransactionsViewModel
import com.moneymanager.app.data.local.entity.TransactionEntity
import com.moneymanager.app.domain.reporting.FinancialSummary
import com.moneymanager.app.domain.reporting.TransactionDisplayClass
import com.moneymanager.app.domain.reporting.TransactionDisplayClassifier
import com.moneymanager.app.domain.reporting.TransactionListEntry
import com.moneymanager.app.domain.reporting.asTransaction
import com.moneymanager.app.domain.reporting.collapseLinkedTransfers
import com.moneymanager.app.ui.components.MmTransferRow
import com.moneymanager.app.ui.components.MmActiveFilterChip
import com.moneymanager.app.ui.components.MmAmountField
import com.moneymanager.app.ui.components.MmAnchoredMenu
import com.moneymanager.app.ui.components.MmBottomSheet
import com.moneymanager.app.ui.components.MmChip
import com.moneymanager.app.ui.components.MmDatePresetChips
import com.moneymanager.app.ui.components.MmDateRangePreset
import com.moneymanager.app.ui.components.MmFilterSection
import com.moneymanager.app.ui.components.MmMenuRow
import com.moneymanager.app.ui.components.MmMenuSectionLabel
import com.moneymanager.app.ui.components.MmMenuSeparator
import com.moneymanager.app.ui.components.MmRemovableChip
import com.moneymanager.app.ui.components.MmDateField
import com.moneymanager.app.ui.components.MmEmptyState
import com.moneymanager.app.ui.components.MmLoadingIndicator
import com.moneymanager.app.ui.components.MmGroupPosition
import com.moneymanager.app.ui.components.MmOption
import com.moneymanager.app.ui.components.MmInlinePickerField
import com.moneymanager.app.ui.components.MmSearchField
import com.moneymanager.app.ui.components.MmSegmentedControl
import com.moneymanager.app.ui.components.MmTransactionRow
import com.moneymanager.app.ui.components.modernTopInsets
import com.moneymanager.app.ui.components.LocalDockContentPadding
import com.moneymanager.app.ui.components.LocalMmGlassBackdrop
import com.moneymanager.app.ui.components.rememberVisiblePageGlassBackdrop
import com.moneymanager.app.ui.components.LocalMmGlassEnabled
import com.moneymanager.app.ui.components.rememberScrollChromeState
import com.moneymanager.app.ui.components.scrollCollapse
import com.moneymanager.app.ui.components.scrollCompactField
import com.moneymanager.app.ui.components.scrollCompactHeight
import com.moneymanager.app.ui.components.MoneyManagerTopBar
import com.moneymanager.app.ui.components.overlayWithoutLayoutSpace
import com.moneymanager.app.ui.components.formatFullDate
import com.moneymanager.app.ui.components.mmDateRangeForPreset
import com.moneymanager.app.ui.components.mmPresetForRange
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.moneymanager.app.ui.components.MmPrimaryButton
import com.moneymanager.app.ui.components.MmTextButton

private val txnZone: ZoneId = ZoneId.of("Asia/Kolkata")

private enum class TxnSort(val label: String) {
    NEWEST("Newest first"),
    OLDEST("Oldest first"),
    HIGHEST("Highest amount"),
    LOWEST("Lowest amount"),
    NAME_AZ("Name (A–Z)"),
    NAME_ZA("Name (Z–A)")
}

internal enum class TxnTypeFilter(val label: String) {
    ALL("All"),
    EXPENSE("Spending"),
    INCOME("Income"),
    NOT_A_SPEND("Not a spend"),
    TRANSFER("Transfer")
}

internal data class TxnFilters(
    val type: TxnTypeFilter = TxnTypeFilter.ALL,
    val categoryId: Long? = null,
    val accountId: Long? = null,
    val fromEpoch: Long? = null,
    val toEpoch: Long? = null,
    val minAmount: String = "",
    val maxAmount: String = "",
    val reimbursableOnly: Boolean = false,
    val pendingReimbursementOnly: Boolean = false
) {
    val isActive: Boolean
        get() = type != TxnTypeFilter.ALL || categoryId != null || accountId != null ||
            fromEpoch != null || toEpoch != null || minAmount.isNotBlank() || maxAmount.isNotBlank() ||
            reimbursableOnly || pendingReimbursementOnly
}

private data class TxnPresentation(
    val entries: List<TransactionListEntry> = emptyList(),
    /** Total logical items in the ledger, with linked transfer legs already collapsed. */
    val logicalCount: Int = 0,
    val incomeMinor: Long = 0L,
    val expenseMinor: Long = 0L,
    val sections: List<Pair<LocalDate, List<TransactionListEntry>>> = emptyList(),
    val ready: Boolean = false
)

@Composable
fun TransactionsScreen(
    onBack: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    viewModel: TransactionsViewModel = hiltViewModel()
) {
    val rows by viewModel.transactions.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val searchableCategories by viewModel.searchableCategories.collectAsState()
    val searchableAccounts by viewModel.searchableAccounts.collectAsState()

    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(TxnSort.NEWEST.name) }
    var filters by remember { mutableStateOf(TxnFilters()) }
    var showSort by remember { mutableStateOf(false) }
    var showFilter by remember { mutableStateOf(false) }
    val scrollChrome = rememberScrollChromeState(collapseDistance = 112.dp)

    val activeSort = TxnSort.valueOf(sort)
    val categoryNames = remember(categories) { categories.associate { it.id to it.name } }
    val searchableCategoryNames = remember(searchableCategories) {
        searchableCategories.associate { it.id to it.name }
    }
    val accountNames = remember(accounts) {
        accounts.associate { it.id to it.nickname.ifBlank { it.institutionName } }
    }
    val accountSearchNames = remember(searchableAccounts) {
        searchableAccounts.associate { account ->
            account.id to listOf(account.nickname, account.institutionName)
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(" ")
        }
    }
    val accountById = remember(searchableAccounts) {
        FinancialSummary.accountMap(searchableAccounts)
    }

    // Type/reimbursement quick filters have their own always-visible row, so they are not
    // repeated here. Every other constraint becomes a token that removes only itself.
    val hasRefinedFilters = filters.categoryId != null || filters.accountId != null ||
        filters.fromEpoch != null || filters.toEpoch != null ||
        filters.minAmount.isNotBlank() || filters.maxAmount.isNotBlank()
    val activeFilterChips = buildList {
        filters.categoryId?.let { id ->
            categoryNames[id]?.let { name ->
                add(MmActiveFilterChip("Category: $name") {
                    filters = filters.copy(categoryId = null)
                })
            }
        }
        filters.accountId?.let { id ->
            accountNames[id]?.let { name ->
                add(MmActiveFilterChip("Account: $name") {
                    filters = filters.copy(accountId = null)
                })
            }
        }
        filters.fromEpoch?.let { epoch ->
            add(MmActiveFilterChip("From ${formatFullDate(epoch)}") {
                filters = filters.copy(fromEpoch = null)
            })
        }
        filters.toEpoch?.let { epoch ->
            add(MmActiveFilterChip("To ${formatFullDate(epoch)}") {
                filters = filters.copy(toEpoch = null)
            })
        }
        if (filters.minAmount.isNotBlank()) {
            add(MmActiveFilterChip("Min ₹${filters.minAmount}") {
                filters = filters.copy(minAmount = "")
            })
        }
        if (filters.maxAmount.isNotBlank()) {
            add(MmActiveFilterChip("Max ₹${filters.maxAmount}") {
                filters = filters.copy(maxAmount = "")
            })
        }
    }

    // Filtering, sorting, date grouping and reporting over a large ledger can block the first
    // frame if they run in composition. Keep the screen responsive while the latest result is
    // calculated off the UI thread; cancellation drops obsolete search/filter calculations.
    val presentation by produceState(
        initialValue = TxnPresentation(),
        rows, sort, filters, query, searchableCategoryNames, accountSearchNames, accountById
    ) {
        value = withContext(Dispatchers.Default) {
            // Global history shows linked transfer pairs as one logical transfer.
            val collapsed = collapseLinkedTransfers(rows)
            val searched = collapsed.filter { entry ->
                entryMatchesQuery(entry, query, searchableCategoryNames, accountSearchNames, accountById)
            }
            val filtered = searched.filter { matchesEntryFilters(it, filters, accountById) }
            val sorted = when (activeSort) {
                TxnSort.NEWEST -> filtered
                TxnSort.OLDEST -> filtered.sortedWith(compareBy<TransactionListEntry> { it.occurredAtEpochMillis }.thenBy { it.id })
                TxnSort.HIGHEST -> filtered.sortedWith(compareByDescending<TransactionListEntry> { entryAmountAbs(it) }.thenByDescending { it.occurredAtEpochMillis })
                TxnSort.LOWEST -> filtered.sortedWith(compareBy<TransactionListEntry> { entryAmountAbs(it) }.thenByDescending { it.occurredAtEpochMillis })
                TxnSort.NAME_AZ -> filtered.sortedWith(compareBy<TransactionListEntry, String>(String.CASE_INSENSITIVE_ORDER) { entryTitle(it, accountById) }.thenByDescending { it.occurredAtEpochMillis })
                TxnSort.NAME_ZA -> filtered.sortedWith(compareByDescending<TransactionListEntry, String>(String.CASE_INSENSITIVE_ORDER) { entryTitle(it, accountById) }.thenByDescending { it.occurredAtEpochMillis })
            }
            var income = 0L
            var expense = 0L
            sorted.forEach { entry ->
                val txn = entry.asTransaction()
                if (FinancialSummary.isIncomeRow(txn, accountById)) income += FinancialSummary.incomeAmountMinor(txn)
                if (FinancialSummary.isSpendRow(txn, accountById)) expense += FinancialSummary.spendAmountMinor(txn)
            }
            val sections = sorted.groupBy {
                Instant.ofEpochMilli(it.occurredAtEpochMillis).atZone(txnZone).toLocalDate()
            }.toSortedMap(compareByDescending { it }).map { (date, dayRows) -> date to dayRows }
            TxnPresentation(sorted, collapsed.size, income, expense, sections, ready = true)
        }
    }
    val visibleEntries = presentation.entries
    val viewTotals = presentation.incomeMinor to presentation.expenseMinor
    val groupedSections = presentation.sections

    var headerHeightPx by remember { mutableStateOf(0) }
    var summaryHeightPx by remember { mutableStateOf(0) }
    val headerInset = with(LocalDensity.current) {
        if (headerHeightPx > 0) headerHeightPx.toDp() else 250.dp
    }
    val summaryHeight = with(LocalDensity.current) {
        if (summaryHeightPx > 0) summaryHeightPx.toDp() else 220.dp
    }

    val pageGlassBackdrop = key(LocalMmGlassBackdrop.current) { rememberVisiblePageGlassBackdrop() }
    Box(Modifier.fillMaxSize().testTag("screen.transactions")) {
        // Only the opaque page sheet is recorded. Fixed glass chrome is a sibling overlay,
        // so its live backdrop follows the current ledger without recording itself.
        Box(Modifier.fillMaxSize().layerBackdrop(pageGlassBackdrop)) {
            Box(Modifier.fillMaxSize().mmPageBackdrop())
            if (presentation.ready && visibleEntries.isEmpty()) {
                MmEmptyState(
                    icon = Icons.Filled.Search,
                    title = if (rows.isEmpty()) "No transactions yet" else "Nothing matches",
                    message = if (rows.isEmpty()) "Add a transaction to get started."
                    else "Try a different search or clear the filters.",
                    actionLabel = if (filters.isActive || query.isNotBlank()) "Clear" else null,
                    onAction = if (filters.isActive || query.isNotBlank()) {
                        { filters = TxnFilters(); query = "" }
                    } else null,
                    modifier = Modifier.fillMaxSize().padding(top = headerInset)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().nestedScroll(scrollChrome.connection),
                    contentPadding = PaddingValues(
                        top = headerInset + summaryHeight + MmSpacing.sm,
                        bottom = LocalDockContentPadding.current.takeIf { it > 0.dp } ?: MmSpacing.md
                    )
                ) {
                    items(groupedSections, key = { "day-${it.first}" }) { section ->
                        val (date, list) = section
                        val dayNet = remember(section, accountById) {
                            list.sumOf { entry ->
                                val txn = entry.asTransaction()
                                when {
                                    FinancialSummary.isIncomeRow(txn, accountById) ->
                                        FinancialSummary.incomeAmountMinor(txn)
                                    FinancialSummary.isSpendRow(txn, accountById) ->
                                        -FinancialSummary.spendAmountMinor(txn)
                                    else -> 0L
                                }
                            }
                        }
                        Column {
                            DayHeader(date = date, dayNet = dayNet)
                            list.forEachIndexed { index, entry ->
                                val position = when {
                                    list.size == 1 -> MmGroupPosition.SINGLE
                                    index == 0 -> MmGroupPosition.TOP
                                    index == list.lastIndex -> MmGroupPosition.BOTTOM
                                    else -> MmGroupPosition.MIDDLE
                                }
                                when (entry) {
                                    is TransactionListEntry.Single -> MmTransactionRow(
                                        txn = entry.txn,
                                        onClick = { onTransactionClick(entry.txn.id) },
                                        category = null,
                                        showDivider = false,
                                        groupPosition = position
                                    )
                                    is TransactionListEntry.Transfer -> MmTransferRow(
                                        transfer = entry.transfer,
                                        fromName = accountName(entry.transfer.fromAccountId, accountById),
                                        toName = accountName(entry.transfer.toAccountId, accountById),
                                        onClick = { onTransactionClick(entry.transfer.canonicalId) },
                                        groupPosition = position
                                    )
                                }
                            }
                            Spacer(Modifier.height(MmSpacing.sm))
                        }
                    }
                }
                if (!presentation.ready) {
                    Box(
                        Modifier.fillMaxSize().padding(top = headerInset + summaryHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        MmLoadingIndicator(color = MmColors.accent, size = 24.dp, strokeWidth = 2.dp)
                    }
                }
            }
        }

        key(pageGlassBackdrop) {
        CompositionLocalProvider(
            LocalMmGlassBackdrop provides pageGlassBackdrop,
            LocalMmGlassEnabled provides true
        ) {
            MoneyManagerTopBar(
            title = "Transactions",
            subtitle = if (presentation.ready) "${visibleEntries.size} of ${presentation.logicalCount} transactions" else "Preparing ledger",
            collapseProgress = scrollChrome.progress,
            compact = scrollChrome.collapsed.value,
            keepTitleOnCollapse = true,
            modifier = Modifier
                .zIndex(3f)
                .overlayWithoutLayoutSpace()
                .onSizeChanged { headerHeightPx = it.height },
            actions = {
                MmAnchoredMenu(
                    expanded = showSort,
                    onDismiss = { showSort = false },
                    width = 252.dp,
                    menuContent = {
                        listOf(
                            "Date" to listOf(TxnSort.NEWEST, TxnSort.OLDEST),
                            "Amount" to listOf(TxnSort.HIGHEST, TxnSort.LOWEST),
                            "Name" to listOf(TxnSort.NAME_AZ, TxnSort.NAME_ZA)
                        ).forEachIndexed { index, (label, options) ->
                            if (index > 0) MmMenuSeparator()
                            MmMenuSectionLabel(label)
                            options.forEach { option ->
                                MmMenuRow(
                                    label = option.label,
                                    selected = activeSort == option,
                                    onClick = {
                                        sort = option.name
                                        showSort = false
                                    }
                                )
                            }
                        }
                    },
                    trigger = {
                        TransactionsHeaderAction(
                            icon = Icons.Filled.NorthEast,
                            contentDescription = "Sort transactions",
                            onClick = { showSort = true }
                        )
                    }
                )
                TransactionsHeaderAction(
                    icon = Icons.Filled.FilterList,
                    contentDescription = "Filter transactions",
                    onClick = { showFilter = true },
                    badge = filters.isActive
                )
            },
            bottomContent = {
                AnimatedVisibility(
                    visible = !scrollChrome.collapsed.value,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Row(
                        Modifier.fillMaxWidth()
                            .padding(horizontal = MmSpacing.screen, vertical = MmSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MmSearchField(
                            value = query,
                            onValueChange = { query = it },
                            hint = "Search transactions",
                            glassField = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                AnimatedVisibility(
                    visible = !scrollChrome.collapsed.value,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    // Single horizontal row: keeps type + reimbursement quick filters on one line
                    // (no awkward wrapping/truncation on narrow phones) while still fitting by scroll.
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = MmSpacing.screen, vertical = MmSpacing.xs),
                        horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TxnTypeFilter.entries.forEach { option ->
                            MmChip(
                                label = option.label,
                                selected = filters.type == option,
                                onClick = { filters = filters.copy(type = option) }
                            )
                        }
                        MmChip(
                            label = "Reimbursable",
                            selected = filters.reimbursableOnly,
                            onClick = { filters = filters.copy(reimbursableOnly = !filters.reimbursableOnly) }
                        )
                        MmChip(
                            label = "Pending",
                            selected = filters.pendingReimbursementOnly,
                            onClick = { filters = filters.copy(pendingReimbursementOnly = !filters.pendingReimbursementOnly) }
                        )
                    }
                }
                AnimatedVisibility(
                    visible = hasRefinedFilters && !scrollChrome.collapsed.value,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = MmSpacing.lg, vertical = MmSpacing.xs),
                        horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        activeFilterChips.forEach { chip ->
                            MmRemovableChip(
                                label = chip.label,
                                onRemove = chip.onRemove
                            )
                        }
                        MmTextButton(
                            text = "Clear all",
                            onClick = { filters = TxnFilters() }
                        )
                    }
                }
            }
            )
            if (visibleEntries.isNotEmpty()) {
                InViewSummary(
                    income = viewTotals.first,
                    expense = viewTotals.second,
                    modifier = Modifier.align(Alignment.TopCenter)
                        .zIndex(2f)
                        .padding(top = headerInset)
                        .onSizeChanged { summaryHeightPx = it.height }
                )
            }
        }
        }
    }

    if (showFilter) {
        TransactionFilterSheet(
            initial = filters,
            categories = categories.map { MmOption(it.id, it.name) },
            accounts = accounts.map {
                MmOption(it.id, it.nickname.ifBlank { it.institutionName }, it.accountType.name.replace('_', ' ').lowercase())
            },
            allRows = rows,
            query = query,
            categorySearchNames = searchableCategoryNames,
            accountSearchNames = accountSearchNames,
            appliedCount = visibleEntries.size,
            accountDetails = accountById,
            onDismiss = { showFilter = false },
            onApply = { filters = it; showFilter = false }
        )
    }
}

/** Day heading with the day's real net movement, so a group is readable before scanning rows. */
@Composable
private fun DayHeader(date: LocalDate, dayNet: Long) {
    val today = LocalDate.now(txnZone)
    val label = when (date) {
        today -> "Today · " + formatFullDate(date.atStartOfDay(txnZone).toInstant().toEpochMilli())
        today.minusDays(1) -> "Yesterday"
        else -> formatFullDate(date.atStartOfDay(txnZone).toInstant().toEpochMilli())
    }
    Row(
        Modifier
            .fillMaxWidth()
            .background(MmColors.background)
            .padding(horizontal = MmSpacing.lg, vertical = MmSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MmType.label,
            fontWeight = FontWeight.SemiBold,
            color = MmColors.textSecondary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (dayNet != 0L) {
            Text(
                (if (dayNet < 0) "−" else "+") + MoneyFormat.rupeesNoDecimals(Money(kotlin.math.abs(dayNet))),
                style = MmType.caption,
                fontWeight = FontWeight.SemiBold,
                color = if (dayNet < 0) MmColors.expense else MmColors.income
            )
        }
    }
}

/** Compact summary of what is currently visible, with no inferred trend. */
@Composable
private fun InViewSummary(income: Long, expense: Long, modifier: Modifier = Modifier) {
    val net = income - expense
    val netTint = if (net >= 0L) MmColors.income else MmColors.expense
    val safeIncome = income.coerceAtLeast(0L)
    val safeExpense = expense.coerceAtLeast(0L)
    val total = (safeIncome + safeExpense).coerceAtLeast(1L)
    val incomeFraction by animateFloatAsState(
        targetValue = safeIncome.toFloat() / total.toFloat(),
        animationSpec = tween(650),
        label = "transactionIncomeShare"
    )
    val incomeTint = MmColors.income
    val expenseTint = MmColors.expense
    val trackTint = MmColors.outline.copy(alpha = 0.26f)
    // One quiet strip, not a second dashboard. The ledger below is the point of this screen;
    // the summary only needs to answer "what do these rows add up to?" while scrolling.
    Column(
        modifier.fillMaxWidth().testTag("transactions.summary")
            .padding(horizontal = MmSpacing.lg, vertical = MmSpacing.xs)
            // The page source excludes this whole surface while recording, so its live blur
            // follows ledger content without reflecting old routes or its own labels.
            .mmLiquidGlass(cornerRadius = 22.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "NET FLOW · ${if (income == 0L && expense == 0L) "NO MOVEMENT" else "VISIBLE"}",
                    style = MmType.caption.copy(fontSize = 11.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.SemiBold),
                    color = MmColors.textTertiary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    (if (net < 0L) "−" else "+") + MoneyFormat.rupeesNoDecimals(Money(kotlin.math.abs(net))),
                    style = MmType.amountLarge.copy(fontSize = 23.sp),
                    color = netTint,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                InlineTotal("Income", income, incomeTint)
                InlineTotal("Spent", -expense, expenseTint)
            }
        }
        Canvas(Modifier.fillMaxWidth().height(5.dp)) {
            val radius = CornerRadius(size.height / 2f)
            drawRoundRect(trackTint, cornerRadius = radius)
            if (incomeFraction > 0f) {
                drawRoundRect(
                    color = incomeTint,
                    size = Size(size.width * incomeFraction, size.height),
                    cornerRadius = radius
                )
            }
            if (incomeFraction < 1f) {
                drawRoundRect(
                    color = expenseTint,
                    topLeft = Offset(size.width * incomeFraction, 0f),
                    size = Size(size.width * (1f - incomeFraction), size.height),
                    cornerRadius = radius
                )
            }
        }
    }
}

@Composable
private fun InlineTotal(label: String, amount: Long, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MmType.caption, color = MmColors.textSecondary, maxLines = 1)
        Text(
            (if (amount < 0L) "−" else "+") + MoneyFormat.rupeesNoDecimals(Money(kotlin.math.abs(amount))),
            style = MmType.caption.copy(fontWeight = FontWeight.SemiBold),
            color = tint,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun TransactionsHeader(
    countText: String,
    onBack: () -> Unit,
    onSort: () -> Unit,
    onFilter: () -> Unit,
    filterActive: Boolean,
    showBack: Boolean = true,
    compact: Boolean = false
) {
    Row(
        Modifier
            .fillMaxWidth()
            .modernTopInsets()
            .padding(horizontal = MmSpacing.md, vertical = MmSpacing.xs)
            .mmFrostTopBar(cornerRadius = 24.dp)
            .padding(start = if (showBack) MmSpacing.sm else MmSpacing.lg, end = MmSpacing.lg, top = MmSpacing.sm, bottom = MmSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showBack) {
            androidx.compose.material.IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MmColors.textPrimary
                )
            }
        }
        Column(Modifier.weight(1f).padding(start = if (showBack) MmSpacing.xs else 0.dp)) {
            AnimatedVisibility(
                visible = !compact,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column {
                    Text("Transactions", style = MmType.screenTitle.copy(fontSize = 28.sp, lineHeight = 34.sp), color = MmColors.textPrimary)
                    Text(countText, style = MmType.caption, color = MmColors.textSecondary)
                }
            }
        }
        TransactionsHeaderAction(
            icon = Icons.Filled.NorthEast,
            contentDescription = "Sort transactions",
            onClick = onSort
        )
        Spacer(Modifier.width(MmSpacing.sm))
        TransactionsHeaderAction(
            icon = Icons.Filled.FilterList,
            contentDescription = "Filter transactions",
            onClick = onFilter,
            badge = filterActive
        )
    }
}

@Composable
private fun TransactionsHeaderAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    badge: Boolean = false
) {
    Box {
        androidx.compose.material.IconButton(
            onClick = onClick,
            modifier = Modifier.size(MmSpacing.touchTarget)
        ) {
            Icon(
                icon,
                contentDescription = contentDescription,
                tint = MmColors.textPrimary,
                modifier = Modifier.size(21.dp)
            )
        }
        if (badge) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 8.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MmColors.warning)
            )
        }
    }
}

@Composable
private fun TransactionFilterSheet(
    initial: TxnFilters,
    categories: List<MmOption>,
    accounts: List<MmOption>,
    allRows: List<TransactionEntity>,
    query: String,
    categorySearchNames: Map<Long, String>,
    accountSearchNames: Map<Long, String>,
    appliedCount: Int,
    /** Account records behind the names, needed to resolve both sides of a logical transfer. */
    accountDetails: Map<Long, com.moneymanager.app.data.local.entity.AccountEntity>,
    onDismiss: () -> Unit,
    onApply: (TxnFilters) -> Unit
) {
    var draft by remember(initial) { mutableStateOf(initial) }
    var datePreset by remember(initial) {
        mutableStateOf(mmPresetForRange(initial.fromEpoch, initial.toEpoch))
    }

    // The footer's count is the result of the draft, not the currently applied filters, so
    // changing a control gives immediate feedback before Apply is pressed.
    val draftCount by produceState(
        initialValue = appliedCount,
        draft, allRows, query, categorySearchNames, accountSearchNames, accountDetails
    ) {
        value = withContext(Dispatchers.Default) {
            // The preview must answer the same question as the screen: how many user-visible
            // items match? A linked OUT/IN pair is one transfer; its fee is another expense.
            logicalTransactionPreviewCount(
                rows = allRows,
                filters = draft,
                query = query,
                categorySearchNames = categorySearchNames,
                accountSearchNames = accountSearchNames,
                accounts = accountDetails
            )
        }
    }

    MmBottomSheet(
        title = "Filter transactions",
        subtitle = when (draftCount) {
            0 -> "No transactions match yet"
            1 -> "1 transaction matches"
            else -> "$draftCount transactions match"
        },
        onDismiss = onDismiss,
        footer = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MmSpacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MmTextButton(
                    text = "Reset",
                    onClick = {
                        draft = TxnFilters()
                        datePreset = MmDateRangePreset.ALL
                    },
                    modifier = Modifier.weight(1f),
                    contentColor = MmColors.textSecondary
                )
                MmPrimaryButton(
                    text = if (draftCount == 1) "Show 1" else "Show $draftCount",
                    onClick = { onApply(draft) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    ) {
        MmFilterSection("Type") {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm)
            ) {
                TxnTypeFilter.entries.forEach { option ->
                    MmChip(
                        label = option.label,
                        selected = draft.type == option,
                        onClick = { draft = draft.copy(type = option) }
                    )
                }
            }
        }

        Spacer(Modifier.height(MmSpacing.lg))
        MmFilterSection("Category & account") {
            MmInlinePickerField(
                label = "Category",
                value = categories.firstOrNull { it.id == draft.categoryId }?.label.orEmpty(),
                placeholder = "Any category",
                options = categories,
                selectedId = draft.categoryId,
                allowNone = true,
                noneLabel = "Any category",
                onSelect = { draft = draft.copy(categoryId = it) }
            )
            Spacer(Modifier.height(MmSpacing.md))
            MmInlinePickerField(
                label = "Account",
                value = accounts.firstOrNull { it.id == draft.accountId }?.label.orEmpty(),
                placeholder = "Any account",
                options = accounts,
                selectedId = draft.accountId,
                allowNone = true,
                noneLabel = "Any account",
                onSelect = { draft = draft.copy(accountId = it) }
            )
        }

        Spacer(Modifier.height(MmSpacing.lg))
        MmFilterSection("Date range") {
            MmDatePresetChips(
                selected = datePreset,
                onSelect = { preset ->
                    datePreset = preset
                    if (preset != MmDateRangePreset.CUSTOM) {
                        val (from, to) = mmDateRangeForPreset(preset)
                        draft = draft.copy(fromEpoch = from, toEpoch = to)
                    }
                }
            )
            if (datePreset == MmDateRangePreset.CUSTOM) {
                Spacer(Modifier.height(MmSpacing.md))
                MmDateField(
                    label = "From",
                    epochMillis = draft.fromEpoch,
                    onChange = {
                        datePreset = MmDateRangePreset.CUSTOM
                        draft = draft.copy(fromEpoch = it)
                    }
                )
                Spacer(Modifier.height(MmSpacing.md))
                MmDateField(
                    label = "To",
                    epochMillis = draft.toEpoch,
                    onChange = {
                        datePreset = MmDateRangePreset.CUSTOM
                        draft = draft.copy(toEpoch = it)
                    }
                )
            }
        }

        Spacer(Modifier.height(MmSpacing.lg))
        MmFilterSection("Amount") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                Box(Modifier.weight(1f)) {
                    MmAmountField(
                        value = draft.minAmount,
                        onValueChange = { draft = draft.copy(minAmount = it) },
                        label = "Min amount"
                    )
                }
                Box(Modifier.weight(1f)) {
                    MmAmountField(
                        value = draft.maxAmount,
                        onValueChange = { draft = draft.copy(maxAmount = it) },
                        label = "Max amount"
                    )
                }
            }
        }
        Spacer(Modifier.height(MmSpacing.sm))
    }
}

private fun accountName(accountId: Long, accounts: Map<Long, com.moneymanager.app.data.local.entity.AccountEntity>): String =
    accounts[accountId]?.let { it.nickname.ifBlank { it.institutionName } } ?: "Account #$accountId"

private fun entryTitle(entry: TransactionListEntry, accounts: Map<Long, com.moneymanager.app.data.local.entity.AccountEntity>): String = when (entry) {
    is TransactionListEntry.Single -> entry.txn.merchantReceiverSender ?: entry.txn.rawCategoryName ?: ""
    is TransactionListEntry.Transfer -> {
        val from = accountName(entry.transfer.fromAccountId, accounts)
        val to = accountName(entry.transfer.toAccountId, accounts)
        "$from $to Transfer"
    }
}

private fun entryAmountAbs(entry: TransactionListEntry): Long = when (entry) {
    is TransactionListEntry.Single -> kotlin.math.abs(entry.txn.creditMinorUnits - entry.txn.debitMinorUnits)
    is TransactionListEntry.Transfer -> kotlin.math.abs(entry.transfer.amountMinorUnits)
}

/** Shared by the global list and its filter sheet so both count one logical transfer. */
internal fun logicalTransactionPreviewCount(
    rows: List<TransactionEntity>,
    filters: TxnFilters,
    query: String,
    categorySearchNames: Map<Long, String>,
    accountSearchNames: Map<Long, String>,
    accounts: Map<Long, com.moneymanager.app.data.local.entity.AccountEntity>
): Int = collapseLinkedTransfers(rows).count { entry ->
    entryMatchesQuery(entry, query, categorySearchNames, accountSearchNames, accounts) &&
        matchesEntryFilters(entry, filters, accounts)
}

internal fun entryMatchesQuery(
    entry: TransactionListEntry,
    query: String,
    categorySearchNames: Map<Long, String>,
    accountSearchNames: Map<Long, String>,
    accounts: Map<Long, com.moneymanager.app.data.local.entity.AccountEntity>
): Boolean {
    val q = query.trim()
    if (q.isBlank()) return true
    return when (entry) {
        is TransactionListEntry.Single -> txnMatchesQuery(entry.txn, query, categorySearchNames, accountSearchNames)
        is TransactionListEntry.Transfer -> {
            val t = entry.transfer
            val hay = listOfNotNull(
                accountSearchNames[t.fromAccountId], accountSearchNames[t.toAccountId],
                accountName(t.fromAccountId, accounts), accountName(t.toAccountId, accounts),
                t.notes, t.outgoing.merchantReceiverSender, t.incoming.merchantReceiverSender,
                t.outgoing.rawCategoryName, t.incoming.rawCategoryName,
                "transfer"
            ).joinToString(" ")
            hay.contains(q, ignoreCase = true) || amountMatchesQueryAmount(t.amountMinorUnits, q)
        }
    }
}

private fun amountMatchesQueryAmount(amountMinorUnits: Long, query: String): Boolean {
    val cleaned = query.trim().replace("₹", "").replace(",", "").replace(" ", "")
    if (!cleaned.matches(Regex("\\d+(\\.\\d{1,2})?"))) return false
    val target = runCatching { (cleaned.toBigDecimal() * java.math.BigDecimal(100)).longValueExact() }.getOrNull() ?: return false
    val tolerance = (target / 20L).coerceAtLeast(2_500L).coerceAtMost(50_000L)
    val actual = kotlin.math.abs(amountMinorUnits)
    return kotlin.math.abs(actual - target) <= tolerance
}

internal fun matchesEntryFilters(
    entry: TransactionListEntry,
    filters: TxnFilters,
    accounts: Map<Long, com.moneymanager.app.data.local.entity.AccountEntity>
): Boolean {
    return when (entry) {
        is TransactionListEntry.Single -> matchesTransactionFilters(entry.txn, filters)
        is TransactionListEntry.Transfer -> {
            val t = entry.transfer
            if (filters.accountId != null && t.fromAccountId != filters.accountId && t.toAccountId != filters.accountId) return false
            if (filters.type != TxnTypeFilter.ALL && filters.type != TxnTypeFilter.TRANSFER) return false
            val date = Instant.ofEpochMilli(t.occurredAtEpochMillis).atZone(txnZone).toLocalDate()
            val matchesFrom = filters.fromEpoch?.let { !date.isBefore(Instant.ofEpochMilli(it).atZone(txnZone).toLocalDate()) } ?: true
            val matchesTo = filters.toEpoch?.let { !date.isAfter(Instant.ofEpochMilli(it).atZone(txnZone).toLocalDate()) } ?: true
            if (!matchesFrom || !matchesTo) return false
            val amount = Money(t.amountMinorUnits).toBigDecimal().abs()
            val min = filters.minAmount.toBigDecimalOrNull()
            val max = filters.maxAmount.toBigDecimalOrNull()
            if (min != null && amount < min) return false
            if (max != null && amount > max) return false
            if (filters.categoryId != null) return false
            if (filters.reimbursableOnly || filters.pendingReimbursementOnly) return false
            true
        }
    }
}

private fun txnMatchesQuery(
    txn: TransactionEntity,
    query: String,
    categoryNames: Map<Long, String>,
    accountNames: Map<Long, String>
): Boolean {
    val normalizedQuery = query.trim()
    if (normalizedQuery.isBlank()) return true
    val haystack = listOfNotNull(
        txn.merchantReceiverSender, txn.rawCategoryName,
        txn.categoryId?.let { categoryNames[it] },
        txn.notes, txn.rawPaymentType, accountNames[txn.accountId]
    ).joinToString(" ")
    return haystack.contains(normalizedQuery, ignoreCase = true) ||
        matchesAmountQuery(txn, normalizedQuery)
}

internal fun matchesTransactionFilters(txn: TransactionEntity, f: TxnFilters): Boolean {
    val displayClass = TransactionDisplayClassifier.classify(txn)
    when (f.type) {
        TxnTypeFilter.ALL -> Unit
        TxnTypeFilter.EXPENSE ->
            if (!TransactionDisplayClassifier.isSpending(displayClass)) return false
        TxnTypeFilter.INCOME ->
            if (!TransactionDisplayClassifier.isIncome(displayClass)) return false
        TxnTypeFilter.NOT_A_SPEND ->
            if (displayClass != TransactionDisplayClass.NOT_A_SPEND) return false
        TxnTypeFilter.TRANSFER ->
            if (displayClass != TransactionDisplayClass.TRANSFER) return false
    }
    f.categoryId?.let { if (txn.categoryId != it) return false }
    f.accountId?.let { if (txn.accountId != it) return false }
    val date = Instant.ofEpochMilli(txn.occurredAtEpochMillis).atZone(txnZone).toLocalDate()
    f.fromEpoch?.let {
        if (date.isBefore(Instant.ofEpochMilli(it).atZone(txnZone).toLocalDate())) return false
    }
    f.toEpoch?.let {
        if (date.isAfter(Instant.ofEpochMilli(it).atZone(txnZone).toLocalDate())) return false
    }
    val amount = kotlin.math.abs(txn.creditMinorUnits - txn.debitMinorUnits)
    parseMinorAmount(f.minAmount)?.let { if (amount < it) return false }
    parseMinorAmount(f.maxAmount)?.let { if (amount > it) return false }
    if (f.reimbursableOnly && !txn.reimbursable) return false
    if (f.pendingReimbursementOnly && !(txn.reimbursable && !txn.reimbursed)) return false
    return true
}

private fun parseMinorAmount(value: String): Long? = value.trim().takeIf { it.isNotEmpty() }?.let {
    runCatching {
        (it.replace("₹", "").replace(",", "").replace(" ", "").toBigDecimal() *
            java.math.BigDecimal(100)).longValueExact()
    }.getOrNull()
}

/** Amount queries use a bounded ±5% window (minimum ₹25, maximum ₹500) in both search surfaces. */
private fun matchesAmountQuery(txn: TransactionEntity, query: String): Boolean {
    val cleaned = query.trim().replace("₹", "").replace(",", "").replace(" ", "")
    if (!cleaned.matches(Regex("\\d+(\\.\\d{1,2})?"))) return false
    val target = runCatching {
        (cleaned.toBigDecimal() * java.math.BigDecimal(100)).longValueExact()
    }.getOrNull() ?: return false
    val tolerance = (target / 20L).coerceAtLeast(2_500L).coerceAtMost(50_000L)
    val actual = kotlin.math.abs(txn.debitMinorUnits - txn.creditMinorUnits)
    return kotlin.math.abs(actual - target) <= tolerance
}
