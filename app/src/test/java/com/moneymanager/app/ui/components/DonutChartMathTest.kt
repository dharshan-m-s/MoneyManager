package com.moneymanager.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DonutChartMathTest {
    @Test
    fun singleCategoryDrawsACompleteRingWithoutAGap() {
        val gap = DonutChartMath.gapDegrees(1, 360f)
        assertEquals(0f, gap, 0.001f)
        assertEquals(360f, DonutChartMath.sweepDegrees(360f, gap), 0.001f)
    }

    @Test
    fun multipleCategoriesKeepTheSeparator() {
        val gap = DonutChartMath.gapDegrees(3, 120f)
        assertEquals(2.5f, gap, 0.001f)
        assertEquals(117.5f, DonutChartMath.sweepDegrees(120f, gap), 0.001f)
    }

    @Test
    fun tinySlicesAreNotSwallowedByTheSeparator() {
        val gap = DonutChartMath.gapDegrees(3, 3f)
        assertTrue(gap <= 1.2f)
        assertTrue(DonutChartMath.sweepDegrees(3f, gap) > 0f)
    }

    @Test
    fun revealAnimationStartsAtZeroWithoutNegativeSweep() {
        assertEquals(0f, DonutChartMath.gapDegrees(3, 0f), 0.001f)
        assertEquals(0f, DonutChartMath.sweepDegrees(0f, 2.5f), 0.001f)
    }
}
