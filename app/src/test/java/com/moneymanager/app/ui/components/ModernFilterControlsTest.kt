package com.moneymanager.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * The preset chips are only honest if the range they store can be recognised again when the
 * sheet reopens. These tests pin the inclusive day boundaries and that round-trip in IST.
 */
class ModernFilterControlsTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private val today = LocalDate.of(2026, 12, 13)

    private fun start(day: LocalDate) = day.atStartOfDay(zone).toInstant().toEpochMilli()
    private fun end(day: LocalDate) =
        day.atTime(LocalTime.MAX).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun allTimeHasNoBounds() {
        val (from, to) = mmDateRangeForPreset(MmDateRangePreset.ALL, today)
        assertNull(from)
        assertNull(to)
    }

    @Test
    fun thisMonthCoversTheWholeCalendarMonth() {
        val (from, to) = mmDateRangeForPreset(MmDateRangePreset.THIS_MONTH, today)
        assertEquals(start(LocalDate.of(2026, 12, 1)), from)
        assertEquals(end(LocalDate.of(2026, 12, 31)), to)
    }

    @Test
    fun lastMonthUsesItsOwnLength() {
        val (from, to) = mmDateRangeForPreset(MmDateRangePreset.LAST_MONTH, today)
        assertEquals(start(LocalDate.of(2026, 11, 1)), from)
        assertEquals(end(LocalDate.of(2026, 11, 30)), to)
    }

    @Test
    fun lastThirtyDaysIncludesToday() {
        val (from, to) = mmDateRangeForPreset(MmDateRangePreset.LAST_30_DAYS, today)
        assertEquals(start(LocalDate.of(2026, 11, 14)), from)
        assertEquals(end(today), to)
    }

    @Test
    fun thisYearCoversTheWholeCalendarYear() {
        val (from, to) = mmDateRangeForPreset(MmDateRangePreset.THIS_YEAR, today)
        assertEquals(start(LocalDate.of(2026, 1, 1)), from)
        assertEquals(end(LocalDate.of(2026, 12, 31)), to)
    }

    @Test
    fun everyFixedPresetRoundTrips() {
        MmDateRangePreset.entries
            .filter { it != MmDateRangePreset.ALL && it != MmDateRangePreset.CUSTOM }
            .forEach { preset ->
                val (from, to) = mmDateRangeForPreset(preset, today)
                assertEquals(preset, mmPresetForRange(from, to, today))
            }
    }

    @Test
    fun aHandPickedRangeIsCustom() {
        val (from, _) = mmDateRangeForPreset(MmDateRangePreset.THIS_MONTH, today)
        val to = end(LocalDate.of(2026, 12, 20))
        assertEquals(MmDateRangePreset.CUSTOM, mmPresetForRange(from, to, today))
    }

    @Test
    fun noBoundsIsAllTime() {
        assertEquals(MmDateRangePreset.ALL, mmPresetForRange(null, null, today))
    }
}
