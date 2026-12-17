package com.moneymanager.app.ui.modern.screens.importer

import com.moneymanager.app.ui.components.mmSquircle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moneymanager.app.data.repository.ImportCommitResult
import com.moneymanager.app.importer.csv.RowProblem
import com.moneymanager.app.ui.components.MmSquircleShape
import com.moneymanager.app.ui.components.MmSecondaryButton
import com.moneymanager.app.ui.components.MmCard
import com.moneymanager.app.ui.components.MmIconBadge
import com.moneymanager.app.ui.components.MmInfoRow
import com.moneymanager.app.ui.components.MmPill
import com.moneymanager.app.ui.components.MmProgressBar
import com.moneymanager.app.ui.components.MmSectionHeader
import com.moneymanager.app.ui.components.MoneyManagerTopBar
import com.moneymanager.app.ui.theme.LocalMmAmoledEnabled
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.moneymanager.app.ui.components.MmPrimaryButton
import com.moneymanager.app.ui.components.MmTextButton
import com.moneymanager.app.ui.components.MmSpotlightPanel
import com.moneymanager.app.ui.components.revealOnAppear
import androidx.compose.foundation.verticalScroll
import com.moneymanager.app.ui.importer.ImportUiState
import com.moneymanager.app.ui.importer.ImportViewModel

/**
 * Statement import. Every stage has a visible state - idle, analysing with real progress,
 * a preview you must confirm, committing with live counts, a success summary that names what
 * was skipped, and an error with a retry. Nothing is written until the preview is confirmed.
 */
@Composable
fun ImportScreen(
    onBack: () -> Unit,
    onImportComplete: () -> Unit,
    viewModel: ImportViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.onFilePicked(it) }
    }

    Column(Modifier.fillMaxSize().background(MmColors.background)) {
        MoneyManagerTopBar(
            title = "Import statement",
            subtitle = "Moneyview consolidated CSV",
            onBack = onBack,
        )

        when (val s = state) {
            is ImportUiState.Idle -> IdleContent(onPick = { launcher.launch(arrayOf("text/*", "application/*", "*/*")) })

            is ImportUiState.Analyzing -> ImportProgress(
                title = "Analyzing file",
                detail = "Reading and validating rows before anything is saved.",
                processed = s.loadedLines,
                total = s.totalLines,
                unit = "lines"
            )

            is ImportUiState.PreviewReady -> PreviewContent(
                state = s,
                onConfirm = viewModel::confirmImport,
                onCancel = viewModel::reset
            )

            is ImportUiState.Committing -> ImportProgress(
                title = "Importing transactions",
                detail = "Saving reviewed rows to your ledger.",
                processed = s.processed,
                total = s.total,
                unit = "rows",
                imported = s.imported,
                duplicates = s.duplicates
            )

            is ImportUiState.Done -> DoneContent(result = s.result, onDone = onImportComplete)

            is ImportUiState.Error -> ErrorContent(message = s.message, onRetry = { viewModel.reset() })
        }
    }
}

@Composable
private fun IdleContent(onPick: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(MmSpacing.screen)
            .revealOnAppear(),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.lg)
    ) {
        MmSpotlightPanel(
            eyebrow = "MONEYVIEW CSV",
            title = "Your history, in one place",
            description = "Bring accounts, categories and transactions into your ledger with a review step before anything is saved.",
            icon = Icons.Filled.Description,
            tint = MmColors.accent
        )
        MmCard {
            Text("Import with confidence", style = MmType.sectionTitle, color = MmColors.textPrimary)
            Spacer(Modifier.height(MmSpacing.md))
            listOf(
                "Every row is parsed and validated.",
                "You review the preview before data is written.",
                "Exact rows already imported are skipped."
            ).forEachIndexed { index, line ->
                Row(Modifier.padding(vertical = MmSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(25.dp).background(MmColors.accent.copy(alpha = 0.12f), RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${index + 1}", style = MmType.caption, color = MmColors.accent)
                    }
                    Spacer(Modifier.width(MmSpacing.md))
                    Text(line, style = MmType.body, color = MmColors.textSecondary)
                }
            }
        }

        MmPrimaryButton(
            text = "Choose CSV file",
            onClick = onPick,
            icon = Icons.Filled.UploadFile,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun IndeterminateProgressLine() {
    val transition = rememberInfiniteTransition(label = "importProgress")
    val slide by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "importProgressSlide"
    )
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(8.dp)
            .background(MmColors.surfaceContainerHigh, RoundedCornerShape(999.dp))
    ) {
        val segmentWidth = maxWidth * 0.35f
        val travelPx = with(LocalDensity.current) { (maxWidth - segmentWidth).toPx() }
        Box(
            Modifier
                .width(segmentWidth)
                .height(8.dp)
                .graphicsLayer { translationX = slide * travelPx }
                .background(MmColors.accent, RoundedCornerShape(999.dp))
        )
    }
}

@Composable
private fun ImportProgress(
    title: String,
    detail: String,
    processed: Int,
    total: Int,
    unit: String,
    imported: Int = 0,
    duplicates: Int = 0
) {
    val hasKnownTotal = total > 0
    val safeTotal = total.coerceAtLeast(1)
    val fraction = if (hasKnownTotal) (processed.toFloat() / safeTotal).coerceIn(0f, 1f) else 0f
    val processedLabel = if (hasKnownTotal) {
        "${processed.coerceAtMost(total)} of $total $unit"
    } else {
        "$processed $unit processed"
    }
    val statusLabel = if (hasKnownTotal) {
        "${(fraction * 100).toInt()}% complete"
    } else {
        "Calculating total"
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(MmSpacing.screen)
            .revealOnAppear(),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.md)
    ) {
        MmCard {
            Row(verticalAlignment = Alignment.Top) {
                MmIconBadge(icon = Icons.Filled.UploadFile, tint = MmColors.accent, size = 46.dp)
                Spacer(Modifier.width(MmSpacing.md))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MmType.sectionTitle, color = MmColors.textPrimary)
                    Spacer(Modifier.height(MmSpacing.xs))
                    Text(detail, style = MmType.caption, color = MmColors.textSecondary)
                }
            }
            Spacer(Modifier.height(MmSpacing.lg))

            if (hasKnownTotal) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(processedLabel, style = MmType.body, color = MmColors.textPrimary, modifier = Modifier.weight(1f))
                    MmPill("${(fraction * 100).toInt()}%", tint = MmColors.accent, filled = true)
                }
                Spacer(Modifier.height(MmSpacing.sm))
                MmProgressBar(fraction = fraction, color = MmColors.accent, height = 8.dp)
                Spacer(Modifier.height(MmSpacing.sm))
                Text(statusLabel, style = MmType.caption, color = MmColors.textSecondary)
            } else {
                Text(processedLabel, style = MmType.body, color = MmColors.textPrimary)
                Spacer(Modifier.height(MmSpacing.sm))
                IndeterminateProgressLine()
                Spacer(Modifier.height(MmSpacing.sm))
                Text(statusLabel, style = MmType.caption, color = MmColors.textSecondary)
            }

            if (imported > 0 || duplicates > 0) {
                Spacer(Modifier.height(MmSpacing.md))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(MmSpacing.xs)
                ) {
                    MmPill("$imported imported", tint = MmColors.income, filled = true)
                    MmPill("$duplicates already imported", tint = MmColors.textSecondary, filled = false)
                }
            }
        }
    }
}

@Composable
private fun DoneContent(
    result: ImportCommitResult,
    onDone: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(MmSpacing.screen)
            .revealOnAppear(),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.md)
    ) {
        MmCard {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                MmIconBadge(icon = Icons.Filled.CheckCircle, tint = MmColors.income, size = 56.dp)
                Spacer(Modifier.height(MmSpacing.md))
                Text("Import complete", style = MmType.sectionTitle, color = MmColors.textPrimary)
                Text(
                    "${result.rowsImported} transactions added",
                    style = MmType.caption,
                    color = MmColors.textSecondary
                )
            }
            Spacer(Modifier.height(MmSpacing.md))
            MmInfoRow("Imported", "${result.rowsImported}")
            MmInfoRow("Already-imported rows skipped", "${result.rowsSkippedAsDuplicate}")
            MmInfoRow(
                "Needs review",
                "${result.rowsWithProblems}".takeIf { result.rowsWithProblems > 0 }
            )
        }
        MmPrimaryButton(
            text = "Go to dashboard",
            onClick = onDone,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ErrorContent(message: String, onRetry: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(MmSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.md)
    ) {
        MmCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MmIconBadge(icon = Icons.Filled.ErrorOutline, tint = MmColors.expense, size = 46.dp)
                Spacer(Modifier.width(MmSpacing.md))
                Column(Modifier.weight(1f)) {
                    Text("Import failed", style = MmType.sectionTitle, color = MmColors.textPrimary)
                    Text(message, style = MmType.caption, color = MmColors.textSecondary)
                }
            }
        }
        MmSecondaryButton(
            text = "Try another file",
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PreviewContent(
    state: ImportUiState.PreviewReady,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val preview = state.preview
    val dateFmt = DateTimeFormatter.ofPattern("dd MMM yyyy")
    val zone = ZoneId.of("Asia/Kolkata")
    val startStr = preview.dateRangeStartEpochMillis
        ?.let { dateFmt.format(Instant.ofEpochMilli(it).atZone(zone)) } ?: "—"
    val endStr = preview.dateRangeEndEpochMillis
        ?.let { dateFmt.format(Instant.ofEpochMilli(it).atZone(zone)) } ?: "—"
    val matchRows = preview.withinFileMatchRowCount
    val readyRows = preview.semanticallyValidRows

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .revealOnAppear(),
        contentPadding = PaddingValues(
            start = MmSpacing.lg,
            end = MmSpacing.lg,
            top = MmSpacing.lg,
            bottom = MmSpacing.xxl
        ),
        verticalArrangement = Arrangement.Top
    ) {
        item(key = "summary") {
            MmCard {
                Text("Review before import", style = MmType.caption, color = MmColors.textSecondary)
                Spacer(Modifier.height(MmSpacing.xs))
                Text(
                    state.fileName,
                    style = MmType.sectionTitle,
                    color = MmColors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(MmSpacing.sm))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(MmSpacing.xs)
                ) {
                    MmPill("$readyRows ready", tint = MmColors.income, filled = true)
                    if (preview.problemRows.isNotEmpty()) {
                        MmPill("${preview.problemRows.size} excluded", tint = MmColors.warning, filled = false)
                    }
                    if (matchRows > 0) {
                        MmPill("$matchRows matching", tint = MmColors.textSecondary, filled = false)
                    }
                }
                Spacer(Modifier.height(MmSpacing.md))
                MmInfoRow("Total rows in file", "${preview.totalRows}")
                MmInfoRow("Ready to import", "$readyRows")
                MmInfoRow("Rows not imported", "${preview.problemRows.size}")
                MmInfoRow("Same details in this file", "$matchRows")
                MmInfoRow("Previously imported rows", "Checked on confirm")
                MmInfoRow("Accounts found", "${preview.accountsDiscovered.size}")
                MmInfoRow("Categories found", "${preview.categoriesDiscovered.size}")
                MmInfoRow("Date range", "$startStr – $endStr", showWhenBlank = true)
                Spacer(Modifier.height(MmSpacing.sm))
                Text(
                    "Matching rows here are all kept. Exact statement rows imported earlier are skipped when you confirm.",
                    style = MmType.caption,
                    color = MmColors.textSecondary
                )
            }
            Spacer(Modifier.height(MmSpacing.md))
        }

        if (preview.problemRows.isNotEmpty()) {
            item(key = "problem-header") {
                MmSectionHeader(
                    title = "Rows that will not be imported",
                    subtitle = "Malformed or unparseable source rows."
                )
                Spacer(Modifier.height(MmSpacing.sm))
            }
            itemsIndexed(
                items = preview.problemRows,
                key = { _, problem -> "problem-${problem.rowNumber}" },
                contentType = { _, _ -> "problem-row" }
            ) { index, problem ->
                ProblemRow(
                    problem = problem,
                    isFirst = index == 0,
                    isLast = index == preview.problemRows.lastIndex
                )
            }
            item(key = "problem-tail") {
                Spacer(Modifier.height(MmSpacing.md))
            }
        }

        item(key = "confirm") {
            MmCard {
                Text("Ready to confirm", style = MmType.caption, color = MmColors.textSecondary)
                Spacer(Modifier.height(MmSpacing.xs))
                Text(
                    if (readyRows > 0) "$readyRows transactions will be added to your ledger."
                    else "No valid transactions to import.",
                    style = MmType.sectionTitle,
                    color = MmColors.textPrimary
                )
                Spacer(Modifier.height(MmSpacing.xs))
                if (preview.problemRows.isNotEmpty()) {
                    Text(
                        "${preview.problemRows.size} row(s) will not be imported.",
                        style = MmType.caption,
                        color = MmColors.textSecondary
                    )
                }
                if (matchRows > 0) {
                    Text(
                        "$matchRows row(s) match another row in this file and will still be added.",
                        style = MmType.caption,
                        color = MmColors.textSecondary
                    )
                }
                Spacer(Modifier.height(MmSpacing.md))
                MmPrimaryButton(
                    text = if (readyRows > 0) "Import $readyRows transactions" else "No transactions to import",
                    onClick = onConfirm,
                    enabled = readyRows > 0,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(MmSpacing.sm))
                MmTextButton(
                    text = "Cancel",
                    onClick = onCancel,
                    modifier = Modifier.fillMaxWidth(),
                    contentColor = MmColors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun ProblemRow(problem: RowProblem, isFirst: Boolean, isLast: Boolean) {
    val radius = 24.dp
    val shape = MmSquircleShape(
        topStart = CornerSize(if (isFirst) radius else 0.dp),
        topEnd = CornerSize(if (isFirst) radius else 0.dp),
        bottomEnd = CornerSize(if (isLast) radius else 0.dp),
        bottomStart = CornerSize(if (isLast) radius else 0.dp)
    )
    val amoledBorder = LocalMmAmoledEnabled.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(MmColors.surface, shape)
            .then(
                if (amoledBorder) {
                    Modifier.border(BorderStroke(0.6.dp, MmColors.cardBorder.copy(alpha = 0.55f)), shape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = MmSpacing.md, vertical = MmSpacing.sm)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            MmIconBadge(icon = Icons.Filled.ErrorOutline, tint = MmColors.warning, size = 30.dp)
            Spacer(Modifier.width(MmSpacing.sm))
            Column(Modifier.weight(1f)) {
                Text("Row #${problem.rowNumber}", style = MmType.body, color = MmColors.textPrimary)
                Spacer(Modifier.height(2.dp))
                Text(problem.reason, style = MmType.caption, color = MmColors.textSecondary)
            }
        }
    }
    if (!isLast) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MmColors.outline.copy(alpha = 0.35f))
        )
    }
}
