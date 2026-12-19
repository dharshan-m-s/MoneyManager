package com.moneymanager.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moneymanager.app.ui.theme.MmColors
import com.moneymanager.app.ui.theme.MmSpacing
import com.moneymanager.app.ui.theme.MmType
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/**
 * The date windows offered by the ledger filters. They are deliberately coarse: a finance
 * ledger is scanned by month and year far more often than by an exact day span, and the
 * custom option keeps an exact range available without cluttering the default view.
 */
enum class MmDateRangePreset(val label: String) {
    ALL("All time"),
    THIS_MONTH("This month"),
    LAST_MONTH("Last month"),
    LAST_30_DAYS("Last 30 days"),
    THIS_YEAR("This year"),
    CUSTOM("Custom")
}

/** The inclusive [from, to] epoch range (local start-of-day to end-of-day) for a preset. */
fun mmDateRangeForPreset(
    preset: MmDateRangePreset,
    today: LocalDate = LocalDate.now(mmZone)
): Pair<Long?, Long?> {
    fun start(day: LocalDate) = day.atStartOfDay(mmZone).toInstant().toEpochMilli()
    fun end(day: LocalDate) = day.atTime(LocalTime.MAX).atZone(mmZone).toInstant().toEpochMilli()
    return when (preset) {
        MmDateRangePreset.ALL, MmDateRangePreset.CUSTOM -> null to null
        MmDateRangePreset.THIS_MONTH -> {
            val first = today.withDayOfMonth(1)
            start(first) to end(first.withDayOfMonth(first.lengthOfMonth()))
        }
        MmDateRangePreset.LAST_MONTH -> {
            val first = today.withDayOfMonth(1).minusMonths(1)
            start(first) to end(first.withDayOfMonth(first.lengthOfMonth()))
        }
        MmDateRangePreset.LAST_30_DAYS ->
            start(today.minusDays(29)) to end(today)
        MmDateRangePreset.THIS_YEAR -> {
            val first = today.withDayOfYear(1)
            start(first) to end(first.withDayOfYear(first.lengthOfYear()))
        }
    }
}

/** Recover the preset represented by a stored range so a reopened sheet highlights it. */
fun mmPresetForRange(
    fromEpoch: Long?,
    toEpoch: Long?,
    today: LocalDate = LocalDate.now(mmZone)
): MmDateRangePreset {
    if (fromEpoch == null && toEpoch == null) return MmDateRangePreset.ALL
    val fromDay = fromEpoch?.let { Instant.ofEpochMilli(it).atZone(mmZone).toLocalDate() }
    val toDay = toEpoch?.let { Instant.ofEpochMilli(it).atZone(mmZone).toLocalDate() }
    return MmDateRangePreset.entries.firstOrNull { preset ->
        if (preset == MmDateRangePreset.ALL || preset == MmDateRangePreset.CUSTOM) return@firstOrNull false
        val (presetFrom, presetTo) = mmDateRangeForPreset(preset, today)
        val presetFromDay = presetFrom?.let { Instant.ofEpochMilli(it).atZone(mmZone).toLocalDate() }
        val presetToDay = presetTo?.let { Instant.ofEpochMilli(it).atZone(mmZone).toLocalDate() }
        fromDay == presetFromDay && toDay == presetToDay
    } ?: MmDateRangePreset.CUSTOM
}

/** Compact, scrollable preset row shared by the ledger and dashboard filters. */
@Composable
fun MmDatePresetChips(
    selected: MmDateRangePreset,
    onSelect: (MmDateRangePreset) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm)
    ) {
        MmDateRangePreset.entries.forEach { preset ->
            MmChip(
                label = preset.label,
                selected = selected == preset,
                onClick = { onSelect(preset) }
            )
        }
    }
}

/**
 * A filter token that removes itself. The whole chip is the target — a separate 16dp
 * hit area inside a 30dp pill would be an unforgiving thumb target on a phone.
 */
@Composable
fun MmRemovableChip(
    label: String,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.heightIn(min = 36.dp),
        shape = RoundedCornerShape(999.dp),
        color = MmColors.selection,
        border = BorderStroke(0.7.dp, MmColors.brand.copy(alpha = 0.22f)),
        elevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .pressableClick(haptic = true, onClick = onRemove)
                .padding(start = 13.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                style = MmType.label,
                color = MmColors.brand,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(5.dp))
            Icon(
                Icons.Filled.Close,
                contentDescription = "Remove $label filter",
                tint = MmColors.brand.copy(alpha = 0.78f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

/**
 * A label + control group inside a filter sheet. The label is a quiet eyebrow rather than
 * another card, so sections read as one continuous form.
 */
@Composable
fun MmFilterSection(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                title.uppercase(),
                style = MmType.caption.copy(fontWeight = FontWeight.SemiBold),
                color = MmColors.textTertiary,
                modifier = Modifier.weight(1f)
            )
            trailing?.invoke()
        }
        Spacer(Modifier.height(MmSpacing.sm))
        content()
    }
}

/** One active filter, including the callback that removes only that constraint. */
@Immutable
data class MmActiveFilterChip(
    val label: String,
    val onRemove: () -> Unit
)
