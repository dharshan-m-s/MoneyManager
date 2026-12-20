package com.moneymanager.app.ui.screens.transfer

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.domain.model.Money
import java.math.BigDecimal
import com.moneymanager.app.ui.components.accountTypePickerSubtitle
import com.moneymanager.app.ui.components.MmAmountField
import com.moneymanager.app.ui.components.MmPrimaryButton
import com.moneymanager.app.ui.components.MmCard
import com.moneymanager.app.ui.components.MmIconBadge
import com.moneymanager.app.ui.components.MmInsetDivider
import com.moneymanager.app.ui.components.MmInlinePickerField
import com.moneymanager.app.ui.components.MmEmptyState
import com.moneymanager.app.ui.components.MmOption
import com.moneymanager.app.ui.components.MmPickerField
import com.moneymanager.app.ui.components.MmAccountPickerSheet
import com.moneymanager.app.ui.components.rememberHideAmounts
import com.moneymanager.app.ui.components.MmTextField
import com.moneymanager.app.ui.components.MoneyFormat
import com.moneymanager.app.ui.components.mmGlassHighlight
import com.moneymanager.app.ui.components.MoneyManagerTopBar
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType
import com.moneymanager.app.ui.components.pressableClick
import com.moneymanager.app.ui.transfer.TransferViewModel

@Composable
fun TransferScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    preselectToAccountId: Long? = null,
    viewModel: TransferViewModel = hiltViewModel()
) {
    val state by viewModel.ui.collectAsState()
    val hideAmounts = rememberHideAmounts()
    var fromSheet by remember { mutableStateOf(false) }
    var toSheet by remember { mutableStateOf(false) }
    var moreOpen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.saved) { if (state.saved) onSaved() }
    LaunchedEffect(preselectToAccountId) {
        preselectToAccountId?.let(viewModel::preselectDestination)
    }

    val options = state.accounts.map {
        MmOption(
            id = it.id,
            label = it.nickname.ifBlank { it.institutionName },
            subtitle = accountTypePickerSubtitle(it)
        )
    }
    val fromName = options.firstOrNull { it.id == state.fromAccountId }?.label.orEmpty()
    val toName = options.firstOrNull { it.id == state.toAccountId }?.label.orEmpty()
    val feeOptions = state.expenseCategories.map { MmOption(it.id, it.name, null) }
    val feeLabel = state.expenseCategories.firstOrNull { it.id == state.feeCategoryId }?.name.orEmpty()
    val amountValue = runCatching { BigDecimal(state.amountText.trim()) }.getOrNull()
    val feeValue = runCatching { BigDecimal(state.feeText.trim()) }.getOrNull()
    val totalDebit = Money.fromRupees((amountValue ?: java.math.BigDecimal.ZERO) + (feeValue ?: java.math.BigDecimal.ZERO))

    Column(Modifier.fillMaxSize().background(MmColors.background)) {
        MoneyManagerTopBar(
            title = "Transfer",
            subtitle = "Move money between your own accounts",
            onBack = onBack
        )

        if (state.accounts.size < 2) {
            MmEmptyState(
                icon = Icons.Filled.SwapVert,
                title = "You need two accounts",
                message = "Add a second account before transferring money between them."
            )
            return@Column
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = MmSpacing.screen)
                .padding(bottom = MmSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(MmSpacing.lg)
        ) {
            Box(
                Modifier.fillMaxWidth().clip(mmSquircle(29.dp))
                    .background(Brush.linearGradient(listOf(MmColors.transfer.copy(alpha = 0.18f), MmColors.surfaceElevated, MmColors.surface)))
                    .border(1.dp, MmColors.transfer.copy(alpha = 0.26f), mmSquircle(29.dp))
                    .padding(horizontal = MmSpacing.xl, vertical = MmSpacing.lg)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("TRANSFER AMOUNT", style = MmType.caption, color = MmColors.textTertiary, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Filled.SwapVert, contentDescription = null, tint = MmColors.transfer, modifier = Modifier.size(19.dp))
                    }
                    MmAmountField(
                        value = state.amountText,
                        onValueChange = viewModel::onAmountChange,
                        label = "How much would you like to move?"
                    )
                    Text("Moves between your accounts without affecting income or spending", style = MmType.caption, color = MmColors.textSecondary)
                }
            }

            MmCard {
                MmPickerField(
                    label = "From",
                    value = fromName,
                    placeholder = "Choose source account",
                    onClick = { fromSheet = true }
                )
                Row(
                    Modifier.fillMaxWidth().padding(vertical = MmSpacing.xs),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MmColors.surfaceContainerHigh)
                            .mmGlassHighlight(cornerRadius = 20.dp)
                            .pressableClick {
                                val from = state.fromAccountId
                                val to = state.toAccountId
                                if (from != null && to != null) {
                                    viewModel.onFromSelected(to)
                                    viewModel.onToSelected(from)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.SwapVert, contentDescription = "Swap accounts", tint = MmColors.transfer)
                    }
                }
                MmPickerField(
                    label = "To",
                    value = toName,
                    placeholder = "Choose destination account",
                    onClick = { toSheet = true }
                )
                if (fromName.isNotBlank() && toName.isNotBlank()) {
                    Spacer(Modifier.height(MmSpacing.sm))
                    Text(
                        "$fromName  →  $toName",
                        style = MmType.caption,
                        color = MmColors.textSecondary
                    )
                }
                // Cards are not ordinary accounts: money leaving one is a cash advance (it grows
                // what the card owes) and money arriving at one is a payment (it clears the
                // balance). The screen says which one this is, so the outcome is never a surprise.
                val fromIsCard = state.accounts.firstOrNull { it.id == state.fromAccountId }
                    ?.accountType == AccountType.CREDIT_CARD
                val toIsCard = state.accounts.firstOrNull { it.id == state.toAccountId }
                    ?.accountType == AccountType.CREDIT_CARD
                if (fromIsCard || toIsCard) {
                    Spacer(Modifier.height(MmSpacing.sm))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(MmColors.surfaceContainerHigh, mmSquircle(MmSpacing.radiusRow))
                            .padding(MmSpacing.md),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Filled.CreditCard,
                            contentDescription = null,
                            tint = MmColors.transfer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(MmSpacing.sm))
                        Text(
                            when {
                                fromIsCard && toIsCard ->
                                    "Moving money between two cards charges the first card and settles the second."
                                fromIsCard ->
                                    "Taking money out of a card is a cash advance - it increases what the card owes."
                                else ->
                                    "Paying a card reduces what it owes and is never counted as spending."
                            },
                            style = MmType.caption,
                            color = MmColors.textSecondary
                        )
                    }
                }
            }

            MmCard {
                MmTextField(
                    value = state.notes,
                    onValueChange = viewModel::onNotesChange,
                    label = "Notes",
                    placeholder = "Optional",
                    singleLine = false,
                    minLines = 2
                )
                Spacer(Modifier.height(MmSpacing.sm))
                Text(
                    "A transfer creates two linked entries - one leaving the source account and one " +
                        "arriving in the destination - so it never counts as income or spending.",
                    style = MmType.caption,
                    color = MmColors.textSecondary
                )
            }

            // Optional provider charges stay one tap away. The collapsed screen keeps the
            // essentials only; the fee controls use the same animation/language as Add Expense.
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(mmSquircle(24.dp))
                    .background(MmColors.surface)
                    .border(0.8.dp, MmColors.outline.copy(alpha = 0.38f), mmSquircle(24.dp))
            ) {
                Row(
                    Modifier.fillMaxWidth().pressableClick { moreOpen = !moreOpen }.padding(MmSpacing.card),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MmIconBadge(icon = Icons.Filled.Tune, tint = MmColors.textSecondary, size = 38.dp)
                    Spacer(Modifier.width(MmSpacing.md))
                    Column(Modifier.weight(1f)) {
                        Text("More options", style = MmType.label, color = MmColors.textPrimary)
                        Text(
                            if (moreOpen) "Optional provider fee" else if (feeValue != null && feeValue > java.math.BigDecimal.ZERO) "Fee ${MoneyFormat.rupeesNoDecimals(Money.fromRupees(feeValue))}" else "No additional fee",
                            style = MmType.caption,
                            color = MmColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        if (moreOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (moreOpen) "Collapse more options" else "Expand more options",
                        tint = MmColors.textSecondary
                    )
                }
                AnimatedVisibility(
                    visible = moreOpen,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(Modifier.fillMaxWidth().padding(start = MmSpacing.card, end = MmSpacing.card, bottom = MmSpacing.sm)) {
                        MmInsetDivider(startIndent = 0.dp, endIndent = 0.dp)
                        MmAmountField(
                            value = state.feeText,
                            onValueChange = viewModel::onFeeChange,
                            label = "Additional fee (optional)",
                            supportingText = "Leave empty or 0 for an ordinary transfer"
                        )
                        Spacer(Modifier.height(MmSpacing.md))
                        MmInlinePickerField(
                            label = "Fee category",
                            value = feeLabel,
                            placeholder = "Choose a category",
                            options = feeOptions,
                            selectedId = state.feeCategoryId,
                            allowNone = true,
                            noneLabel = "No category",
                            onSelect = viewModel::onFeeCategorySelected
                        )
                        Spacer(Modifier.height(MmSpacing.md))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Total source debit", style = MmType.label, color = MmColors.textSecondary)
                            Spacer(Modifier.weight(1f))
                            Text(
                                MoneyFormat.rupeesNoDecimals(totalDebit),
                                style = MmType.amountRow,
                                color = MmColors.expense
                            )
                        }
                        Spacer(Modifier.height(MmSpacing.xs))
                        Text(
                            if ((feeValue ?: java.math.BigDecimal.ZERO) > java.math.BigDecimal.ZERO)
                                "The destination receives only the transfer amount. The fee is recorded as an expense."
                            else
                                "No fee: the destination receives the full amount.",
                            style = MmType.caption,
                            color = MmColors.textSecondary
                        )
                    }
                }
            }

            state.error?.let {
                Text(it, color = MmColors.expense, style = MmType.caption)
            }

            MmPrimaryButton(
                text = "Transfer now",
                onClick = viewModel::save,
                enabled = !state.saving && !state.saved,
                icon = Icons.Filled.SwapVert,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (fromSheet) {
        MmAccountPickerSheet(
            title = "Transfer from",
            accounts = state.accounts,
            selectedAccountId = state.fromAccountId,
            onSelect = { viewModel.onFromSelected(it); fromSheet = false },
            onDismiss = { fromSheet = false },
            hideAmounts = hideAmounts
        )
    }
    if (toSheet) {
        MmAccountPickerSheet(
            title = "Transfer to",
            accounts = state.accounts,
            selectedAccountId = state.toAccountId,
            onSelect = { viewModel.onToSelected(it); toSheet = false },
            onDismiss = { toSheet = false },
            hideAmounts = hideAmounts
        )
    }
}
