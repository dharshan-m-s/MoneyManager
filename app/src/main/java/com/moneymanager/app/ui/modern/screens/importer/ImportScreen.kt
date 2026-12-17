package com.moneymanager.app.ui.modern.screens.importer

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moneymanager.app.data.repository.ImportCommitResult
import com.moneymanager.app.importer.csv.RowProblem
import com.moneymanager.app.ui.components.MmIconBadge
import com.moneymanager.app.ui.components.MmInsetDivider
import com.moneymanager.app.ui.components.MmPill
import com.moneymanager.app.ui.components.MmPrimaryButton
import com.moneymanager.app.ui.components.MmProgressBar
import com.moneymanager.app.ui.components.MmSquircleShape
import com.moneymanager.app.ui.components.MmTextButton
import com.moneymanager.app.ui.components.MoneyManagerTopBar
import com.moneymanager.app.ui.components.mmSquircle
import com.moneymanager.app.ui.components.pressableClick
import com.moneymanager.app.ui.components.revealOnAppear
import com.moneymanager.app.ui.importer.ImportUiState
import com.moneymanager.app.ui.importer.ImportViewModel
import com.moneymanager.app.ui.theme.LocalMmAmoledEnabled
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val IMPORT_MIME_TYPES = arrayOf("text/*", "application/*", "*/*")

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
    val pickFile: () -> Unit = { launcher.launch(IMPORT_MIME_TYPES) }

    val (barTitle, barSubtitle) = when (state) {
        is ImportUiState.Idle -> "Import statement" to "Review before saving"
        is ImportUiState.Analyzing -> "Reading statement" to "Checking every row"
        is ImportUiState.PreviewReady -> "Review import" to "Nothing saved yet"
        is ImportUiState.Committing -> "Importing" to "Saving reviewed rows"
        is ImportUiState.Done -> "Import complete" to "Statement reviewed"
        is ImportUiState.Error -> "Import issue" to "No changes were made"
    }

    Column(Modifier.fillMaxSize().background(MmColors.background)) {
        MoneyManagerTopBar(
            title = barTitle,
            subtitle = barSubtitle,
            onBack = onBack
        )

        when (val s = state) {
            is ImportUiState.Idle -> IdleContent(onPick = pickFile)

            is ImportUiState.Analyzing -> ProgressStage(
                icon = Icons.Filled.Description,
                eyebrow = "READING FILE",
                title = "Analyzing statement",
                detail = "Rows are checked before you see the preview. Nothing is saved yet.",
                processed = s.loadedLines,
                total = s.totalLines,
                unit = "lines",
                showPercent = true
            )

            is ImportUiState.PreviewReady -> PreviewContent(
                state = s,
                onConfirm = viewModel::confirmImport,
                onCancel = viewModel::reset,
                onPick = pickFile
            )

            is ImportUiState.Committing -> ProgressStage(
                icon = Icons.Filled.UploadFile,
                eyebrow = "SAVING",
                title = "Importing transactions",
                detail = "Reviewed rows are being written to your ledger.",
                processed = s.processed,
                total = s.total,
                unit = "rows",
                showPercent = false,
                imported = s.imported,
                duplicates = s.duplicates
            )

            is ImportUiState.Done -> DoneContent(
                result = s.result,
                onDone = onImportComplete,
                onImportAgain = viewModel::reset
            )

            is ImportUiState.Error -> ErrorContent(
                message = s.message,
                onRetry = pickFile,
                onBack = onBack
            )
        }
    }
}

// ------------------------------------------------------------------------------------------------
// Idle
// ------------------------------------------------------------------------------------------------

@Composable
private fun IdleContent(onPick: () -> Unit) {
    val shape = mmSquircle(26.dp)
    val amoled = LocalMmAmoledEnabled.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(MmSpacing.screen)
            .revealOnAppear(),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.md)
    ) {
        Spacer(Modifier.height(MmSpacing.xl))
        Text(
            "MONEYVIEW CSV",
            style = eyebrowStyle(),
            color = MmColors.accent
        )
        Text(
            "Bring your history in.",
            style = MmType.screenTitle,
            color = MmColors.textPrimary
        )
        Text(
            "Choose a statement, review every row, then decide what joins your ledger.",
            style = MmType.body,
            color = MmColors.textSecondary
        )

        Spacer(Modifier.height(MmSpacing.md))

        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MmColors.surface)
                .then(
                    if (amoled) {
                        Modifier.border(BorderStroke(0.6.dp, MmColors.cardBorder.copy(alpha = 0.55f)), shape)
                    } else {
                        Modifier
                    }
                )
                .padding(MmSpacing.xl)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                MmIconBadge(icon = Icons.Filled.UploadFile, tint = MmColors.accent, size = 46.dp)
                Spacer(Modifier.width(MmSpacing.md))
                Column(Modifier.weight(1f)) {
                    Text("Select a CSV file", style = MmType.sectionTitle, color = MmColors.textPrimary)
                    Spacer(Modifier.height(MmSpacing.xs))
                    Text(
                        "Moneyview consolidated statements are supported.",
                        style = MmType.caption,
                        color = MmColors.textSecondary
                    )
                }
            }
            Spacer(Modifier.height(MmSpacing.lg))
            MmInsetDivider(startIndent = 0.dp, endIndent = 0.dp)
            Spacer(Modifier.height(MmSpacing.md))
            MmPrimaryButton(
                text = "Choose CSV file",
                onClick = onPick,
                icon = Icons.Filled.UploadFile,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(MmSpacing.sm))
            Text(
                "The file is reviewed before anything is saved.",
                style = MmType.caption,
                color = MmColors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ------------------------------------------------------------------------------------------------
// Analyzing and committing
// ------------------------------------------------------------------------------------------------

@Composable
private fun ProgressStage(
    icon: ImageVector,
    eyebrow: String,
    title: String,
    detail: String,
    processed: Int,
    total: Int,
    unit: String,
    showPercent: Boolean,
    imported: Int? = null,
    duplicates: Int? = null
) {
    val hasKnownTotal = total > 0
    val shownProcessed = if (hasKnownTotal) processed.coerceAtMost(total) else processed
    val fraction = if (hasKnownTotal) shownProcessed.toFloat() / total.toFloat() else 0f
    val percent = (fraction * 100).toInt()
    val countLabel = if (hasKnownTotal) {
        "$shownProcessed of $total $unit"
    } else {
        "$processed $unit processed"
    }
    val statusLabel = when {
        !hasKnownTotal -> "Finding the row count"
        showPercent -> "Rows checked so far"
        else -> "Writing the reviewed rows"
    }
    val shape = mmSquircle(28.dp)
    val amoled = LocalMmAmoledEnabled.current

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(MmColors.background)
    ) {
        val breathingRoom = (maxHeight * 0.08f).coerceAtLeast(MmSpacing.lg)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(MmSpacing.screen)
                .revealOnAppear(),
            verticalArrangement = Arrangement.spacedBy(MmSpacing.md)
        ) {
            Spacer(Modifier.height(breathingRoom))

            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(MmColors.surface)
                    .then(
                        if (amoled) {
                            Modifier.border(BorderStroke(0.6.dp, MmColors.cardBorder.copy(alpha = 0.55f)), shape)
                        } else {
                            Modifier
                        }
                    )
                    .padding(MmSpacing.xl)
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    MmIconBadge(icon = icon, tint = MmColors.accent, size = 46.dp)
                    Spacer(Modifier.width(MmSpacing.md))
                    Column(Modifier.weight(1f)) {
                        Text(eyebrow.uppercase(), style = eyebrowStyle(), color = MmColors.accent)
                        Spacer(Modifier.height(MmSpacing.xxs))
                        Text(title, style = MmType.sectionTitle, color = MmColors.textPrimary)
                        Spacer(Modifier.height(MmSpacing.xs))
                        Text(detail, style = MmType.caption, color = MmColors.textSecondary)
                    }
                }

                Spacer(Modifier.height(MmSpacing.xl))
                Text(
                    countLabel,
                    style = MmType.amountLarge,
                    color = MmColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(MmSpacing.sm))
                if (hasKnownTotal) {
                    MmProgressBar(fraction = fraction, color = MmColors.accent, height = 10.dp)
                } else {
                    IndeterminateProgressLine(height = 10.dp)
                }
                Spacer(Modifier.height(MmSpacing.sm))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hasKnownTotal && showPercent) {
                        MmPill("$percent%", tint = MmColors.accent, filled = true)
                        Spacer(Modifier.width(MmSpacing.sm))
                    }
                    Text(statusLabel, style = MmType.caption, color = MmColors.textSecondary)
                }

                if (imported != null || duplicates != null) {
                    Spacer(Modifier.height(MmSpacing.md))
                    MmInsetDivider(startIndent = 0.dp, endIndent = 0.dp)
                    Spacer(Modifier.height(MmSpacing.md))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(MmSpacing.xs)
                    ) {
                        MmPill("${imported ?: 0} imported", tint = MmColors.income, filled = true)
                        MmPill(
                            "${duplicates ?: 0} already imported",
                            tint = MmColors.textSecondary,
                            filled = false
                        )
                    }
                }
            }

            Spacer(Modifier.height(breathingRoom))
        }
    }
}

@Composable
private fun IndeterminateProgressLine(height: Dp = 8.dp) {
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
            .height(height)
            .background(MmColors.surfaceContainerHigh, RoundedCornerShape(999.dp))
    ) {
        val segmentWidth = maxWidth * 0.34f
        val travelPx = with(LocalDensity.current) { (maxWidth - segmentWidth).toPx() }
        Box(
            Modifier
                .width(segmentWidth)
                .height(height)
                .graphicsLayer { translationX = slide * travelPx }
                .background(MmColors.accent, RoundedCornerShape(999.dp))
        )
    }
}

// ------------------------------------------------------------------------------------------------
// Preview
// ------------------------------------------------------------------------------------------------

@Composable
private fun PreviewContent(
    state: ImportUiState.PreviewReady,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onPick: () -> Unit
) {
    val preview = state.preview
    val readyRows = preview.semanticallyValidRows
    val excludedRows = preview.problemRows.size
    val matchRows = preview.withinFileMatchRowCount
    val dateFmt = DateTimeFormatter.ofPattern("dd MMM yyyy")
    val zone = ZoneId.of("Asia/Kolkata")
    val startStr = preview.dateRangeStartEpochMillis
        ?.let { dateFmt.format(Instant.ofEpochMilli(it).atZone(zone)) } ?: "—"
    val endStr = preview.dateRangeEndEpochMillis
        ?.let { dateFmt.format(Instant.ofEpochMilli(it).atZone(zone)) } ?: "—"
    val dateRange = if (startStr == "—" && endStr == "—") "Not available" else "$startStr – $endStr"
    val accountLabels = preview.accountsDiscovered.map { it.bankName ?: it.accountType }
    val categoryLabels = preview.categoriesDiscovered

    var footerHeightPx by remember { mutableIntStateOf(0) }
    val footerHeight = with(LocalDensity.current) { footerHeightPx.toDp() }

    Box(Modifier.fillMaxSize().background(MmColors.background)) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .revealOnAppear(),
            contentPadding = PaddingValues(
                start = MmSpacing.lg,
                end = MmSpacing.lg,
                top = MmSpacing.lg,
                bottom = footerHeight + MmSpacing.lg
            ),
            verticalArrangement = Arrangement.Top
        ) {
            item(key = "preview-header") {
                PreviewHeader(state.fileName)
                Spacer(Modifier.height(MmSpacing.md))
            }

            item(key = "preview-overview") {
                ImportOverview(readyRows = readyRows, excludedRows = excludedRows, matchRows = matchRows)
                Spacer(Modifier.height(MmSpacing.md))
            }

            if (matchRows > 0) {
                item(key = "preview-matches") {
                    MatchNotice(matchRows)
                    Spacer(Modifier.height(MmSpacing.md))
                }
            }

            item(key = "preview-details") {
                FileDetails(
                    dateRange = dateRange,
                    accountLabels = accountLabels,
                    categoryLabels = categoryLabels
                )
                Spacer(Modifier.height(MmSpacing.lg))
            }

            if (readyRows == 0) {
                item(key = "preview-empty") {
                    NoValidRows(
                        message = if (preview.totalRows == 0) {
                            "This file has no rows to review. Choose a statement with transactions."
                        } else {
                            "No valid transactions were found. Check the excluded rows or choose another file."
                        }
                    )
                    Spacer(Modifier.height(MmSpacing.md))
                }
            }

            if (preview.problemRows.isNotEmpty()) {
                item(key = "preview-excluded-title") {
                    PreviewSectionTitle(
                        title = "Rows that will not be imported",
                        subtitle = "Malformed or unparseable source rows. Amounts stay in the source file."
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
                item(key = "preview-excluded-tail") {
                    Spacer(Modifier.height(MmSpacing.md))
                }
            }
        }

        PreviewFooter(
            readyRows = readyRows,
            excludedRows = excludedRows,
            onConfirm = onConfirm,
            onCancel = onCancel,
            onPick = onPick,
            onHeightChanged = { footerHeightPx = it }
        )
    }
}

@Composable
private fun PreviewHeader(fileName: String) {
    Column(Modifier.fillMaxWidth()) {
        Text("REVIEW IMPORT", style = eyebrowStyle(), color = MmColors.accent)
        Spacer(Modifier.height(MmSpacing.xs))
        Text(
            fileName,
            style = MmType.sectionTitle,
            color = MmColors.textPrimary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(MmSpacing.sm))
        Text(
            "Nothing has been saved. Confirm only after this preview looks right.",
            style = MmType.caption,
            color = MmColors.textSecondary
        )
    }
}

@Composable
private fun ImportOverview(readyRows: Int, excludedRows: Int, matchRows: Int) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compact = maxWidth < 320.dp
        val readyStyle = if (compact) {
            MmType.amountLarge.copy(fontSize = 30.sp, lineHeight = 36.sp)
        } else {
            MmType.amountHero.copy(fontSize = 40.sp, lineHeight = 46.sp)
        }
        val shape = mmSquircle(26.dp)
        val amoled = LocalMmAmoledEnabled.current

        Row(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MmColors.surface)
                .then(
                    if (amoled) {
                        Modifier.border(BorderStroke(0.6.dp, MmColors.cardBorder.copy(alpha = 0.55f)), shape)
                    } else {
                        Modifier
                    }
                )
                .padding(MmSpacing.lg)
        ) {
            Column(Modifier.weight(1.1f)) {
                Text(
                    "$readyRows",
                    style = readyStyle,
                    color = MmColors.textPrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(MmSpacing.xs))
                Text("Ready to import", style = MmType.label, color = MmColors.textSecondary)
            }
            Spacer(Modifier.width(MmSpacing.md))
            Box(
                Modifier
                    .width(1.dp)
                    .height(if (compact) 64.dp else 80.dp)
                    .background(MmColors.divider)
            )
            Spacer(Modifier.width(MmSpacing.md))
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)
            ) {
                OverviewMetric(
                    label = "Excluded",
                    value = "$excludedRows",
                    tint = if (excludedRows > 0) MmColors.warning else MmColors.textTertiary
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(0.7.dp)
                        .background(MmColors.divider.copy(alpha = 0.8f))
                )
                OverviewMetric(
                    label = "Same details",
                    value = "$matchRows",
                    tint = MmColors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun OverviewMetric(label: String, value: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(value, style = MmType.amountRow, color = tint, maxLines = 1)
        Spacer(Modifier.width(MmSpacing.sm))
        Text(
            label,
            style = MmType.caption,
            color = MmColors.textSecondary,
            modifier = Modifier.weight(1f),
            maxLines = 2
        )
    }
}

@Composable
private fun MatchNotice(matchRows: Int) {
    val shape = mmSquircle(22.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MmColors.surfaceContainer)
            .border(BorderStroke(0.7.dp, MmColors.outline.copy(alpha = 0.3f)), shape)
            .padding(MmSpacing.md),
        verticalAlignment = Alignment.Top
    ) {
        MmIconBadge(icon = Icons.Filled.Info, tint = MmColors.textSecondary, size = 32.dp)
        Spacer(Modifier.width(MmSpacing.sm))
        Column(Modifier.weight(1f)) {
            Text(
                "$matchRows rows share financial details",
                style = MmType.label,
                color = MmColors.textPrimary
            )
            Spacer(Modifier.height(MmSpacing.xxs))
            Text(
                "These are review hints, not exclusions. Every source row stays importable. Exact rows imported earlier are skipped on confirm.",
                style = MmType.caption,
                color = MmColors.textSecondary
            )
        }
    }
}

@Composable
private fun FileDetails(
    dateRange: String,
    accountLabels: List<String>,
    categoryLabels: List<String>
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val shape = mmSquircle(24.dp)
    val amoled = LocalMmAmoledEnabled.current

    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MmColors.surface)
            .then(
                if (amoled) {
                    Modifier.border(BorderStroke(0.6.dp, MmColors.cardBorder.copy(alpha = 0.55f)), shape)
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .pressableClick { expanded = !expanded }
                .padding(MmSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MmIconBadge(icon = Icons.Filled.Description, tint = MmColors.textSecondary, size = 32.dp)
            Spacer(Modifier.width(MmSpacing.sm))
            Column(Modifier.weight(1f)) {
                Text("File details", style = MmType.label, color = MmColors.textPrimary)
                Text(
                    "Date range, accounts and categories",
                    style = MmType.caption,
                    color = MmColors.textSecondary
                )
            }
            MmIconBadge(
                icon = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                tint = MmColors.textSecondary,
                backgroundColor = MmColors.surface,
                size = 26.dp,
                modifier = Modifier.semantics(mergeDescendants = true) {
                    contentDescription = if (expanded) "Hide file details" else "Show file details"
                }
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MmSpacing.md, vertical = MmSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(MmSpacing.xs)
            ) {
                MmInsetDivider(startIndent = 0.dp, endIndent = 0.dp)
                DetailLine("Date range", dateRange)
                DetailLine("Accounts found", detailLabels(accountLabels))
                DetailLine("Categories found", detailLabels(categoryLabels))
            }
        }
    }
}

private fun detailLabels(items: List<String>): String {
    if (items.isEmpty()) return "None found"
    val shown = items.take(6).joinToString(", ")
    return if (items.size > 6) "$shown +${items.size - 6} more" else shown
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = MmSpacing.xs)) {
        Text(label, style = MmType.caption, color = MmColors.textSecondary)
        Spacer(Modifier.height(MmSpacing.xxs))
        Text(value, style = MmType.label, color = MmColors.textPrimary)
    }
}

@Composable
private fun PreviewSectionTitle(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, style = MmType.label, color = MmColors.textPrimary)
        Spacer(Modifier.height(MmSpacing.xxs))
        Text(subtitle, style = MmType.caption, color = MmColors.textSecondary)
    }
}

@Composable
private fun ProblemRow(problem: RowProblem, isFirst: Boolean, isLast: Boolean) {
    val radius = 22.dp
    val shape = MmSquircleShape(
        topStart = CornerSize(if (isFirst) radius else 0.dp),
        topEnd = CornerSize(if (isFirst) radius else 0.dp),
        bottomEnd = CornerSize(if (isLast) radius else 0.dp),
        bottomStart = CornerSize(if (isLast) radius else 0.dp)
    )
    Column(
        Modifier
            .fillMaxWidth()
            .background(MmColors.surface, shape)
            .padding(horizontal = MmSpacing.md, vertical = MmSpacing.md)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            MmIconBadge(icon = Icons.Filled.ErrorOutline, tint = MmColors.warning, size = 30.dp)
            Spacer(Modifier.width(MmSpacing.sm))
            Column(Modifier.weight(1f)) {
                Text("Row ${problem.rowNumber}", style = MmType.label, color = MmColors.textPrimary)
                Spacer(Modifier.height(MmSpacing.xxs))
                Text(problem.reason, style = MmType.caption, color = MmColors.warning)
            }
        }
        if (!isLast) {
            Spacer(Modifier.height(MmSpacing.sm))
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 38.dp)
                    .height(0.7.dp)
                    .background(MmColors.outline.copy(alpha = 0.5f))
            )
        }
    }
}

@Composable
private fun NoValidRows(message: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = MmSpacing.lg, vertical = MmSpacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MmSpacing.md)
    ) {
        MmIconBadge(
            icon = Icons.Filled.Description,
            tint = MmColors.textTertiary,
            backgroundColor = MmColors.surfaceContainer,
            size = 46.dp
        )
        Text("No transactions to import", style = MmType.sectionTitle, color = MmColors.textPrimary)
        Text(
            message,
            style = MmType.body,
            color = MmColors.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PreviewFooter(
    readyRows: Int,
    excludedRows: Int,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onPick: () -> Unit,
    onHeightChanged: (Int) -> Unit
) {
    val hasRows = readyRows > 0
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .background(MmColors.surface)
                .onSizeChanged { onHeightChanged(it.height) }
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(0.7.dp)
                    .background(MmColors.divider.copy(alpha = 0.85f))
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MmSpacing.lg, vertical = MmSpacing.md)
            ) {
                Text(
                    if (hasRows) "$readyRows transactions will be added" else "Nothing ready to import",
                    style = MmType.label,
                    color = MmColors.textPrimary
                )
                Spacer(Modifier.height(MmSpacing.xxs))
                Text(
                    if (hasRows) {
                        val excludedText = if (excludedRows > 0) {
                            "$excludedRows rows will not be imported. "
                        } else {
                            "No rows are excluded. "
                        }
                        excludedText + "Exact rows imported earlier are skipped when saving."
                    } else {
                        "Choose another file or leave this screen."
                    },
                    style = MmType.caption,
                    color = MmColors.textSecondary
                )
                Spacer(Modifier.height(MmSpacing.sm))
                if (hasRows) {
                    MmPrimaryButton(
                        text = "Import $readyRows transactions",
                        onClick = onConfirm,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    MmPrimaryButton(
                        text = "Choose another file",
                        onClick = onPick,
                        icon = Icons.Filled.UploadFile,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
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

// ------------------------------------------------------------------------------------------------
// Done
// ------------------------------------------------------------------------------------------------

@Composable
private fun DoneContent(
    result: ImportCommitResult,
    onDone: () -> Unit,
    onImportAgain: () -> Unit
) {
    val shape = mmSquircle(26.dp)
    val amoled = LocalMmAmoledEnabled.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(MmSpacing.screen)
            .revealOnAppear(),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.md)
    ) {
        Spacer(Modifier.height(MmSpacing.xl))
        Row(verticalAlignment = Alignment.CenterVertically) {
            MmIconBadge(icon = Icons.Filled.Check, tint = MmColors.success, size = 34.dp)
            Spacer(Modifier.width(MmSpacing.sm))
            Text("IMPORT COMPLETE", style = eyebrowStyle(), color = MmColors.success)
        }
        Spacer(Modifier.height(MmSpacing.sm))
        Text(
            "${result.rowsImported} transactions added",
            style = MmType.screenTitle,
            color = MmColors.textPrimary
        )
        Text(
            "Your reviewed rows are now part of the ledger.",
            style = MmType.body,
            color = MmColors.textSecondary
        )

        Spacer(Modifier.height(MmSpacing.md))

        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MmColors.surface)
                .then(
                    if (amoled) {
                        Modifier.border(BorderStroke(0.6.dp, MmColors.cardBorder.copy(alpha = 0.55f)), shape)
                    } else {
                        Modifier
                    }
                )
                .padding(MmSpacing.md)
        ) {
            DetailLine("Added to ledger", "${result.rowsImported} transactions")
            MmInsetDivider(startIndent = 0.dp, endIndent = 0.dp)
            DetailLine("Already imported skipped", "${result.rowsSkippedAsDuplicate} rows")
            if (result.rowsWithProblems > 0) {
                MmInsetDivider(startIndent = 0.dp, endIndent = 0.dp)
                DetailLine("Rows not imported", "${result.rowsWithProblems} rows")
            }
        }

        Spacer(Modifier.height(MmSpacing.lg))
        MmPrimaryButton(
            text = "Go to dashboard",
            onClick = onDone,
            modifier = Modifier.fillMaxWidth()
        )
        MmTextButton(
            text = "Import another statement",
            onClick = onImportAgain,
            modifier = Modifier.fillMaxWidth(),
            contentColor = MmColors.textSecondary
        )
    }
}

// ------------------------------------------------------------------------------------------------
// Error
// ------------------------------------------------------------------------------------------------

@Composable
private fun ErrorContent(message: String, onRetry: () -> Unit, onBack: () -> Unit) {
    val shape = mmSquircle(26.dp)
    val amoled = LocalMmAmoledEnabled.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(MmSpacing.screen)
            .revealOnAppear(),
        verticalArrangement = Arrangement.spacedBy(MmSpacing.md)
    ) {
        Spacer(Modifier.height(MmSpacing.xl))
        Row(verticalAlignment = Alignment.CenterVertically) {
            MmIconBadge(icon = Icons.Filled.ErrorOutline, tint = MmColors.expense, size = 34.dp)
            Spacer(Modifier.width(MmSpacing.sm))
            Text("IMPORT INTERRUPTED", style = eyebrowStyle(), color = MmColors.expense)
        }
        Spacer(Modifier.height(MmSpacing.sm))
        Text(
            "We couldn't finish this import",
            style = MmType.screenTitle,
            color = MmColors.textPrimary
        )
        Text(
            "No changes were saved. Check the file or try another one.",
            style = MmType.body,
            color = MmColors.textSecondary
        )

        Spacer(Modifier.height(MmSpacing.md))

        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MmColors.surface)
                .then(
                    if (amoled) {
                        Modifier.border(BorderStroke(0.6.dp, MmColors.cardBorder.copy(alpha = 0.55f)), shape)
                    } else {
                        Modifier
                    }
                )
                .padding(MmSpacing.md)
        ) {
            Text("What happened", style = MmType.label, color = MmColors.textPrimary)
            Spacer(Modifier.height(MmSpacing.xs))
            Text(
                message.ifBlank { "The selected file could not be read." },
                style = MmType.caption,
                color = MmColors.textSecondary
            )
        }

        Spacer(Modifier.height(MmSpacing.lg))
        MmPrimaryButton(
            text = "Choose another file",
            onClick = onRetry,
            icon = Icons.Filled.UploadFile,
            modifier = Modifier.fillMaxWidth()
        )
        MmTextButton(
            text = "Back",
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
            contentColor = MmColors.textSecondary
        )
    }
}

@Composable
private fun eyebrowStyle() = MmType.caption.copy(fontSize = 11.sp, letterSpacing = 0.9.sp)
