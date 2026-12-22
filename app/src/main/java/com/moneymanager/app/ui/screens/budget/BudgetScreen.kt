package com.moneymanager.app.ui.screens.budget

import com.moneymanager.app.ui.components.mmSquircle
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moneymanager.app.domain.model.Money
import com.moneymanager.app.ui.components.MmAmountField
import com.moneymanager.app.ui.components.MmCard
import com.moneymanager.app.ui.components.MmEmptyState
import com.moneymanager.app.ui.components.MmIconBadge
import com.moneymanager.app.ui.components.MmInsetDivider
import com.moneymanager.app.ui.components.MmLegendDot
import com.moneymanager.app.ui.components.MmProgressBar
import com.moneymanager.app.ui.components.MoneyFormat
import com.moneymanager.app.ui.components.MoneyManagerTopBar
import com.moneymanager.app.ui.components.LocalDockContentPadding
import com.moneymanager.app.ui.components.rememberScrollChromeState
import com.moneymanager.app.ui.components.overlayWithoutLayoutSpace
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType
import androidx.compose.ui.unit.sp
import com.moneymanager.app.ui.components.MmPrimaryButton
import com.moneymanager.app.ui.budget.BudgetViewModel
import com.moneymanager.app.ui.budget.MonthSpend

@Composable
fun BudgetScreen(
    onClose: () -> Unit,
    viewModel: BudgetViewModel = hiltViewModel()
) {
    val state by viewModel.ui.collectAsState()
    val scrollChrome = rememberScrollChromeState(collapseDistance = 184.dp)
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val headerInset = with(LocalDensity.current) { headerHeightPx.toDp() }
    LaunchedEffect(state.saved) { if (state.saved) onClose() }

    val spendThisMonth = state.trend.lastOrNull()?.amount ?: 0L
    val budget = state.currentBudgetMinorUnits
    val remaining = budget - spendThisMonth
    val progress = if (budget > 0L) (spendThisMonth.toFloat() / budget.toFloat()) else 0f
    val statusColor = when {
        budget <= 0L -> MmColors.budget
        progress < 0.75f -> MmColors.income
        progress < 1f -> MmColors.warning
        else -> MmColors.expense
    }

    Column(Modifier.fillMaxSize().background(MmColors.background).testTag("screen.budget")) {
        MoneyManagerTopBar(
            title = "Monthly budget",
            onBack = onClose,
            collapseProgress = scrollChrome.progress,
            keepTitleOnCollapse = true,
            modifier = Modifier.overlayWithoutLayoutSpace().onSizeChanged { headerHeightPx = it.height }
        )

        Column(
            Modifier
                .fillMaxSize()
                 .nestedScroll(scrollChrome.connection)
                .verticalScroll(rememberScrollState())
                .padding(top = headerInset)
                .imePadding()
                .padding(horizontal = MmSpacing.screen)
                .padding(bottom = MmSpacing.xxl + LocalDockContentPadding.current),
            verticalArrangement = Arrangement.spacedBy(MmSpacing.md)
        ) {
            MmCard(
                contentPadding = PaddingValues(MmSpacing.xl),
                // Neutral container keeps the budget card aligned with the surface system; amber marks the budget identity, while progress states use
                // their own semantic colours (teal on track, amber near limit, rose over).
                backgroundColor = MmColors.budgetContainer
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MmIconBadge(icon = Icons.Filled.MonetizationOn, tint = MmColors.budget, size = 46.dp)
                    Spacer(Modifier.width(MmSpacing.md))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (budget > 0L) "MONTHLY BUDGET" else "NO BUDGET SET",
                            style = MmType.caption.copy(
                                fontSize = 11.sp,
                                letterSpacing = 0.8.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MmColors.textTertiary
                        )
                        Text(
                            if (budget > 0L) MoneyFormat.rupeesNoDecimals(Money(budget))
                            else "Set a limit below",
                            style = if (budget > 0L) MmType.amountLarge else MmType.sectionTitle,
                            color = MmColors.textPrimary
                        )
                    }
                    if (budget > 0L) {
                        BudgetStatusPill(progress = progress, tint = statusColor)
                    }
                }
                Spacer(Modifier.height(MmSpacing.lg))
                if (budget > 0L) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "SPENT ${MoneyFormat.rupeesNoDecimals(Money(spendThisMonth))}",
                            style = MmType.caption.copy(fontSize = 11.sp, letterSpacing = 0.4.sp),
                            color = MmColors.textTertiary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(MmSpacing.sm))
                        Text(
                            "${(progress * 100).toInt()}% of ${MoneyFormat.rupeesNoDecimals(Money(budget))}",
                            style = MmType.caption,
                            color = MmColors.textSecondary,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(7.dp))
                    MmProgressBar(fraction = progress.coerceIn(0f, 1f), color = statusColor, height = 8.dp)
                    Spacer(Modifier.height(MmSpacing.sm))
                    Text(
                        when {
                            progress < 0.75f -> "You are on track this month."
                            progress < 1f -> "You are nearing your budget."
                            progress < 1.01f -> "You have reached your budget."
                            else -> "You are over budget."
                        },
                        style = MmType.label,
                        color = statusColor
                    )
                } else {
                    Text(
                        "A monthly limit turns this into a live gauge, and makes \"Safe to spend\" " +
                            "reflect what is genuinely left.",
                        style = MmType.caption,
                        color = MmColors.textSecondary
                    )
                }
                Spacer(Modifier.height(MmSpacing.lg))
                MmInsetDivider(startIndent = 0.dp, endIndent = 0.dp)
                Spacer(Modifier.height(MmSpacing.md))
                // Two figures on one quiet line rather than two nested stat cards inside the
                // hero, which made a single budget look like a dashboard of its own.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BudgetFigure(
                        label = "Spent",
                        amount = Money(spendThisMonth),
                        tint = MmColors.expense,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        Modifier
                            .width(0.7.dp)
                            .height(34.dp)
                            .background(MmColors.divider)
                    )
                    BudgetFigure(
                        label = if (remaining >= 0L) "Remaining" else "Over by",
                        amount = Money(if (remaining >= 0L) remaining else -remaining),
                        tint = statusColor,
                        modifier = Modifier.weight(1f).padding(start = MmSpacing.lg)
                    )
                }
            }

            MmCard {
                Text("Spend trend", style = MmType.label, color = MmColors.textSecondary)
                Spacer(Modifier.height(MmSpacing.sm))
                if (state.trend.isEmpty()) {
                    MmEmptyState(
                        icon = Icons.Filled.MonetizationOn,
                        title = "No spend history yet",
                        message = "Your last six months of spending will appear here."
                    )
                } else {
                    SpendTrendChart(
                        trend = state.trend,
                        budgetMinorUnits = budget,
                        modifier = Modifier.fillMaxWidth().height(130.dp)
                    )
                    Spacer(Modifier.height(MmSpacing.sm))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MmLegendDot(MmColors.chartSeries)
                        Spacer(Modifier.padding(start = 6.dp))
                        Text(
                            "Monthly spend",
                            style = MmType.caption,
                            color = MmColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (budget > 0L) {
                            Spacer(Modifier.padding(start = MmSpacing.md))
                            MmLegendDot(MmColors.budget)
                            Spacer(Modifier.padding(start = 6.dp))
                            Text(
                                "Budget",
                                style = MmType.caption,
                                color = MmColors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                    }
                }
            }

            MmCard {
                Text("Set your budget", style = MmType.label, color = MmColors.textSecondary)
                Spacer(Modifier.height(MmSpacing.md))
                MmAmountField(
                    value = state.budgetInputText,
                    onValueChange = viewModel::onBudgetInputChange,
                    label = "Monthly budget",
                    supportingText = "Set to zero to turn the budget off."
                )
                Spacer(Modifier.height(MmSpacing.md))
                Text(
                    "\"Safe to spend\" is calculated by deducting this month's spend from your " +
                        "budget, so you always know what is genuinely left. Without a budget it " +
                        "instead shows your available cash minus scheduled bills.",
                    style = MmType.caption,
                    color = MmColors.textSecondary
                )
                Spacer(Modifier.height(MmSpacing.lg))
                MmPrimaryButton(
                    text = "Save budget",
                    onClick = viewModel::save,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun BudgetStatusPill(progress: Float, tint: Color) {
    val label = when {
        progress < 0.75f -> "ON TRACK"
        progress < 1f -> "NEAR LIMIT"
        progress <= 1.01f -> "AT LIMIT"
        else -> "OVER BUDGET"
    }
    Text(
        label,
        style = MmType.caption.copy(
            fontSize = 11.sp,
            letterSpacing = 0.5.sp,
            fontWeight = FontWeight.Bold
        ),
        color = tint,
        maxLines = 1,
        modifier = Modifier
            .background(tint.copy(alpha = 0.11f), mmSquircle(10.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp)
    )
}

@Composable
private fun BudgetFigure(label: String, amount: Money, tint: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MmType.caption, color = MmColors.textSecondary, maxLines = 1)
        Spacer(Modifier.height(3.dp))
        Text(
            MoneyFormat.rupeesNoDecimals(amount),
            style = MmType.amountRow,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SpendTrendChart(trend: List<MonthSpend>, budgetMinorUnits: Long, modifier: Modifier = Modifier) {
    val maxVal = maxOf(trend.maxOf { it.amount }, budgetMinorUnits, 1L)
    val lineColor = MmColors.chartSeries
    val budgetColor = MmColors.warning
    val gridColor = MmColors.divider
    val pointCoreColor = MmColors.surface

    Column(modifier) {
        Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
            fun yFor(value: Long) =
                size.height - (value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * size.height

            // Quiet horizontal guides give the trend a scale without turning the card
            // into a dense spreadsheet. The baseline is slightly stronger.
            for (step in 1..3) {
                val y = size.height * step / 4f
                drawLine(
                    color = gridColor.copy(alpha = 0.42f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
            }
            drawLine(
                color = gridColor.copy(alpha = 0.72f),
                start = Offset(0f, size.height - 1f),
                end = Offset(size.width, size.height - 1f),
                strokeWidth = 1.3f
            )

            val stepX = size.width / (trend.size - 1).coerceAtLeast(1)
            val points = trend.mapIndexed { index, month ->
                Offset(index * stepX, yFor(month.amount))
            }

            if (points.isNotEmpty()) {
                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (index in 1 until points.size) {
                        val previous = points[index - 1]
                        val current = points[index]
                        val middleX = (previous.x + current.x) / 2f
                        cubicTo(
                            middleX, previous.y,
                            middleX, current.y,
                            current.x, current.y
                        )
                    }
                }
                val areaPath = Path().apply {
                    moveTo(points.first().x, size.height)
                    lineTo(points.first().x, points.first().y)
                    for (index in 1 until points.size) {
                        val previous = points[index - 1]
                        val current = points[index]
                        val middleX = (previous.x + current.x) / 2f
                        cubicTo(
                            middleX, previous.y,
                            middleX, current.y,
                            current.x, current.y
                        )
                    }
                    lineTo(points.last().x, size.height)
                    close()
                }

                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lineColor.copy(alpha = 0.20f),
                            lineColor.copy(alpha = 0.01f)
                        ),
                        startY = 0f,
                        endY = size.height
                    )
                )
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                points.forEach { point ->
                    drawCircle(
                        color = lineColor.copy(alpha = 0.16f),
                        radius = 9f,
                        center = point
                    )
                    drawCircle(color = lineColor, radius = 5f, center = point)
                    drawCircle(color = pointCoreColor, radius = 2.2f, center = point)
                }
            }

            // The budget threshold remains distinct from the spend curve but doesn't
            // compete with it; it is the reference line, not another data series.
            if (budgetMinorUnits > 0L) {
                val y = yFor(budgetMinorUnits)
                drawLine(
                    color = budgetColor.copy(alpha = 0.86f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.8f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 7f))
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            trend.forEach { month ->
                Text(
                    month.label,
                    fontSize = 11.sp,
                    color = MmColors.textSecondary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}
