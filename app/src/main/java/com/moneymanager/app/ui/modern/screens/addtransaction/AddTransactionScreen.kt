package com.moneymanager.app.ui.modern.screens.addtransaction

import com.moneymanager.app.ui.components.mmSquircle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.ui.addtransaction.AddTransactionEntryPoint
import com.moneymanager.app.ui.addtransaction.AddTransactionViewModel
import com.moneymanager.app.ui.components.MmAmountHero
import com.moneymanager.app.ui.components.MmCard
import com.moneymanager.app.ui.components.MmDateField
import com.moneymanager.app.ui.components.MmIconBadge
import com.moneymanager.app.ui.components.MmInsetDivider
import com.moneymanager.app.ui.components.MmOption
import com.moneymanager.app.ui.components.MmPendingReceiptAttachSection
import com.moneymanager.app.ui.components.MmPickerSheet
import com.moneymanager.app.ui.components.MmPrimaryButton
import com.moneymanager.app.ui.components.MmSwitchRow
import com.moneymanager.app.ui.components.MmTextField
import com.moneymanager.app.ui.components.MoneyManagerTopBar
import com.moneymanager.app.ui.components.accountPickerSubtitle
import com.moneymanager.app.ui.components.overlayWithoutLayoutSpace
import com.moneymanager.app.ui.components.pressableClick
import com.moneymanager.app.ui.modern.screens.categories.CategoryVisual
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType

@Composable
fun AddTransactionScreen(
    entryPoint: AddTransactionEntryPoint,
    preselectedAccountId: Long?,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onNavigateToTransfer: () -> Unit = {},
    onMoreCategories: () -> Unit = {},
    selectedCategoryIdFromPicker: Long? = null,
    onConsumeCategorySelection: () -> Unit = {},
    viewModel: AddTransactionViewModel = hiltViewModel()
) {
    val state by viewModel.ui.collectAsState()
    val activeCategories = remember(state.categories) { state.categories.filter { it.active } }
    var accountPickerOpen by remember { mutableStateOf(false) }
    var advancedOpen by rememberSaveable { mutableStateOf(false) }
    // Keep the form compact: show a small preview grid, but never hide the selected category
    // and always provide "View all" for the full searchable browser (no arbitrary cap there).
    val previewCategories = remember(activeCategories, state.selectedCategoryId) {
        val limit = 8
        val base = activeCategories.take(limit).toMutableList()
        val selected = activeCategories.firstOrNull { it.id == state.selectedCategoryId }
        if (selected != null && base.none { it.id == selected.id }) {
            if (base.isNotEmpty()) base[base.lastIndex] = selected else base.add(selected)
        }
        base
    }

    LaunchedEffect(entryPoint, preselectedAccountId) {
        viewModel.initialize(entryPoint, preselectedAccountId)
    }
    LaunchedEffect(selectedCategoryIdFromPicker) {
        selectedCategoryIdFromPicker?.let {
            viewModel.onCategorySelected(it)
            onConsumeCategorySelection()
        }
    }
    LaunchedEffect(state.saved) { if (state.saved) onSaved() }

    val selectedAccount = state.accounts.firstOrNull { it.id == state.selectedAccountId }
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val headerInset = with(LocalDensity.current) {
        if (headerHeightPx > 0) headerHeightPx.toDp() else 100.dp
    }
    val isCash = state.isCash
    // A credit card is not an income source: money coming back to it is a refund that clears what
    // the card owes. The whole screen (title, wording, helper copy) follows that meaning so the
    // user never records a refund and then wonders why it shows up as income.
    val isCard = selectedAccount?.accountType == AccountType.CREDIT_CARD
    val isCardRefund = isCard && state.isIncome
    val selectedCategory = state.categories.firstOrNull { it.id == state.selectedCategoryId }
    val title = when {
        isCardRefund -> "Record a refund"
        isCard -> "Add a card purchase"
        entryPoint == AddTransactionEntryPoint.ACCOUNT_INCOME -> "Add income"
        entryPoint == AddTransactionEntryPoint.ACCOUNT_SPEND -> "Add expense"
        entryPoint == AddTransactionEntryPoint.CASH_INCOME -> "Add cash income"
        else -> "Add cash expense"
    }
    val directionLabel = when {
        isCardRefund -> "REFUND"
        isCard -> "CARD SPEND"
        state.isIncome -> "MONEY IN"
        else -> "MONEY OUT"
    }
    val directionTint = when {
        isCardRefund || state.isIncome -> MmColors.income
        else -> MmColors.expense
    }
    val directionIcon = if (isCardRefund || state.isIncome) {
        Icons.AutoMirrored.Filled.TrendingUp
    } else {
        Icons.AutoMirrored.Filled.TrendingDown
    }
    val merchantLabel = when {
        isCardRefund -> "Refunded by"
        isCard -> "Spent on"
        state.isIncome -> "Received from"
        else -> "Paid to"
    }
    val merchantPlaceholder = when {
        isCardRefund -> "Who refunded you?"
        isCard -> "What did you buy?"
        state.isIncome -> "Who paid you?"
        else -> "Where did you spend?"
    }
    val amountHelper = when {
        isCardRefund -> "This reduces what the card owes. It is never app income."
        isCard -> "Added to the card's outstanding balance."
        state.isIncome -> "Recorded as money received."
        else -> "Recorded as money spent."
    }
    val advancedSummary = buildList {
        add(if (state.includeInStatistics) "Counted in totals" else "Excluded from totals")
        if (state.reimbursable) add("Reimbursable")
        if (state.notes.isNotBlank()) add("Note")
        if (state.pendingAttachments.isNotEmpty()) {
            add(if (state.pendingAttachments.size == 1) "1 receipt" else "${state.pendingAttachments.size} receipts")
        }
    }.joinToString(" · ")

    Box(Modifier.fillMaxSize().background(MmColors.background)) {
        Column(Modifier.fillMaxSize().imePadding()) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = headerInset)
                    .padding(horizontal = MmSpacing.screen)
                    .padding(top = MmSpacing.lg, bottom = MmSpacing.xxl),
                verticalArrangement = Arrangement.spacedBy(MmSpacing.lg)
            ) {
                // Amount hero: a calm paper panel rather than a gradient banner. The direction
                // is labelled with words and an arrow, so it never relies on colour alone.
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(mmSquircle(28.dp))
                        .background(MmColors.surface)
                        .border(0.8.dp, MmColors.outline.copy(alpha = 0.45f), mmSquircle(28.dp))
                        .padding(horizontal = MmSpacing.xl, vertical = MmSpacing.lg)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "AMOUNT",
                            style = MmType.caption.copy(
                                fontSize = 10.sp,
                                letterSpacing = 1.15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MmColors.textTertiary
                        )
                        Spacer(Modifier.weight(1f))
                        DirectionTag(
                            label = directionLabel,
                            tint = directionTint,
                            icon = directionIcon
                        )
                    }
                    Spacer(Modifier.height(MmSpacing.sm))
                    MmAmountHero(
                        value = state.amountText,
                        onValueChange = viewModel::onAmountChange,
                        label = null
                    )
                    Spacer(Modifier.height(MmSpacing.xs))
                    Text(
                        amountHelper,
                        style = MmType.caption,
                        color = MmColors.textSecondary
                    )
                }

                // Essentials first (per product direction): who/where, account, date/time —
                // then category. This keeps the factual details above classification.
                MmCard {
                    MmTextField(
                        value = state.merchant,
                        onValueChange = viewModel::onMerchantChange,
                        label = merchantLabel,
                        placeholder = merchantPlaceholder
                    )
                    Spacer(Modifier.height(MmSpacing.md))
                    MmInsetDivider(startIndent = 0.dp, endIndent = 0.dp)
                    AccountRow(
                        isCash = isCash,
                        selectedAccountLabel = when {
                            isCash -> "Cash"
                            selectedAccount != null ->
                                selectedAccount.nickname.ifBlank { selectedAccount.institutionName }
                            else -> "No account selected"
                        },
                        subtitle = when {
                            isCash -> "Money in hand, not a bank account"
                            selectedAccount != null -> accountPickerSubtitle(selectedAccount)
                            else -> "Choose an account before saving"
                        },
                        missing = !isCash && selectedAccount == null,
                        onClick = if (isCash) null else ({ accountPickerOpen = true })
                    )
                    MmInsetDivider(startIndent = 0.dp, endIndent = 0.dp)
                    Spacer(Modifier.height(MmSpacing.md))
                    MmDateField(
                        label = "Date & time",
                        epochMillis = state.occurredAtEpochMillis,
                        onChange = viewModel::onOccurredAtChange,
                        includeTime = true
                    )
                    Spacer(Modifier.height(MmSpacing.sm))
                    Text(
                        "Backdated entries still update the right balance and monthly period.",
                        style = MmType.caption,
                        color = MmColors.textTertiary
                    )
                }

                // Category is the one classification users change most often: a compact
                // 4-column grid (no horizontal scroll, no arbitrary 16-item cap) with a clear
                // "View all" browser for the full set (including custom categories).
                Column(
                    Modifier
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
                            Text("Category", style = MmType.sectionTitle, color = MmColors.textPrimary)
                            Text(
                                selectedCategory?.name ?: "Tap one to classify this transaction",
                                style = MmType.caption,
                                color = if (selectedCategory != null) MmColors.textSecondary else MmColors.textTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            "View all",
                            style = MmType.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = MmColors.brand,
                            modifier = Modifier
                                .clip(mmSquircle(10.dp))
                                .pressableClick(onClick = onMoreCategories)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.height(MmSpacing.md))
                    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = MmSpacing.card)) {
                        val columns = if (maxWidth < 340.dp) 3 else 4
                        val gridItems = previewCategories
                        val rows = (gridItems.size + columns - 1) / columns
                        Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                            for (row in 0 until rows) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm)
                                ) {
                                    for (col in 0 until columns) {
                                        val index = row * columns + col
                                        if (index < gridItems.size) {
                                            val category = gridItems[index]
                                            val selected = category.id == state.selectedCategoryId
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
                                                    .pressableClick {
                                                        if (category.name == "A/c to A/c") onNavigateToTransfer()
                                                        else viewModel.onCategorySelected(category.id)
                                                    }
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
                                "Showing ${previewCategories.size} of ${activeCategories.size} categories · View all to search the full list",
                                style = MmType.caption,
                                color = MmColors.textTertiary,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }

                if (isCard) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(mmSquircle(20.dp))
                            .background(if (isCardRefund) {
                                MmColors.income.copy(alpha = 0.07f)
                            } else {
                                MmColors.surfaceContainer
                            })
                            .padding(MmSpacing.lg),
                        verticalAlignment = Alignment.Top
                    ) {
                        MmIconBadge(
                            icon = Icons.Filled.CreditCard,
                            tint = if (isCardRefund) MmColors.income else MmColors.expense,
                            size = 38.dp
                        )
                        Spacer(Modifier.width(MmSpacing.md))
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (isCardRefund) "This clears what the card owes"
                                else "This adds to what the card owes",
                                style = MmType.label,
                                color = MmColors.textPrimary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                if (isCardRefund) {
                                    "A refund reduces the card's outstanding balance, so it never " +
                                        "inflates your income totals."
                                } else {
                                    "The purchase joins the card's outstanding balance and is settled " +
                                        "when you pay the card."
                                },
                                style = MmType.caption,
                                color = MmColors.textSecondary
                            )
                        }
                    }
                }

                // Secondary controls stay one tap away but do not compete with the essentials.
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(mmSquircle(24.dp))
                        .background(MmColors.surface)
                        .border(0.8.dp, MmColors.outline.copy(alpha = 0.38f), mmSquircle(24.dp))
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .pressableClick { advancedOpen = !advancedOpen }
                            .padding(MmSpacing.card),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MmIconBadge(
                            icon = Icons.Filled.Tune,
                            tint = MmColors.textSecondary,
                            size = 38.dp
                        )
                        Spacer(Modifier.width(MmSpacing.md))
                        Column(Modifier.weight(1f)) {
                            Text("More options", style = MmType.label, color = MmColors.textPrimary)
                            Text(
                                if (advancedOpen) "Notes, totals and receipt" else advancedSummary,
                                style = MmType.caption,
                                color = MmColors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            if (advancedOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (advancedOpen) "Collapse more options" else "Expand more options",
                            tint = MmColors.textSecondary
                        )
                    }
                    AnimatedVisibility(
                        visible = advancedOpen,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(Modifier.fillMaxWidth().padding(start = MmSpacing.card, end = MmSpacing.card, bottom = MmSpacing.sm)) {
                            MmInsetDivider(startIndent = 0.dp, endIndent = 0.dp)
                            MmSwitchRow(
                                title = when {
                                    isCardRefund -> "Include in card totals"
                                    state.isIncome -> "Count in income"
                                    else -> "Count in spending"
                                },
                                subtitle = if (isCardRefund) {
                                    "Turn off to hide this refund from the card's period totals"
                                } else {
                                    "Turn off to keep this out of totals and reports"
                                },
                                checked = state.includeInStatistics,
                                onCheckedChange = viewModel::onIncludeInStatisticsToggle,
                                contentPadding = PaddingValues(horizontal = 0.dp, vertical = MmSpacing.md)
                            )
                            MmInsetDivider(startIndent = 0.dp, endIndent = 0.dp)
                            MmSwitchRow(
                                title = "Reimbursable",
                                subtitle = "Track this until someone pays you back",
                                checked = state.reimbursable,
                                onCheckedChange = viewModel::onReimbursableToggle,
                                contentPadding = PaddingValues(horizontal = 0.dp, vertical = MmSpacing.md)
                            )
                            MmInsetDivider(startIndent = 0.dp, endIndent = 0.dp)
                            Spacer(Modifier.height(MmSpacing.md))
                            MmTextField(
                                value = state.notes,
                                onValueChange = viewModel::onNotesChange,
                                label = "Notes",
                                placeholder = "Optional",
                                singleLine = false,
                                minLines = 2
                            )
                            Spacer(Modifier.height(MmSpacing.md))
                            MmInsetDivider(startIndent = 0.dp, endIndent = 0.dp)
                            Spacer(Modifier.height(MmSpacing.md))
                            MmPendingReceiptAttachSection(
                                pending = state.pendingAttachments,
                                repository = viewModel.attachmentRepository,
                                onStaged = viewModel::onAttachmentStaged,
                                onRemoved = viewModel::onAttachmentRemoved,
                                enabled = !state.saving
                            )
                        }
                    }
                }
            }

            // One save action, pinned above the keyboard. The top bar no longer duplicates it.
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(MmColors.background)
                    .padding(horizontal = MmSpacing.screen)
                    .padding(top = MmSpacing.sm, bottom = MmSpacing.md)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(0.7.dp)
                        .background(MmColors.divider.copy(alpha = 0.75f))
                )
                Spacer(Modifier.height(MmSpacing.md))
                state.error?.let {
                    Text(
                        it,
                        color = MmColors.expense,
                        style = MmType.caption,
                        modifier = Modifier.padding(bottom = MmSpacing.sm)
                    )
                }
                MmPrimaryButton(
                    text = when {
                        state.saving -> "Saving…"
                        isCardRefund -> "Record refund"
                        state.isIncome -> "Save income"
                        else -> "Save transaction"
                    },
                    onClick = { viewModel.save(entryPoint) },
                    enabled = !state.saving,
                    loading = state.saving,
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                )
            }
        }

        MoneyManagerTopBar(
            title = title,
            subtitle = if (isCash) "Cash" else selectedAccount?.nickname?.ifBlank { selectedAccount.institutionName }
                ?: "Choose an account before saving",
            onBack = onBack,
            glassChrome = false,
            modifier = Modifier.fillMaxWidth().overlayWithoutLayoutSpace()
                .onSizeChanged { headerHeightPx = it.height }
        )
    }

    if (accountPickerOpen && !isCash) {
        MmPickerSheet(
            title = "Choose account",
            options = state.accounts.map { acct ->
                MmOption(
                    id = acct.id,
                    label = acct.nickname.ifBlank { acct.institutionName },
                    subtitle = acct.institutionName.takeIf { it.isNotBlank() && it != acct.nickname }
                )
            },
            selectedId = state.selectedAccountId,
            onSelect = { option ->
                viewModel.onAccountSelected(option.id)
                accountPickerOpen = false
            },
            onDismiss = { accountPickerOpen = false }
        )
    }
}

@Composable
private fun DirectionTag(
    label: String,
    tint: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(
        Modifier
            .clip(mmSquircle(10.dp))
            .background(tint.copy(alpha = 0.10f))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        Text(
            label,
            fontSize = 9.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = tint
        )
    }
}

/**
 * The account row inside the grouped details card. Cash is read-only and explicitly says so;
 * a bank or card row is a full-width target with a trailing affordance.
 */
@Composable
private fun AccountRow(
    isCash: Boolean,
    selectedAccountLabel: String,
    subtitle: String,
    missing: Boolean,
    onClick: (() -> Unit)?
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(mmSquircle(14.dp))
            .then(
                if (onClick != null) {
                    Modifier.pressableClick(onClick = onClick)
                } else Modifier
            )
            .padding(vertical = MmSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MmIconBadge(
            icon = if (isCash) Icons.Filled.Payments else Icons.Filled.AccountBalanceWallet,
            tint = if (missing) MmColors.expense else MmColors.textSecondary,
            size = 38.dp
        )
        Spacer(Modifier.width(MmSpacing.md))
        Column(Modifier.weight(1f)) {
            Text(
                if (isCash) "Pay with" else "Account",
                style = MmType.caption,
                color = MmColors.textSecondary
            )
            Text(
                selectedAccountLabel,
                style = MmType.body,
                fontWeight = FontWeight.SemiBold,
                color = if (missing) MmColors.expense else MmColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                style = MmType.caption,
                color = MmColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onClick != null) {
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = "Change account",
                tint = MmColors.textSecondary
            )
        }
    }
}
