package com.moneymanager.app.ui.screens.dashboard

import com.moneymanager.app.ui.components.mmSquircle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moneymanager.app.data.local.dao.CategoryTotal
import com.moneymanager.app.domain.model.Money
import com.moneymanager.app.domain.reporting.TransactionDisplayClass
import com.moneymanager.app.domain.reporting.TransactionDisplayClassifier
import com.moneymanager.app.domain.reporting.TransactionListEntry
import com.moneymanager.app.domain.reporting.collapseLinkedTransfers
import com.moneymanager.app.ui.components.MmTransferRow
import com.moneymanager.app.ui.components.MmPrimaryButton
import com.moneymanager.app.ui.components.MmTextButton
import com.moneymanager.app.ui.components.MmAnimatedAmount
import com.moneymanager.app.ui.components.MmCard
import com.moneymanager.app.ui.components.MmMetricCard
import com.moneymanager.app.ui.components.MmChip
import com.moneymanager.app.ui.components.MmDateField
import com.moneymanager.app.ui.components.MmDatePresetChips
import com.moneymanager.app.ui.components.MmDateRangePreset
import com.moneymanager.app.ui.components.MmEmptyState
import com.moneymanager.app.ui.components.MmIconBadge
import com.moneymanager.app.ui.components.MmLegendDot
import com.moneymanager.app.ui.components.MmLoadingState
import com.moneymanager.app.ui.components.MmProgressBar
import com.moneymanager.app.ui.components.MmSearchField
import com.moneymanager.app.ui.components.MmSectionHeader
import com.moneymanager.app.ui.components.MmTransactionRow
import com.moneymanager.app.ui.components.mmDateRangeForPreset
import com.moneymanager.app.ui.components.mmPresetForRange
import com.moneymanager.app.ui.components.modernTopInsets
import com.moneymanager.app.ui.components.LocalDockContentPadding
import com.moneymanager.app.ui.components.DonutChartMath
import com.moneymanager.app.ui.components.MoneyFormat
import com.moneymanager.app.ui.components.mmCategoryTint
import com.moneymanager.app.ui.components.pressableClick
import com.moneymanager.app.ui.components.revealOnAppear
import com.moneymanager.app.ui.home.HomePreferences
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmShape
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import com.moneymanager.app.ui.dashboard.DashboardBreakdownKind
import com.moneymanager.app.ui.dashboard.DashboardUiState
import com.moneymanager.app.ui.dashboard.DashboardViewModel
import com.moneymanager.app.ui.settings.SettingsEntryPoint

private val dashboardZone: ZoneId = ZoneId.of("Asia/Kolkata")

private enum class RecentTypeFilter(val label: String) {
    ALL("All"),
    EXPENSE("Spending"),
    INCOME("Income"),
    NOT_A_SPEND("Not a spend"),
    TRANSFER("Transfer")
}

@Composable
fun DashboardScreen(
    onOpenMore: () -> Unit,
    onSeeAllTransactions: () -> Unit,
    onSeeAllSpendAreas: () -> Unit,
    onSeeAllBills: () -> Unit,
    onImportPrompt: () -> Unit,
    onOpenBudget: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onAddAccountIncome: () -> Unit = {},
    onAddAccountSpend: () -> Unit = {},
    onAddCashIncome: () -> Unit = {},
    onAddCashSpend: () -> Unit = {},
    onOpenCash: () -> Unit = {},
    onTransactionClick: (Long) -> Unit = {},
    onOpenBreakdown: (DashboardBreakdownKind) -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    // Render the hero + a lightweight loader until the first real snapshot arrives, so a
    // returning user never sees a frame of the "start here" empty state (or ₹0 balances) right
    // after unlocking. Once loaded, the state streams in without a second flash.
    val state = uiState
    if (state == null) {
        Column(
            Modifier
                .fillMaxSize()
                .background(MmColors.background)
                .modernTopInsets()
        ) {
            MmLoadingState(text = "Opening your ledger…", modifier = Modifier.fillMaxSize())
        }
        return
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val homePreferences = remember {
        dagger.hilt.android.EntryPointAccessors.fromApplication(
            context.applicationContext,
            com.moneymanager.app.ui.settings.SettingsEntryPoint::class.java
        ).homePreferences()
    }
    val hideAmounts by homePreferences.hideAmounts.collectAsState()
    var filterOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var typeFilter by rememberSaveable { mutableStateOf(RecentTypeFilter.ALL.name) }
    var fromEpoch by rememberSaveable { mutableStateOf<Long?>(null) }
    var toEpoch by rememberSaveable { mutableStateOf<Long?>(null) }
    var customDateMode by rememberSaveable { mutableStateOf(false) }

    val activeType = RecentTypeFilter.valueOf(typeFilter)
    val accountNames = remember(state.accounts) { state.accounts.associate { it.id to it.nickname.ifBlank { it.institutionName } } }
    val filteredRecent = remember(state.recentTransactions, query, typeFilter, fromEpoch, toEpoch, accountNames) {
        collapseLinkedTransfers(state.recentTransactions).take(10).filter { entry ->
            when (entry) {
                is TransactionListEntry.Single -> {
                    val txn = entry.txn
                    val haystack = listOfNotNull(
                        txn.merchantReceiverSender, txn.rawCategoryName, txn.notes, txn.rawPaymentType,
                        accountNames[txn.accountId]
                    ).joinToString(" ")
                    val matchesQuery = query.isBlank() || haystack.contains(query.trim(), ignoreCase = true)
                    val displayClass = TransactionDisplayClassifier.classify(txn)
                    val matchesType = when (activeType) {
                        RecentTypeFilter.ALL -> true
                        RecentTypeFilter.EXPENSE -> TransactionDisplayClassifier.isSpending(displayClass)
                        RecentTypeFilter.INCOME -> TransactionDisplayClassifier.isIncome(displayClass)
                        RecentTypeFilter.NOT_A_SPEND -> displayClass == TransactionDisplayClass.NOT_A_SPEND
                        RecentTypeFilter.TRANSFER -> displayClass == TransactionDisplayClass.TRANSFER
                    }
                    val date = Instant.ofEpochMilli(txn.occurredAtEpochMillis).atZone(dashboardZone).toLocalDate()
                    val matchesFrom = fromEpoch?.let { !date.isBefore(Instant.ofEpochMilli(it).atZone(dashboardZone).toLocalDate()) } ?: true
                    val matchesTo = toEpoch?.let { !date.isAfter(Instant.ofEpochMilli(it).atZone(dashboardZone).toLocalDate()) } ?: true
                    matchesQuery && matchesType && matchesFrom && matchesTo
                }
                is TransactionListEntry.Transfer -> {
                    val t = entry.transfer
                    val haystack = listOfNotNull(
                        accountNames[t.fromAccountId], accountNames[t.toAccountId], t.notes, "transfer"
                    ).joinToString(" ")
                    val matchesQuery = query.isBlank() || haystack.contains(query.trim(), ignoreCase = true)
                    val matchesType = activeType == RecentTypeFilter.ALL || activeType == RecentTypeFilter.TRANSFER
                    val date = Instant.ofEpochMilli(t.occurredAtEpochMillis).atZone(dashboardZone).toLocalDate()
                    val matchesFrom = fromEpoch?.let { !date.isBefore(Instant.ofEpochMilli(it).atZone(dashboardZone).toLocalDate()) } ?: true
                    val matchesTo = toEpoch?.let { !date.isAfter(Instant.ofEpochMilli(it).atZone(dashboardZone).toLocalDate()) } ?: true
                    matchesQuery && matchesType && matchesFrom && matchesTo
                }
            }
        }
    }
    val anyFilterActive = query.isBlank().not() || activeType != RecentTypeFilter.ALL || fromEpoch != null || toEpoch != null

    // The safe top inset (status bar + display cutout) is applied exactly once on this list,
    // so the page background extends edge-to-edge behind the transparent status bar while the
    // financial overview starts directly below the system icons. No greeting or date header.
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MmColors.background)
            .modernTopInsets()
            .testTag("screen.dashboard"),
        contentPadding = PaddingValues(
            bottom = LocalDockContentPadding.current.takeIf { it > 0.dp } ?: MmSpacing.md
        )
    ) {
            item {
                BalanceHeroCard(
                    state = state,
                    hideAmounts = hideAmounts,
                    onToggleVisibility = { homePreferences.setHideAmounts(!hideAmounts) },
                    onOpenBreakdown = { onOpenBreakdown(DashboardBreakdownKind.NET_WORTH) },
                    modifier = Modifier.revealOnAppear(index = 0)
                )
            }

            item {
                MonthSummaryCards(
                    state = state,
                    hideAmounts = hideAmounts,
                    onOpenSpent = { onOpenBreakdown(DashboardBreakdownKind.SPENT) },
                    onOpenIncome = { onOpenBreakdown(DashboardBreakdownKind.INCOME) }
                )
            }

            if (!state.hasAnyData) {
                item {
                    MmCard(modifier = Modifier.padding(horizontal = MmSpacing.lg, vertical = MmSpacing.sm)) {
                        MmEmptyState(
                            icon = Icons.Filled.Upload,
                            title = "Your finances start here",
                            message = "Import a statement or add your first transaction to see real numbers.",
                            actionLabel = "Import statement",
                            onAction = onImportPrompt,
                            compact = true
                        )
                    }
                }
            }

            item {
                BudgetCard(
                    state = state,
                    onOpenBudget = onOpenBudget,
                    hideAmounts = hideAmounts,
                    modifier = Modifier.revealOnAppear(index = 1)
                )
            }

            item {
                SectionBlock(
                    title = "Spend summary",
                    subtitle = if (state.monthSpend.minorUnits != 0L)
                        "This month · ${MoneyFormat.rupeesNoDecimals(state.monthSpend)}" else null,
                    actionLabel = "See all",
                    onAction = onSeeAllSpendAreas
                ) {
                    if (state.topCategoryTotals.isEmpty()) {
                        MmEmptyState(
                            icon = Icons.Filled.PieChart,
                            title = "No spending this month",
                            message = "Your category breakdown appears here once you spend."
                        )
                    } else {
                        SpendingBreakdown(
                            rows = state.topCategoryTotals,
                            categoryNames = state.categoryNames,
                            monthSpend = state.monthSpend
                        )
                    }
                }
            }

            item {
                SectionBlock(
                    title = "Latest transactions",
                    subtitle = if (anyFilterActive) "${filteredRecent.size} match your filter" else "Your most recent activity",
                    actionLabel = "See all",
                    onAction = onSeeAllTransactions,
                    contentContainer = false,
                    // Search and filter live where they act: on the recent-activity header.
                    headerTrailing = {
                        CircleAction(Icons.Filled.Search, "Search", onClick = onOpenSearch)
                        Spacer(Modifier.width(MmSpacing.sm))
                        CircleAction(
                            Icons.Filled.FilterList,
                            if (filterOpen) "Hide transaction filters" else "Filter transactions",
                            onClick = { filterOpen = !filterOpen },
                            badge = anyFilterActive
                        )
                    }
                ) {
                    AnimatedVisibility(
                        visible = filterOpen,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        RecentTransactionFilterPanel(
                            query = query,
                            onQueryChange = { query = it },
                            activeType = activeType,
                            onTypeSelect = { typeFilter = it.name },
                            fromEpoch = fromEpoch,
                            toEpoch = toEpoch,
                            customDateMode = customDateMode,
                            onCustomDateModeChange = { customDateMode = it },
                            onDateRange = { from, to ->
                                fromEpoch = from
                                toEpoch = to
                            },
                            resultCount = filteredRecent.size,
                            onClear = {
                                query = ""
                                typeFilter = RecentTypeFilter.ALL.name
                                fromEpoch = null
                                toEpoch = null
                                customDateMode = false
                            },
                            onDone = { filterOpen = false }
                        )
                        Spacer(Modifier.height(MmSpacing.sm))
                    }
                    if (filteredRecent.isEmpty()) {
                        MmEmptyState(
                            icon = Icons.AutoMirrored.Filled.ReceiptLong,
                            title = if (state.recentTransactions.isEmpty()) "No transactions yet" else "Nothing matches",
                            message = if (state.recentTransactions.isEmpty())
                                "Add a transaction to start tracking your spending."
                            else
                                "Try clearing the filter to see more.",
                            actionLabel = if (anyFilterActive) "Clear filter" else null,
                            onAction = if (anyFilterActive) {
                                {
                                    query = ""; typeFilter = RecentTypeFilter.ALL.name
                                    fromEpoch = null; toEpoch = null
                                    customDateMode = false
                                }
                            } else null
                        )
                    } else {
                        filteredRecent.forEachIndexed { index, entry ->
                            when (entry) {
                                is TransactionListEntry.Single -> MmTransactionRow(
                                    txn = entry.txn,
                                    onClick = { onTransactionClick(entry.txn.id) },
                                    showDivider = index != filteredRecent.lastIndex,
                                    hideAmounts = hideAmounts
                                )
                                is TransactionListEntry.Transfer -> MmTransferRow(
                                    transfer = entry.transfer,
                                    fromName = accountNames[entry.transfer.fromAccountId] ?: "Account #${entry.transfer.fromAccountId}",
                                    toName = accountNames[entry.transfer.toAccountId] ?: "Account #${entry.transfer.toAccountId}",
                                    onClick = { onTransactionClick(entry.transfer.canonicalId) },
                                    hideAmounts = hideAmounts,
                                    groupPosition = com.moneymanager.app.ui.components.MmGroupPosition.SINGLE
                                )
                            }
                        }
                    }
                }
            }

            item {
                CashWalletCard(
                    balance = state.cashBalance,
                    spend = state.cashSpend,
                    withdrawn = state.cashWithdrawn,
                    hidden = hideAmounts,
                    onClick = onOpenCash
                )
            }
    }

}

/**
 * Compact filter tray inside the "Latest transactions" section. It uses labels and chips
 * rather than a card, so it reads as part of the section it filters instead of a floating
 * panel inside it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecentTransactionFilterPanel(
    query: String,
    onQueryChange: (String) -> Unit,
    activeType: RecentTypeFilter,
    onTypeSelect: (RecentTypeFilter) -> Unit,
    fromEpoch: Long?,
    toEpoch: Long?,
    customDateMode: Boolean,
    onCustomDateModeChange: (Boolean) -> Unit,
    onDateRange: (Long?, Long?) -> Unit,
    resultCount: Int,
    onClear: () -> Unit,
    onDone: () -> Unit
) {
    val inferredPreset = mmPresetForRange(fromEpoch, toEpoch)
    val preset = if (customDateMode) MmDateRangePreset.CUSTOM else inferredPreset
    Column(Modifier.fillMaxWidth().padding(vertical = MmSpacing.xs)) {
        MmSearchField(
            value = query,
            onValueChange = onQueryChange,
            hint = "Merchant, category or notes"
        )
        Spacer(Modifier.height(MmSpacing.md))
        Text("Type", style = MmType.caption, color = MmColors.textTertiary)
        Spacer(Modifier.height(MmSpacing.xs))
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MmSpacing.xs)
        ) {
            RecentTypeFilter.entries.forEach { option ->
                MmChip(
                    label = option.label,
                    selected = activeType == option,
                    onClick = { onTypeSelect(option) }
                )
            }
        }
        Spacer(Modifier.height(MmSpacing.md))
        Text("Date", style = MmType.caption, color = MmColors.textTertiary)
        Spacer(Modifier.height(MmSpacing.xs))
        MmDatePresetChips(
            selected = preset,
            onSelect = { selected ->
                if (selected == MmDateRangePreset.CUSTOM) {
                    onCustomDateModeChange(true)
                } else {
                    onCustomDateModeChange(false)
                    val (from, to) = mmDateRangeForPreset(selected)
                    onDateRange(from, to)
                }
            }
        )
        if (preset == MmDateRangePreset.CUSTOM) {
            Spacer(Modifier.height(MmSpacing.md))
            MmDateField(
                label = "From",
                epochMillis = fromEpoch,
                onChange = { onDateRange(it, toEpoch) }
            )
            Spacer(Modifier.height(MmSpacing.md))
            MmDateField(
                label = "To",
                epochMillis = toEpoch,
                onChange = { onDateRange(fromEpoch, it) }
            )
        }
        Spacer(Modifier.height(MmSpacing.lg))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
            MmTextButton(
                text = "Clear",
                onClick = onClear,
                modifier = Modifier.weight(1f),
                contentColor = MmColors.textSecondary
            )
            MmPrimaryButton(
                text = if (resultCount == 1) "Show 1" else "Show $resultCount",
                onClick = onDone,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CircleAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    badge: Boolean = false
) {
    Box {
        androidx.compose.material.Surface(
            modifier = Modifier.size(40.dp).clip(CircleShape),
            shape = CircleShape,
            color = MmColors.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, MmColors.outline)
        ) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier.clip(CircleShape).pressableClick(onClick = onClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = contentDescription,
                    tint = MmColors.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (badge) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MmColors.warning)
            )
        }
    }
}

/**
 * The balance hero: a deep graphite card carrying the only number that matters at a glance,
 * with the balance-visibility control and the real breakdown affordance. The surface is
 * deliberately neutral — a faint slate cast and a hairline highlight, never a green wash.
 * The decorative card art is a pure Canvas illustration (no data).
 */
@Composable
private fun BalanceHeroCard(
    state: DashboardUiState,
    hideAmounts: Boolean,
    onToggleVisibility: () -> Unit,
    onOpenBreakdown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val orbitalShift = remember { androidx.compose.animation.core.Animatable(-18f) }
    LaunchedEffect(Unit) {
        orbitalShift.animateTo(12f, animationSpec = tween(durationMillis = 1_450))
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MmSpacing.lg)
            .clip(mmSquircle(32.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        MmColors.surfaceContainerHigh,
                        MmColors.surfaceContainer,
                        MmColors.surface
                    )
                )
            )
            .border(0.6.dp, MmColors.outline.copy(alpha = 0.28f), mmSquircle(32.dp))
            .pressableClick(onClick = onOpenBreakdown)
            .testTag("dashboard.balance")
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            MmColors.brand.copy(alpha = 0.10f),
                            MmColors.brand.copy(alpha = 0.03f),
                            Color.Transparent
                        ),
                        center = Offset(320f, 40f),
                        radius = 420f
                    )
                )
        )
        val heroBrand = MmColors.brand
        Canvas(Modifier.matchParentSize()) {
            val center = Offset(size.width * 0.87f, size.height * 0.46f)
            rotate(orbitalShift.value, pivot = center) {
                for (ring in 0..2) {
                    drawArc(
                        color = heroBrand.copy(alpha = 0.05f + ring * 0.02f),
                        startAngle = 194f,
                        sweepAngle = 138f,
                        useCenter = false,
                        topLeft = Offset(center.x - size.width * (0.20f + ring * 0.035f), center.y - size.height * (0.35f + ring * 0.025f)),
                        size = Size(size.width * (0.40f + ring * 0.07f), size.height * (0.70f + ring * 0.05f)),
                        style = Stroke(width = (1.0f + ring * 0.25f).dp.toPx())
                    )
                }
                drawCircle(
                    color = heroBrand.copy(alpha = 0.55f),
                    radius = 2.5.dp.toPx(),
                    center = Offset(center.x + size.width * 0.14f, center.y - size.height * 0.22f)
                )
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = MmSpacing.xl, vertical = 22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Total balance",
                    style = MmType.label,
                    color = MmColors.textSecondary
                )
                Spacer(Modifier.width(4.dp))
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .pressableClick(onClick = onToggleVisibility),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (hideAmounts) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (hideAmounts) "Show amounts" else "Hide amounts",
                        tint = MmColors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MmColors.surfaceContainerHigh.copy(alpha = 0.72f))
                        .border(1.dp, MmColors.outline.copy(alpha = 0.62f), CircleShape)
                        .pressableClick(onClick = onOpenBreakdown),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.ChevronRight,
                        contentDescription = "Open balance breakdown",
                        tint = MmColors.textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Spacer(Modifier.height(MmSpacing.sm))
            if (hideAmounts) {
                Text(
                    "••••••",
                    style = MmType.amountHero,
                    color = MmColors.textPrimary,
                    maxLines = 1,
                    softWrap = false
                )
            } else {
                MmAnimatedAmount(
                    value = state.netWorth.minorUnits,
                    formatter = { MoneyFormat.rupeesNoDecimals(Money(it)) },
                    style = MmType.amountHero,
                    color = MmColors.textPrimary
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MmColors.brand)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (state.creditCardOutstanding.minorUnits != 0L) {
                        "Net worth · cards outstanding " +
                            if (hideAmounts) "••••" else MoneyFormat.rupeesNoDecimals(state.creditCardOutstanding)
                    } else {
                        "Net worth across your accounts"
                    },
                    style = MmType.caption,
                    color = MmColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Two summary cards for the current month. Both are real numbers from FinancialSummary (the same
 * source as the drill-down screens) and both open that breakdown; there are no invented
 * month-over-month percentages.
 */
@Composable
private fun MonthSummaryCards(
    state: DashboardUiState,
    hideAmounts: Boolean,
    onOpenSpent: () -> Unit,
    onOpenIncome: () -> Unit
) {
    // One neutral surface for the month's two directions instead of two tinted gradient
    // cards. The figures still open their own breakdown; the dashboard just stops reading as a
    // wall of competing tiles.
    MmCard(
        modifier = Modifier.padding(horizontal = MmSpacing.lg, vertical = MmSpacing.md),
        contentPadding = PaddingValues(0.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            MonthSummaryCell(
                label = "Spent",
                amount = state.monthSpend,
                tint = MmColors.expense,
                icon = Icons.AutoMirrored.Filled.CallMade,
                hideAmounts = hideAmounts,
                onClick = onOpenSpent,
                modifier = Modifier.weight(1f)
            )
            Box(
                Modifier
                    .width(0.7.dp)
                    .height(84.dp)
                    .background(MmColors.divider.copy(alpha = 0.8f))
            )
            MonthSummaryCell(
                label = "Income",
                amount = state.monthIncome,
                tint = MmColors.income,
                icon = Icons.AutoMirrored.Filled.CallReceived,
                hideAmounts = hideAmounts,
                onClick = onOpenIncome,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MonthSummaryCell(
    label: String,
    amount: Money,
    tint: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    hideAmounts: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .pressableClick(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 15.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(mmSquircle(10.dp))
                    .background(tint.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(7.dp))
            Text(
                label,
                style = MmType.caption,
                color = MmColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MmColors.textTertiary,
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            if (hideAmounts) "••••" else MoneyFormat.rupeesNoDecimals(amount),
            style = MmType.amountTile.copy(fontSize = 21.sp),
            color = MmColors.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.size(5.dp).clip(CircleShape).background(tint))
            Text(
                if (label == "Spent") "This month · spending" else "This month · received",
                style = MmType.caption,
                color = MmColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
/** Budget ring + remaining summary, or the set-up call to action when no budget exists. */
@Composable
private fun BudgetCard(
    state: DashboardUiState,
    onOpenBudget: () -> Unit,
    hideAmounts: Boolean = false,
    modifier: Modifier = Modifier
) {
    MmCard(modifier = modifier.padding(horizontal = MmSpacing.lg, vertical = MmSpacing.sm)) {
        val hasBudget = state.budget.minorUnits > 0L
        val progress = state.budgetProgress
        val ringColor = when {
            !hasBudget -> MmColors.textTertiary
            progress < 0.75f -> MmColors.income
            progress < 1f -> MmColors.warning
            else -> MmColors.expense
        }
        if (!hasBudget) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(mmSquircle(MmSpacing.radiusRow))
                    .background(MmColors.surfaceMuted)
                    .padding(horizontal = MmSpacing.md, vertical = MmSpacing.md)
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Monthly budget", style = MmType.caption, color = MmColors.textSecondary)
                    Text("Set a monthly budget", style = MmType.sectionTitle, color = MmColors.textPrimary)
                    Text("Track how much is left to spend", style = MmType.caption, color = MmColors.textSecondary)
                }
                MmTextButton(text = "Set up", onClick = onOpenBudget)
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    val animatedProgress by animateFloatAsState(
                        targetValue = progress.coerceIn(0f, 1f),
                        animationSpec = tween(durationMillis = 700),
                        label = "budgetRing"
                    )
                    val trackColor = MmColors.divider
                    Canvas(Modifier.size(76.dp)) {
                        val stroke = 9f
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = animatedProgress * 360f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        "${(progress * 100).toInt()}%",
                        style = MmType.label,
                        fontWeight = FontWeight.Bold,
                        color = ringColor
                    )
                }
                Spacer(Modifier.width(MmSpacing.lg))
                Column(Modifier.weight(1f)) {
                    Text("Monthly budget", style = MmType.caption, color = MmColors.textSecondary)
                    Text(
                        when {
                            progress < 0.75f -> "On track"
                            progress < 1f -> "Nearing your budget"
                            progress < 1.01f -> "Budget reached"
                            else -> "Over budget"
                        },
                        style = MmType.sectionTitle,
                        color = MmColors.textPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    val remaining = state.budget.minorUnits - state.monthSpend.minorUnits
                    Text(
                        if (hideAmounts) "Amounts hidden"
                        else if (remaining >= 0) "${MoneyFormat.rupeesNoDecimals(Money(remaining))} left of ${MoneyFormat.rupeesNoDecimals(state.budget)}"
                        else "${MoneyFormat.rupeesNoDecimals(Money(-remaining))} over ${MoneyFormat.rupeesNoDecimals(state.budget)}",
                        style = MmType.caption,
                        color = MmColors.textSecondary
                    )
                    Spacer(Modifier.height(MmSpacing.sm))
                    MmProgressBar(progress = progress.coerceIn(0f, 1f), color = ringColor)
                }
                IconButton(onClick = onOpenBudget) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = "Open budget", tint = MmColors.textSecondary)
                }
            }
        }
    }
}

/**
 * Swipeable six-month spending history for the home dashboard. Values are sourced
 * from Room-backed month windows and tapping a bar selects that month.
 */
@Composable
private fun SpendingBreakdown(
    rows: List<CategoryTotal>,
    categoryNames: Map<Long, String>,
    monthSpend: Money
) {
    val segments = rows.map { row ->
        val name = categoryNames[row.categoryId] ?: "Uncategorised"
        Triple(mmCategoryTint(name), row.total, name)
    }
    val positiveSegments = segments.filter { it.second > 0L }
    val categoryTotal = positiveSegments.sumOf { it.second }
    val restTotal = (monthSpend.minorUnits - categoryTotal).coerceAtLeast(0L)
    val ringTotal = (categoryTotal + restTotal).coerceAtLeast(1L)
    val chartSegments = buildList {
        addAll(positiveSegments)
        if (restTotal > 0L) add(Triple(MmColors.surfaceMuted, restTotal, "Other"))
    }
    // The donut is constrained by the card width, not a fixed dp size, so it never collides
    // with the card border on smaller screens or when the legend has many entries.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val chartSize = (maxWidth * 0.30f).coerceAtLeast(76.dp).coerceAtMost(108.dp)
        val ringStroke = chartSize * 0.12f
        Row(
            Modifier.fillMaxWidth().padding(horizontal = MmSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(chartSize), contentAlignment = Alignment.Center) {
                val reveal by animateFloatAsState(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 640),
                    label = "categoryDonutReveal"
                )
                Canvas(Modifier.size(chartSize)) {
                    val strokePx = ringStroke.toPx()
                    // Stroke is painted on both sides of the arc path. Inset by half its width
                    // so the outer edge stays inside the canvas and is never clipped.
                    val inset = strokePx / 2f + 1.dp.toPx()
                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                    val arcTopLeft = Offset(inset, inset)
                    var startAngle = -90f
                    chartSegments.forEach { (tint, amount, _) ->
                        val fullSweep = amount.toFloat() / ringTotal.toFloat() * 360f
                        val animatedSweep = fullSweep * reveal
                        val gap = DonutChartMath.gapDegrees(chartSegments.size, animatedSweep)
                        val sweep = DonutChartMath.sweepDegrees(animatedSweep, gap)
                        if (sweep > 0f) {
                            drawArc(
                                color = tint,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                startAngle = startAngle + gap / 2f,
                                sweepAngle = sweep,
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                            )
                        }
                        startAngle += fullSweep
                    }
                }
                val spentText = if (kotlin.math.abs(monthSpend.minorUnits) >= 10_000_000L)
                    MoneyFormat.rupeesCompact(monthSpend)
                else MoneyFormat.rupeesNoDecimals(monthSpend)
                val amountFontSize = when {
                    spentText.length <= 7 -> 11.sp
                    spentText.length <= 10 -> 10.sp
                    else -> 9.sp
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Text(
                        "SPENT",
                        style = MmType.caption.copy(fontSize = 10.sp, letterSpacing = 0.6.sp),
                        color = MmColors.textTertiary
                    )
                    Text(
                        spentText,
                        style = MmType.caption.copy(fontSize = amountFontSize, fontWeight = FontWeight.Bold),
                        color = MmColors.textPrimary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(MmSpacing.md))
            Column(Modifier.weight(1f)) {
                chartSegments.forEachIndexed { index, (tint, amount, name) ->
                    if (index > 0) Spacer(Modifier.height(MmSpacing.sm))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        MmLegendDot(tint)
                        Spacer(Modifier.width(MmSpacing.sm))
                        Text(
                            name,
                            style = MmType.body,
                            color = MmColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(MmSpacing.sm))
                        Text(
                            MoneyFormat.rupeesNoDecimals(Money(amount)),
                            style = MmType.caption,
                            color = MmColors.textSecondary,
                            maxLines = 1
                        )
                        Spacer(Modifier.width(MmSpacing.sm))
                        Text(
                            "${amount * 100L / ringTotal}%",
                            style = MmType.caption,
                            color = MmColors.textTertiary,
                            modifier = Modifier.width(34.dp),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionBlock(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    headerTrailing: (@Composable () -> Unit)? = null,
    contentContainer: Boolean = true,
    content: @Composable () -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = MmSpacing.lg, vertical = MmSpacing.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MmSectionHeader(
                title = title,
                subtitle = subtitle,
                actionLabel = actionLabel,
                onAction = onAction,
                modifier = Modifier.weight(1f)
            )
            if (headerTrailing != null) {
                Spacer(Modifier.width(MmSpacing.sm))
                headerTrailing()
            }
        }
        Spacer(Modifier.height(MmSpacing.sm))
        if (contentContainer) {
            MmCard(contentPadding = PaddingValues(vertical = 6.dp, horizontal = 0.dp)) {
                content()
            }
        } else {
            content()
        }
    }
}

@Composable
private fun CashWalletCard(
    balance: Money,
    spend: Money,
    withdrawn: Money,
    hidden: Boolean = false,
    onClick: () -> Unit
) {
    MmCard(
        modifier = Modifier.padding(horizontal = MmSpacing.lg, vertical = MmSpacing.sm),
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text("Cash wallet", style = MmType.sectionTitle, color = MmColors.textPrimary)
                Text("Your cash on hand · tap to open", style = MmType.caption, color = MmColors.textSecondary)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = "Open cash", tint = MmColors.textSecondary)
        }
        Spacer(Modifier.height(MmSpacing.md))
        Text(
            if (hidden) "••••••" else MoneyFormat.rupeesNoDecimals(balance),
            style = MmType.amountLarge,
            color = MmColors.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(MmSpacing.sm))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm)
        ) {
            CashStatTile("Cash spent", spend, MmColors.expense, Modifier.weight(1f), hidden)
            CashStatTile("Cash in", withdrawn, MmColors.income, Modifier.weight(1f), hidden)
        }
    }
}

@Composable
private fun CashStatTile(
    label: String,
    amount: Money,
    tint: Color,
    modifier: Modifier = Modifier,
    hidden: Boolean = false
) {
    Column(
        modifier
            .clip(mmSquircle(MmSpacing.radiusRow))
            .background(MmColors.surfaceMuted)
            .padding(horizontal = MmSpacing.md, vertical = MmSpacing.sm)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MmLegendDot(tint)
            Spacer(Modifier.width(5.dp))
            Text(label, style = MmType.caption, color = MmColors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(3.dp))
        Text(
            if (hidden) "••••" else MoneyFormat.rupeesNoDecimals(amount),
            style = MmType.amountTile,
            color = MmColors.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
