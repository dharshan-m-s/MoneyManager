package com.moneymanager.app.ui.modern.screens.spendsummary

import com.moneymanager.app.ui.spendsummary.DashboardSpendHistory
import com.moneymanager.app.ui.spendsummary.MonthWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpendSummarySelectionTest {

    @Test
    fun `resolve keeps selected period by stable start when index moves`() {
        val updated = listOf(
            MonthWindow(400, 500, "Apr"),
            MonthWindow(300, 400, "Mar"),
            MonthWindow(200, 300, "Feb"),
            MonthWindow(100, 200, "Jan")
        )
        val resolvedStart = resolveSelectedPeriodStart(updated, wantedStart = 200L)
        assertEquals(200L, resolvedStart)
        val resolvedIndex = updated.indexOfFirst { it.startInclusive == resolvedStart }
        assertEquals(2, resolvedIndex)
        assertEquals("Feb", updated[resolvedIndex].label)
    }

    @Test
    fun `resolve falls back to latest when selected period disappears`() {
        val updated = listOf(
            MonthWindow(400, 500, "Apr"),
            MonthWindow(300, 400, "Mar")
        )
        val resolvedStart = resolveSelectedPeriodStart(updated, wantedStart = 999L)
        assertEquals(400L, resolvedStart)
    }

    @Test
    fun `resolve returns null for empty chart`() {
        assertNull(resolveSelectedPeriodStart(emptyList(), wantedStart = 100L))
    }

    @Test
    fun `aggregate history keeps month totals aligned with labels`() {
        val zone = java.time.ZoneId.of("Asia/Kolkata")
        fun start(month: java.time.YearMonth): Long = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        fun end(month: java.time.YearMonth): Long = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val jan = java.time.YearMonth.of(2026, 1)
        val feb = java.time.YearMonth.of(2026, 2)
        val history = DashboardSpendHistory(
            months = listOf(
                MonthWindow(start(feb), end(feb), "Feb '26"),
                MonthWindow(start(jan), end(jan), "Jan '26")
            ),
            totals = listOf(200L, 100L)
        )
        val buckets = aggregateSummaryHistory(history, SpendSummaryRange.MONTHLY)
        val janIndex = buckets.months.indexOfFirst { it.startInclusive == start(jan) }
        val febIndex = buckets.months.indexOfFirst { it.startInclusive == start(feb) }
        assertTrue(janIndex >= 0)
        assertTrue(febIndex >= 0)
        assertEquals(100L, buckets.totals[janIndex])
        assertEquals(200L, buckets.totals[febIndex])
        // desc ordering by start
        assertTrue(febIndex < janIndex)
    }

    @Test
    fun `selected total and label come from same selected index`() {
        val months = listOf(
            MonthWindow(3_000, 4_000, "Q1"),
            MonthWindow(2_000, 3_000, "Q4")
        )
        val totals = listOf(5_000L, 2_500L)
        val selectedStart = 2_000L
        val idx = months.indexOfFirst { it.startInclusive == selectedStart }
        assertEquals(1, idx)
        assertEquals("Q4", months[idx].label)
        assertEquals(2_500L, totals[idx])
    }
}
