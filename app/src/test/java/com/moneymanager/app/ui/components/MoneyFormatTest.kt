package com.moneymanager.app.ui.components

import com.moneymanager.app.domain.model.Money
import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyFormatTest {
    @Test
    fun wholeRupeesDoNotShowMisleadingPaise() {
        assertEquals("₹2", MoneyFormat.rupeesNoDecimals(Money(200)))
        assertEquals("₹0", MoneyFormat.rupeesNoDecimals(Money.ZERO))
    }

    @Test
    fun nonZeroPaiseAreShownExactly() {
        assertEquals("₹2.20", MoneyFormat.rupeesNoDecimals(Money(220)))
        assertEquals("₹2.02", MoneyFormat.rupeesNoDecimals(Money(202)))
        assertEquals("−₹2.20", MoneyFormat.rupeesNoDecimals(Money(-220)))
    }

    @Test
    fun largeValuesKeepIndianGroupingAndPaise() {
        assertEquals("₹1,23,45,678.90", MoneyFormat.rupeesNoDecimals(Money(12_345_678_90L)))
    }

    @Test
    fun compactDisplayRoundsOnlyWhenTheRowIsTooNarrow() {
        assertEquals("₹99,999.99", MoneyFormat.rupeesCompact(Money(9_999_999L)))
        assertEquals("₹1.23 L", MoneyFormat.rupeesCompact(Money(12_345_678L)))
        assertEquals("₹1.25 Cr", MoneyFormat.rupeesCompact(Money(1_25_00_000_00L)))
    }

    @Test
    fun fixedDecimalShapeRemainsAvailable() {
        assertEquals("₹2.00", MoneyFormat.rupeesWithDecimals(Money(200)))
    }
}
