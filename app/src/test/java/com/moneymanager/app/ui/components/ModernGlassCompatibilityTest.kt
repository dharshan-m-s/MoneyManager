package com.moneymanager.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModernGlassCompatibilityTest {
    @Test fun backdropBlurFallsBackBeforeAndroid12() {
        assertFalse(isMmLiquidGlassSupported(30))
    }
    @Test fun backdropBlurIsEnabledFromAndroid12() {
        assertTrue(isMmLiquidGlassSupported(31))
        assertTrue(isMmLiquidGlassSupported(32))
        assertTrue(isMmLiquidGlassSupported(33))
    }
    @Test fun captureRunsAtTheReferenceThirdResolution() {
        assertEquals(0.33f, mmGlassBackdropScale(), 0.001f)
    }
    @Test fun materialMatchesTheReferenceBlurAndLens() {
        assertEquals(8f, mmGlassBlurRadiusDp(), 0.001f)
        assertEquals(24f, mmGlassRefractionAmountDp(), 0.001f)
    }

    @Test fun darkMenuSlabCannotWashIntoAPaleVeil() {
        val brightest = maxOf(MmMenuFillDark.red, MmMenuFillDark.green, MmMenuFillDark.blue)
        // Deep navy surface on the AMOLED canvas: rich, but never pale or grey-washed.
        assertTrue("dark menu fill must stay deep navy", brightest <= 0.25f)
        // Composited over the brightest possible backdrop, the slab must still read dark.
        // This is what keeps the Add/More popovers dark instead of a pale grey veil.
        val worstCase = (1f - MM_MENU_DARK_ALPHA) + brightest * MM_MENU_DARK_ALPHA
        assertTrue("dark menu must not lift into a white veil", worstCase <= 0.28f)
    }

    @Test fun lightMenuFillStaysCleanWhite() {
        val darkest = minOf(MmMenuFillLight.red, MmMenuFillLight.green, MmMenuFillLight.blue)
        assertTrue("light menu fill must stay clean white", darkest >= 0.95f)
    }
}
