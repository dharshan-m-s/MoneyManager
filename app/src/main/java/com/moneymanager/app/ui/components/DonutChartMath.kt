package com.moneymanager.app.ui.components

/** Shared geometry for the spending donut so every dashboard variant behaves identically. */
internal object DonutChartMath {
    private const val GAP_DEGREES = 2.5f

    /**
     * Separators only make sense between two or more categories. A single category owns the
     * whole ring; subtracting a gap would leave the visible cut the user reported at the top.
     * Very small slices also keep a proportional gap instead of disappearing entirely.
     */
    fun gapDegrees(segmentCount: Int, animatedSweep: Float): Float {
        if (segmentCount <= 1 || animatedSweep <= 0f) return 0f
        return GAP_DEGREES.coerceAtMost(animatedSweep * 0.4f)
    }

    fun sweepDegrees(animatedSweep: Float, gap: Float): Float =
        (animatedSweep - gap).coerceAtLeast(0f)
}
