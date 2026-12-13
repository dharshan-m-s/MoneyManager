package com.moneymanager.app.ui.modern.screens.transactions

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
import com.moneymanager.app.ui.components.MmPickerField
import com.moneymanager.app.ui.components.MmPickerSheet
import com.moneymanager.app.ui.components.MmSearchField
import com.moneymanager.app.ui.components.MmSegmentedControl
import com.moneymanager.app.ui.components.MmSwitchRow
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

private enum class TxnTypeFilter(val label: String) {
    ALL("All"),
    EXPENSE("Spending"),
    INCOME("Income"),
    NOT_A_SPEND("Not a spend"),
    TRANSFER("Transfer")
}

private data class TxnFilters(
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
    val rows: List<TransactionEntity> = emptyList(),
    val incomeMinor: Long = 0L,
    val expenseMinor: Long = 0L,
    val sections: List<Pair<LocalDate, List<TransactionEntity>>> = emptyList(),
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

    // Type has its own always-visible chip row, so it is not repeated here. Every other
    // constraint becomes a token that removes only itself.
    val hasRefinedFilters = filters.categoryId != null || filters.accountId != null ||
        filters.fromEpoch != null || filters.toEpoch != null ||
        filters.minAmount.isNotBlank() || filters.maxAmount.isNotBlank() ||
        filters.reimbursableOnly || filters.pendingReimbursementOnly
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
        if (filters.reimbursableOnly) {
            add(MmActiveFilterChip("Reimbursable") {
                filters = filters.copy(reimbursableOnly = false)
            })
        }
        if (filters.pendingReimbursementOnly) {
            add(MmActiveFilterChip("Pending reimbursement") {
                filters = filters.copy(pendingReimbursementOnly = false)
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
            val searched = rows.filter { txn ->
                txnMatchesQuery(txn, query, searchableCategoryNames, accountSearchNames)
            }
            val filtered = searched.filter { matchesFilters(it, filters) }
            // observeAllTransactions already orders by timestamp and id descending. Keep that
            // database order for the default view instead of sorting the full ledger again.
            val sorted = when (activeSort) {
                TxnSort.NEWEST -> filtered
                TxnSort.OLDEST -> filtered.sortedWith(compareBy<TransactionEntity> { it.occurredAtEpochMillis }.thenBy { it.id })
                TxnSort.HIGHEST -> filtered.sortedWith(compareByDescending<TransactionEntity> { kotlin.math.abs(it.creditMinorUnits - it.debitMinorUnits) }.thenByDescending { it.occurredAtEpochMillis })
                TxnSort.LOWEST -> filtered.sortedWith(compareBy<TransactionEntity> { kotlin.math.abs(it.creditMinorUnits - it.debitMinorUnits) }.thenByDescending { it.occurredAtEpochMillis })
                TxnSort.NAME_AZ -> filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { txn: TransactionEntity -> txn.merchantReceiverSender ?: txn.rawCategoryName ?: "" }.thenByDescending { it.occurredAtEpochMillis })
                TxnSort.NAME_ZA -> filtered.sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { txn: TransactionEntity -> txn.merchantReceiverSender ?: txn.rawCategoryName ?: "" }.thenByDescending { it.occurredAtEpochMillis })
            }
            var income = 0L
            var expense = 0L
            sorted.forEach { txn ->
                if (FinancialSummary.isIncomeRow(txn, accountById)) income += FinancialSummary.incomeAmountMinor(txn)
                if (FinancialSummary.isSpendRow(txn, accountById)) expense += FinancialSummary.spendAmountMinor(txn)
            }
            val sections = sorted.groupBy {
                Instant.ofEpochMilli(it.occurredAtEpochMillis).atZone(txnZone).toLocalDate()
            }.toSortedMap(compareByDescending { it }).map { (date, dayRows) -> date to dayRows }
            TxnPresentation(sorted, income, expense, sections, ready = true)
        }
    }
    val visibleRows = presentation.rows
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
            if (presentation.ready && visibleRows.isEmpty()) {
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
                            list.sumOf { txn ->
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
                            list.forEachIndexed { index, txn ->
                                val position = when {
                                    list.size == 1 -> MmGroupPosition.SINGLE
                                    index == 0 -> MmGroupPosition.TOP
                                    index == list.lastIndex -> MmGroupPosition.BOTTOM
                                    else -> MmGroupPosition.MIDDLE
                                }
                                MmTransactionRow(
                                    txn = txn,
                                    onClick = { onTransactionClick(txn.id) },
                                    showDivider = false,
                                    groupPosition = position
                                )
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
            subtitle = if (presentation.ready) "${visibleRows.size} of ${rows.size} transactions" else "Preparing ledger",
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
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = MmSpacing.screen, vertical = MmSpacing.xs),
                        horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm)
                    ) {
                        TxnTypeFilter.entries.forEach { option ->
                            MmChip(
                                label = option.label,
                                selected = filters.type == option,
                                onClick = { filters = filters.copy(type = option) }
                            )
                        }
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
            if (visibleRows.isNotEmpty()) {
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
            appliedCount = visibleRows.size,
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
    val expenseFraction = 1f - incomeFraction
    val incomeTint = MmColors.income
    val expenseTint = MmColors.expense
    val trackTint = MmColors.outline.copy(alpha = 0.26f)
    Column(
        modifier.fillMaxWidth().testTag("transactions.summary")
            .padding(horizontal = MmSpacing.lg, vertical = MmSpacing.sm)
            // The page source excludes this whole surface while recording, so its live blur
            // follows ledger content without reflecting old routes or its own labels.
            .mmLiquidGlass(cornerRadius = 26.dp)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("NET FLOW", style = MmType.caption.copy(fontSize = 10.sp, letterSpacing = 1.1.sp), color = MmColors.textTertiary, fontWeight = FontWeight.Bold)
                Text(
                    (if (net < 0L) "−" else "+") + MoneyFormat.rupeesNoDecimals(Money(kotlin.math.abs(net))),
                    style = MmType.amountLarge.copy(fontSize = 29.sp),
                    color = netTint,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text("Across the visible transactions", style = MmType.caption, color = MmColors.textSecondary)
            }
            Box(Modifier.size(82.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 9.dp.toPx()
                    val inset = stroke / 2f
                    val ringSize = Size(size.width - stroke, size.height - stroke)
                    val origin = Offset(inset, inset)
                    drawArc(trackTint, -90f, 360f, false, origin, ringSize, style = Stroke(stroke, cap = StrokeCap.Round))
                    if (expenseFraction > 0.001f) {
                        drawArc(expenseTint, -90f + incomeFraction * 360f, expenseFraction * 360f, false, origin, ringSize, style = Stroke(stroke, cap = StrokeCap.Round))
                    }
                    if (incomeFraction > 0.001f) {
                        drawArc(
                            Brush.sweepGradient(listOf(incomeTint.copy(alpha = 0.72f), incomeTint, incomeTint.copy(alpha = 0.72f))),
                            -90f, incomeFraction * 360f, false, origin, ringSize,
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                    }
                }
                Icon(Icons.Filled.NorthEast, contentDescription = "Net flow", tint = netTint, modifier = Modifier.size(22.dp))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SummaryColumn("Income", income, Modifier.weight(1f), tint = MmColors.income, labelColor = MmColors.textSecondary)
            SummaryColumn("Spent", expense, Modifier.weight(1f), tint = MmColors.expense, labelColor = MmColors.textSecondary, showSign = true)
        }
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("FLOW COMPOSITION", style = MmType.caption.copy(fontSize = 9.sp, letterSpacing = 0.9.sp), color = MmColors.textTertiary, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("${(incomeFraction * 100).toInt()}% income", style = MmType.caption, color = MmColors.income)
            }
            Canvas(Modifier.fillMaxWidth().height(7.dp)) {
                val radius = CornerRadius(size.height / 2f)
                drawRoundRect(trackTint, cornerRadius = radius)
                if (incomeFraction > 0f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(incomeTint, incomeTint.copy(alpha = 0.72f))),
                        size = Size(size.width * incomeFraction, size.height),
                        cornerRadius = radius
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryColumn(
    label: String,
    amount: Long,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    labelColor: Color = MmColors.textSecondary,
    showSign: Boolean = false
) {
    Column(modifier) {
        Text(label, style = MmType.caption, color = labelColor, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        val sign = if (showSign && amount < 0L) "−" else ""
        Text(
            sign + MoneyFormat.rupeesNoDecimals(Money(kotlin.math.abs(amount))),
            style = MmType.amountTile,
            color = tint ?: if (amount < 0) MmColors.expense else MmColors.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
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
    onDismiss: () -> Unit,
    onApply: (TxnFilters) -> Unit
) {
    var draft by remember(initial) { mutableStateOf(initial) }
    var datePreset by remember(initial) {
        mutableStateOf(mmPresetForRange(initial.fromEpoch, initial.toEpoch))
    }
    var categorySheet by remember { mutableStateOf(false) }
    var accountSheet by remember { mutableStateOf(false) }

    // The footer's count is the result of the draft, not the currently applied filters, so
    // changing a control gives immediate feedback before Apply is pressed.
    val draftCount by produceState(
        initialValue = appliedCount,
        draft, allRows, query, categorySearchNames, accountSearchNames
    ) {
        value = withContext(Dispatchers.Default) {
            allRows.count { txn ->
                txnMatchesQuery(txn, query, categorySearchNames, accountSearchNames) &&
                    matchesFilters(txn, draft)
            }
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
            MmPickerField(
                label = "Category",
                value = categories.firstOrNull { it.id == draft.categoryId }?.label.orEmpty(),
                placeholder = "Any category",
                onClick = { categorySheet = true }
            )
            Spacer(Modifier.height(MmSpacing.md))
            MmPickerField(
                label = "Account",
                value = accounts.firstOrNull { it.id == draft.accountId }?.label.orEmpty(),
                placeholder = "Any account",
                onClick = { accountSheet = true }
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

        Spacer(Modifier.height(MmSpacing.lg))
        MmFilterSection("Reimbursement") {
            MmSwitchRow(
                title = "Reimbursable only",
                subtitle = "Only transactions marked for reimbursement",
                checked = draft.reimbursableOnly,
                onCheckedChange = { draft = draft.copy(reimbursableOnly = it) }
            )
            MmSwitchRow(
                title = "Pending reimbursement only",
                subtitle = "Marked for reimbursement but not settled yet",
                checked = draft.pendingReimbursementOnly,
                onCheckedChange = { draft = draft.copy(pendingReimbursementOnly = it) }
            )
        }
        Spacer(Modifier.height(MmSpacing.sm))
    }

    if (categorySheet) {
        MmPickerSheet(
            title = "Choose category",
            options = categories,
            selectedId = draft.categoryId,
            onSelect = { option ->
                draft = draft.copy(categoryId = option.id.takeIf { it > 0 })
                categorySheet = false
            },
            onDismiss = { categorySheet = false },
            allowNone = true,
            noneLabel = "Any category"
        )
    }

    if (accountSheet) {
        MmPickerSheet(
            title = "Choose account",
            options = accounts,
            selectedId = draft.accountId,
            onSelect = { option ->
                draft = draft.copy(accountId = option.id.takeIf { it > 0 })
                accountSheet = false
            },
            onDismiss = { accountSheet = false },
            allowNone = true,
            noneLabel = "Any account"
        )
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

private fun matchesFilters(txn: TransactionEntity, f: TxnFilters): Boolean {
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
