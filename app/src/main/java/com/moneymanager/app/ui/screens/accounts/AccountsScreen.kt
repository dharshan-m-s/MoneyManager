package com.moneymanager.app.ui.screens.accounts

import com.moneymanager.app.ui.components.mmSquircle
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Divider
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Payments
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import com.moneymanager.app.data.local.entity.AccountBalanceSource
import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.domain.model.AccountTypeCatalog
import com.moneymanager.app.domain.model.Money
import com.moneymanager.app.ui.accounts.AccountsTab
import com.moneymanager.app.ui.accounts.AccountsViewModel
import com.moneymanager.app.ui.accounts.accountsBackTarget
import com.moneymanager.app.ui.accounts.totalMinorForTab
import com.moneymanager.app.ui.components.MmTextButton
import com.moneymanager.app.ui.components.MmSearchField
import com.moneymanager.app.ui.components.rememberScrollChromeState
import com.moneymanager.app.ui.components.scrollCollapse
import com.moneymanager.app.ui.components.scrollCompactField
import com.moneymanager.app.ui.components.scrollCompactHeight
import com.moneymanager.app.ui.components.scrollCompactPadding
import com.moneymanager.app.ui.components.MmWalletCard
import com.moneymanager.app.ui.components.MmBankLogo
import com.moneymanager.app.ui.components.MmAnimatedAmount
import com.moneymanager.app.ui.components.MmBalancePanel
import com.moneymanager.app.ui.components.mmFrostTopBar
import com.moneymanager.app.ui.components.MmChip
import com.moneymanager.app.ui.components.MmEmptyState
import com.moneymanager.app.ui.components.MmIconBadge
import com.moneymanager.app.ui.components.MmSegmentedControl
import com.moneymanager.app.ui.components.MoneyFormat
import com.moneymanager.app.ui.components.formatDayMonth
import com.moneymanager.app.ui.components.modernTopInsets
import com.moneymanager.app.ui.components.LocalDockContentPadding
import com.moneymanager.app.ui.components.LocalMmGlassEnabled
import com.moneymanager.app.ui.components.LocalMmGlassBackdrop
import com.moneymanager.app.ui.components.rememberVisiblePageGlassBackdrop
import com.moneymanager.app.ui.components.overlayWithoutLayoutSpace
import com.moneymanager.app.ui.components.glass.backdrop.backdrops.layerBackdrop
import com.moneymanager.app.ui.components.glass.backdrop.backdrops.rememberLayerBackdrop
import com.moneymanager.app.ui.components.pressableClick
import com.moneymanager.app.ui.components.pressScale
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmShape
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType

@Composable
fun AccountsScreen(
    onBack: () -> Unit,
    initialTab: AccountsTab = AccountsTab.BANK,
    onAccountClick: (Long) -> Unit = {},
    /** The exact type of the Add button that was pressed. Never routed through a bank form. */
    onAddType: (AccountType) -> Unit = {},
    onAccountSettings: () -> Unit = {},
    onEditAccount: (Long) -> Unit = {},
    onEditCreditCard: (Long) -> Unit = onEditAccount,
    // The dock Add is transaction-only, so the Accounts top bar carries its own add action
    // for accounts and credit cards. Hidden only for embedded/read-only presentations.
    showInlineAdd: Boolean = true,
    viewModel: AccountsViewModel = hiltViewModel()
) {
    val accounts by viewModel.accounts.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(AccountsTab.entries.indexOf(initialTab).coerceAtLeast(0)) }
    var enteredTypeFromAll by rememberSaveable { mutableStateOf(false) }
    var editMode by rememberSaveable { mutableStateOf(false) }
    var showInactive by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val accountsGlassBackdrop = rememberVisiblePageGlassBackdrop()
    val scrollChrome = rememberScrollChromeState(collapseDistance = 132.dp)
    // Thresholds are derived states: reading progress directly in composition recomposed the
    // captured page on every scroll pixel. The boolean only changes at the threshold.
    val overviewExpanded by remember(scrollChrome.progress) {
        derivedStateOf { scrollChrome.progress.value <= 0.015f }
    }
    var accountsHeaderHeightPx by remember { mutableIntStateOf(0) }
    var accountsOverviewHeightPx by remember { mutableIntStateOf(0) }
    // The measured heights shrink on every collapse frame. Feeding raw pixels into the list's
    // contentPadding made each frame re-measure the LazyColumn. Round up to 32dp buckets so
    // geometry only changes a couple of times over the whole collapse and never overlaps.
    val density = androidx.compose.ui.platform.LocalDensity.current
    val headerInsetPx by remember { derivedStateOf { (accountsHeaderHeightPx + 31) / 32 * 32 } }
    val overviewInsetPx by remember { derivedStateOf { (accountsOverviewHeightPx + 31) / 32 * 32 } }
    val accountsHeaderInset = with(density) { headerInsetPx.toDp() }
    val accountsOverviewInset = with(density) { overviewInsetPx.toDp() }
    val tab = AccountsTab.entries[selectedTab]
    // Selecting a type from All is a local drill-down, not a new NavHost destination. Keep it on
    // the back stack until Back has unwound it, including after visiting a detail or editor screen.
    val allTypesBackTarget = accountsBackTarget(tab, enteredTypeFromAll)
    val returnToAllTypes = {
        val target = accountsBackTarget(AccountsTab.entries[selectedTab], enteredTypeFromAll)
        if (target != null) {
            selectedTab = AccountsTab.entries.indexOf(target)
            enteredTypeFromAll = false
            showInactive = false
        }
    }
    BackHandler(enabled = allTypesBackTarget != null, onBack = returnToAllTypes)
    val filtered = accounts.filter { it.accountType in tab.types && !it.deleted }
    val visible = filtered.filter { account ->
        !account.hide && (
            query.isBlank() ||
                account.nickname.contains(query.trim(), ignoreCase = true) ||
                account.institutionName.contains(query.trim(), ignoreCase = true) ||
                account.sourceAccountId.contains(query.trim(), ignoreCase = true)
            )
    }
    val activeAccounts = visible.filter { it.active }
    val inactiveAccounts = visible.filter { !it.active }
    val inactiveView = showInactive && inactiveAccounts.isNotEmpty()
    val shown = if (inactiveView) inactiveAccounts else activeAccounts
    // The overview is scoped to this tab. On ALL, linked children are deduplicated through
    // their parent; on a type tab such as Debit cards, the children are the rows on screen and
    // must be counted directly. The global dashboard has its own FinancialSummary rule.
    val total = totalMinorForTab(accounts, tab, inactiveView)
    val addType = tab.types.firstOrNull()

    Box(
        Modifier.fillMaxSize()
            .testTag("screen.accounts")
    ) {
        Box(Modifier.fillMaxSize().layerBackdrop(accountsGlassBackdrop)) {
            if (tab == AccountsTab.ALL && !inactiveView) {
                ModernAllAccountTypesBrowser(
                    modifier = Modifier.fillMaxSize().nestedScroll(scrollChrome.connection),
                    accounts = accounts,
                    topInset = accountsHeaderInset + accountsOverviewInset + MmSpacing.md,
                    onSelectType = { type ->
                        enteredTypeFromAll = true
                        selectedTab = AccountsTab.entries.indexOf(AccountsTab.forType(type))
                        showInactive = false
                    },
                    onAddType = onAddType
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().nestedScroll(scrollChrome.connection),
                    contentPadding = PaddingValues(
                        start = MmSpacing.screen,
                        top = accountsHeaderInset + MmSpacing.sm + accountsOverviewInset + MmSpacing.md,
                        end = MmSpacing.screen,
                        bottom = LocalDockContentPadding.current.takeIf { it > 0.dp } ?: MmSpacing.xl
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (shown.isEmpty() && tab != AccountsTab.ALL) {
                        item(key = "accounts-empty") {
                            val hasInactive = inactiveAccounts.isNotEmpty()
                            val emptyTitle: String
                            val emptyMessage: String
                            val emptyActionLabel: String?
                            val emptyAction: (() -> Unit)?
                            if (inactiveView) {
                                emptyTitle = "No inactive accounts"
                                emptyMessage = "Accounts you switch off are kept here, out of your live list."
                                emptyActionLabel = null
                                emptyAction = null
                            } else if (hasInactive) {
                                emptyTitle = "No active accounts"
                                emptyMessage = "Your ${inactiveAccounts.size} switched-off " +
                                    "${if (inactiveAccounts.size == 1) "account is" else "accounts are"} " +
                                    "in the Inactive view."
                                emptyActionLabel = "Show inactive"
                                emptyAction = { showInactive = true }
                            } else {
                                emptyTitle = "No ${tab.label.lowercase()} yet"
                                emptyMessage = when (tab) {
                                    AccountsTab.CREDIT_CARDS -> "Add a card to track outstanding, limits and billing cycles."
                                    AccountsTab.DEBIT_CARDS -> "Add a debit card to track spending from a bank account."
                                    AccountsTab.LOANS -> "Add a loan to keep track of what is left to pay."
                                    AccountsTab.WALLETS -> "Add a wallet to track balances."
                                    AccountsTab.PREPAID_CARDS -> "Add a prepaid card to track its balance."
                                    AccountsTab.BANK -> "Add a bank account to track your balance and transactions."
                                    AccountsTab.CASH -> "Add or manage your cash account."
                                    AccountsTab.INVESTMENTS -> "Add an investment account to track it here."
                                    AccountsTab.ALL -> "No accounts found for this selection."
                                }
                                val addType = tab.types.firstOrNull()
                                emptyActionLabel = if (addType != null) {
                                    "Add ${AccountTypeCatalog.info(addType).singularLabel.lowercase()}"
                                } else {
                                    null
                                }
                                emptyAction = if (addType != null) { { onAddType(addType) } } else null
                            }
                            MmEmptyState(
                                icon = tab.icon,
                                title = emptyTitle,
                                message = emptyMessage,
                                actionLabel = emptyActionLabel,
                                onAction = emptyAction
                            )
                        }
                    } else {
                        itemsIndexed(shown, key = { _, account -> account.id }) { index, account ->
                            AccountRow(
                                account = account,
                                modifier = Modifier,
                                isCreditCard = account.accountType == AccountType.CREDIT_CARD,
                                editMode = editMode,
                                showDivider = index < shown.lastIndex,
                                onClick = { onAccountClick(account.id) },
                                onEdit = {
                                    if (account.accountType == AccountType.CREDIT_CARD) onEditCreditCard(account.id)
                                    else onEditAccount(account.id)
                                }
                            )
                        }
                    }
                }
            }
        }
        CompositionLocalProvider(LocalMmGlassBackdrop provides accountsGlassBackdrop) {
        AccountsHeader(
            showingInactive = inactiveView,
            editMode = editMode,
            collapseProgress = scrollChrome.progress,
            query = query,
            onQueryChange = { query = it },
            onBack = returnToAllTypes,
            onSettings = onAccountSettings,
            onToggleEdit = { editMode = !editMode },
            showAdd = showInlineAdd && addType != null,
            onAdd = { addType?.let(onAddType) },
            addContentDescription = addType?.let { "Add ${AccountTypeCatalog.info(it).singularLabel.lowercase()}" }
                ?: "Add account",
            showBack = allTypesBackTarget != null,
            onHeaderHeightChanged = { accountsHeaderHeightPx = it }
        )

        val accountsStickyHeader: @Composable () -> Unit = {
            Column(Modifier.fillMaxWidth()) {
                MmBalancePanel(
                    label = when {
                        inactiveView && tab == AccountsTab.CREDIT_CARDS -> "Inactive outstanding"
                        inactiveView -> "Inactive balance"
                        tab == AccountsTab.CREDIT_CARDS -> "Total outstanding"
                        else -> "Total balance"
                    },
                    value = MoneyFormat.rupeesNoDecimals(Money(total)),
                    animatedValueMinorUnits = total,
                    visualValues = shown.map { account ->
                        if (account.accountType == AccountType.CREDIT_CARD) {
                            account.outstandingMinorUnits ?: 0L
                        } else account.currentBalanceMinorUnits
                    }.sorted(),
                    visualLabel = "Account mix",
                    caption = "${shown.size} ${if (shown.size == 1) "account" else "accounts"} · ${tab.label}" +
                        if (inactiveView) " · switched off" else "",
                    artworkKind = "account_${tab.label.lowercase()}",
                    glass = true,
                    compactProgress = scrollChrome.progress,
                    modifier = Modifier.padding(vertical = MmSpacing.md).testTag("accounts.overview")
                )
                AnimatedVisibility(
                    visible = overviewExpanded,
                    enter = fadeIn(tween(150)) + expandVertically(tween(180)),
                    exit = fadeOut(tween(100)) + shrinkVertically(tween(150))
                ) {
                    Box(
                        Modifier.fillMaxWidth()
                            .padding(vertical = MmSpacing.xs)
                    ) {
                        AccountsTabs(
                            selected = selectedTab,
                            onSelect = {
                                selectedTab = it
                                enteredTypeFromAll = false
                                showInactive = false
                            },
                            horizontalInset = 0.dp
                        )
                    }
                }
                if (inactiveAccounts.isNotEmpty() && overviewExpanded) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = MmSpacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm)
                    ) {
                        MmChip(
                            label = "Active (${activeAccounts.size})",
                            selected = !inactiveView,
                            onClick = { showInactive = false }
                        )
                        MmChip(
                            label = "Inactive (${inactiveAccounts.size})",
                            selected = inactiveView,
                            onClick = { showInactive = true }
                        )
                    }
                }
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .zIndex(2f)
                .padding(horizontal = MmSpacing.screen)
                .padding(top = accountsHeaderInset + MmSpacing.sm)
                .onSizeChanged { accountsOverviewHeightPx = it.height }
        ) {
            accountsStickyHeader()
        }
        }
}

}

private val AccountsTab.icon: ImageVector
    get() = when (this) {
        AccountsTab.BANK -> Icons.Filled.AccountBalance
        AccountsTab.DEBIT_CARDS -> Icons.Filled.CreditCard
        AccountsTab.CREDIT_CARDS -> Icons.Filled.CreditCard
        AccountsTab.WALLETS -> Icons.Filled.AccountBalanceWallet
        AccountsTab.PREPAID_CARDS -> Icons.Filled.CreditCard
        AccountsTab.CASH -> Icons.Filled.Payments
        AccountsTab.INVESTMENTS -> Icons.Filled.AccountBalance
        AccountsTab.LOANS -> Icons.Filled.RequestQuote
        AccountsTab.ALL -> Icons.Filled.AccountBalance
    }

@Composable
private fun AccountsHeader(
    showingInactive: Boolean,
    editMode: Boolean,
    collapseProgress: State<Float>,
    query: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onToggleEdit: () -> Unit,
    showAdd: Boolean = true,
    onAdd: () -> Unit = {},
    addContentDescription: String = "Add account",
    showBack: Boolean = true,
    onHeaderHeightChanged: (Int) -> Unit = {}
) {
    val searchVisible by remember(collapseProgress) {
        derivedStateOf { collapseProgress.value < 0.88f }
    }
    CompositionLocalProvider(LocalMmGlassEnabled provides true) {
        Box(
            Modifier
                .fillMaxWidth()
                // This header overlays the scrolling viewport, but still needs to report its
                // measured height so the overview card can stay below the compact top bar.
                .zIndex(3f)
                .onSizeChanged { onHeaderHeightChanged(it.height) }
        ) {
            // Frost owns the full top rectangle (status bar included); the inset only pads
            // the controls inside it so no transparent strip remains above the bar.
            Box(
                Modifier
                    .fillMaxWidth()
                    .mmFrostTopBar(cornerRadius = 24.dp)
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .modernTopInsets()
                        .padding(horizontal = MmSpacing.sm)
                ) {
        Row(
            Modifier
                .fillMaxWidth()
                .scrollCompactHeight(
                    progress = collapseProgress,
                    expandedHeight = 74.dp,
                    compactHeight = 54.dp
                )
                .scrollCompactPadding(
                    progress = collapseProgress,
                    start = if (showBack) MmSpacing.sm else MmSpacing.md,
                    end = MmSpacing.md,
                    top = MmSpacing.sm,
                    bottom = MmSpacing.xs,
                    topCollapse = 4.dp,
                    bottomCollapse = 4.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showBack) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MmColors.textPrimary)
                }
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = if (showBack) MmSpacing.xs else 0.dp)
            ) {
                Text("Accounts", style = MmType.screenTitle, color = MmColors.textPrimary)
                Text(
                    if (showingInactive) "Switched-off accounts" else "Manage all your accounts",
                    style = MmType.caption,
                    color = MmColors.textSecondary,
                    modifier = Modifier.scrollCollapse(collapseProgress)
                )
            }
            if (showAdd) {
                AccountsCircleAction(
                    icon = Icons.Filled.Add,
                    contentDescription = addContentDescription,
                    onClick = onAdd,
                    active = true
                )
                Spacer(Modifier.width(MmSpacing.xs))
            }
            AccountsCircleAction(
                icon = if (editMode) Icons.Filled.Done else Icons.Filled.Edit,
                contentDescription = if (editMode) "Done editing" else "Edit accounts",
                onClick = onToggleEdit,
                active = editMode
            )
        }
        AnimatedVisibility(
            visible = searchVisible,
            enter = fadeIn(tween(140)) + expandVertically(tween(180)),
            exit = fadeOut(tween(100)) + shrinkVertically(tween(180))
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MmSpacing.sm, vertical = MmSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MmSearchField(
                    value = query,
                    onValueChange = onQueryChange,
                    hint = "Search accounts",
                    glassField = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            }
        }
    }
    }
}
}

@Composable
private fun AccountsCircleAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    active: Boolean = false
) {
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp)) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = if (active) MmColors.brand else MmColors.textPrimary,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
private fun AccountsTabs(
    selected: Int,
    onSelect: (Int) -> Unit,
    horizontalInset: androidx.compose.ui.unit.Dp = MmSpacing.screen
) {
    val primary = AccountsTab.primary
    val primaryIndices = primary.map { AccountsTab.entries.indexOf(it) }
    val allIndex = AccountsTab.entries.indexOf(AccountsTab.ALL)
    val selectedIndexInPrimary = primaryIndices.indexOf(selected)
    Row(
        Modifier.fillMaxWidth().background(MmColors.background).horizontalScroll(rememberScrollState())
            .padding(horizontal = horizontalInset, vertical = MmSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        primary.forEachIndexed { index, tab ->
            val active = selectedIndexInPrimary == index
            Text(
                tab.label,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (active) MmColors.selection else Color.Transparent)
                    .pressableClick { onSelect(primaryIndices[index]) }
                    .semantics { this.selected = active }
                    .testTag("accounts.tab.${tab.name.lowercase()}")
                    .padding(horizontal = 13.dp, vertical = 9.dp),
                style = MmType.label,
                color = if (active) MmColors.brand else MmColors.textSecondary,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
        val allSelected = selected == allIndex || selectedIndexInPrimary < 0
        Text(
            "All",
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (allSelected) MmColors.selection else Color.Transparent)
                .pressableClick { onSelect(allIndex) }
                .semantics { this.selected = allSelected }
                .testTag("accounts.tab.all")
                .padding(horizontal = 13.dp, vertical = 9.dp),
            style = MmType.label,
            color = if (allSelected) MmColors.brand else MmColors.textSecondary,
            fontWeight = if (allSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun AccountRow(
    account: AccountEntity,
    isCreditCard: Boolean,
    editMode: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    showDivider: Boolean = true
) {
    val amount = if (isCreditCard) account.outstandingMinorUnits ?: 0L else account.currentBalanceMinorUnits
    val subtitle = when {
        !account.active -> "Inactive"
        account.hide -> "Hidden from totals"
        account.balanceSource == AccountBalanceSource.REPORTED && account.lastReportedAtEpochMillis != null ->
            "Reported ${formatDayMonth(account.lastReportedAtEpochMillis)}"
        isCreditCard -> "Outstanding"
        else -> "Available balance"
    }
    val issuer = account.institutionName.orEmpty().ifBlank { account.nickname.orEmpty() }
    val masked = com.moneymanager.app.ui.components.AccountNumberDisplay.forAccount(account)
    val secondary = listOfNotNull(
        issuer.takeIf { it.isNotBlank() && it != account.nickname },
        masked?.takeIf { it.isNotBlank() },
        subtitle
    ).joinToString(" · ")
    val tint = when (account.accountType) {
        AccountType.BANK -> MmColors.ocean
        AccountType.CREDIT_CARD -> MmColors.coral
        AccountType.DEBIT_CARD -> MmColors.teal
        AccountType.PREPAID_CARD -> MmColors.amber
        AccountType.CASH, AccountType.WALLET -> MmColors.cyan
        AccountType.INVESTMENT -> MmColors.mint
        AccountType.LOAN -> MmColors.rose
        else -> MmColors.textSecondary
    }
    val isBankAccount = account.accountType == AccountType.BANK

    Column(
        modifier = if (isBankAccount) {
            modifier.fillMaxWidth().background(MmColors.background)
        } else {
            modifier.fillMaxWidth()
                .clip(mmSquircle(20.dp))
                .background(MmColors.accountTile)
                .border(0.8.dp, MmColors.accountTileBorder, mmSquircle(20.dp))
                .pressableClick(onClick = if (editMode) onEdit else onClick)
                .padding(horizontal = MmSpacing.md, vertical = 12.dp)
        }
    ) {
        Row(
            modifier = if (isBankAccount) {
                Modifier.fillMaxWidth()
                    .pressableClick(onClick = if (editMode) onEdit else onClick)
                    .padding(horizontal = MmSpacing.lg, vertical = MmSpacing.md)
            } else {
                Modifier.fillMaxWidth()
            },
            verticalAlignment = Alignment.CenterVertically
        ) {
            MmBankLogo(
                bankName = issuer,
                modifier = Modifier.size(42.dp),
                fallbackIcon = modernTypeIcon(account.accountType),
                fallbackTint = tint
            )
            Spacer(Modifier.width(MmSpacing.md))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    account.nickname.ifBlank { issuer.ifBlank { "Account" } },
                    style = MmType.body,
                    fontWeight = FontWeight.SemiBold,
                    color = MmColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    secondary,
                    style = MmType.caption,
                    color = MmColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(MmSpacing.sm))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                com.moneymanager.app.ui.components.MmAnimatedAmount(
                    value = amount,
                    formatter = { MoneyFormat.rupeesNoDecimals(Money(it)) },
                    style = MmType.amountRow,
                    color = MmColors.textPrimary
                )
                Text(
                    if (isCreditCard) "OUTSTANDING" else "BALANCE",
                    style = MmType.caption.copy(fontSize = 10.sp, letterSpacing = 0.65.sp),
                    color = MmColors.textTertiary,
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(MmSpacing.xs))
            if (editMode) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit account", tint = MmColors.accent)
                }
            } else {
                Icon(Icons.Filled.ChevronRight, contentDescription = "Open account", tint = MmColors.textTertiary, modifier = Modifier.size(18.dp))
            }
        }
        if (isBankAccount && showDivider) {
            Box(
                Modifier.fillMaxWidth()
                    .padding(start = 58.dp, end = MmSpacing.lg)
                    .height(1.dp)
                    .background(MmColors.divider)
            )
        }
    }
}

@Composable
private fun ModernAllAccountTypesBrowser(
    modifier: Modifier = Modifier,
    accounts: List<AccountEntity>,
    onSelectType: (AccountType) -> Unit,
    onAddType: (AccountType) -> Unit,
    topInset: androidx.compose.ui.unit.Dp = 0.dp
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = MmSpacing.screen,
            top = topInset + MmSpacing.sm,
            end = MmSpacing.screen,
            bottom = LocalDockContentPadding.current.takeIf { it > 0.dp } ?: MmSpacing.sm
        ),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)
    ) {
        items(AccountTypeCatalog.all) { info ->
            val type = info.type
            val list = accounts.filter { it.accountType == type && !it.deleted && !it.hide }
            val count = list.size
            val total = totalMinorForTab(list, AccountsTab.forType(type), inactive = false)
            val tint = when (type) {
                AccountType.BANK -> MmColors.ocean
                AccountType.CREDIT_CARD -> MmColors.coral
                AccountType.DEBIT_CARD -> MmColors.teal
                AccountType.PREPAID_CARD -> MmColors.amber
                AccountType.CASH, AccountType.WALLET -> MmColors.cyan
                AccountType.INVESTMENT -> MmColors.mint
                AccountType.LOAN -> MmColors.rose
                else -> MmColors.textSecondary
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(mmSquircle(18.dp))
                    .background(MmColors.surfaceContainer)
            ) {
                Column(Modifier.fillMaxWidth().padding(MmSpacing.md)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MmSpacing.md)
                  ) {
                    MmIconBadge(
                        icon = modernTypeIcon(type),
                        tint = tint,
                        size = 44.dp
                    )
                    Column(Modifier.weight(1f)) {
                        Text(info.pluralLabel, style = MmType.body, fontWeight = FontWeight.SemiBold, color = MmColors.textPrimary)
                        Text(
                            "$count ${if (count == 1) "account" else "accounts"} · ${MoneyFormat.rupeesNoDecimals(Money(total))}",
                            style = MmType.caption,
                            color = MmColors.textSecondary
                        )
                    }
                    MmTextButton(
                        text = "View",
                        onClick = { onSelectType(type) },
                        modifier = Modifier.testTag("accounts.type.${type.name.lowercase()}.view")
                    )
                  }
                  MmTextButton(
                      text = "Add ${info.singularLabel}",
                      onClick = { onAddType(type) },
                      modifier = Modifier.fillMaxWidth()
                  )
                }
            }
        }
    }
}

private fun modernTypeIcon(type: AccountType): ImageVector = when (type) {
    AccountType.BANK -> Icons.Filled.AccountBalance
    AccountType.DEBIT_CARD -> Icons.Filled.CreditCard
    AccountType.CREDIT_CARD -> Icons.Filled.CreditCard
    AccountType.WALLET -> Icons.Filled.AccountBalanceWallet
    AccountType.PREPAID_CARD -> Icons.Filled.CreditCard
    AccountType.CASH -> Icons.Filled.Payments
    AccountType.INVESTMENT -> Icons.Filled.AccountBalance
    AccountType.LOAN -> Icons.Filled.RequestQuote
    AccountType.UNKNOWN -> Icons.Filled.AccountBalance
}
