package com.moneymanager.app.ui.components

import com.moneymanager.app.domain.model.Money
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

/**
 * Formats Money with explicit Indian numbering (lakh/crore grouping, e.g. 1,23,45,678) so the
 * output is identical on the JVM and Android. NumberFormat's en-IN locale is not reliable for
 * the 3-then-2 grouping on every runtime.
 *
 * Display is exact to two decimals whenever paise are present. Whole rupees stay clean ("₹2")
 * instead of showing a misleading ".00". The legacy [rupeesNoDecimals] name is kept because it
 * is used across the app; its behaviour is now "smart decimals".
 */
object MoneyFormat {
    /** ₹2 for 200 paise, ₹2.20 for 220 paise. Never silently drops paise. */
    fun rupeesNoDecimals(money: Money): String =
        format(money, if (money.minorUnits % 100L == 0L) 0 else 2)

    /** Preferred name for new call sites; same exact, smart-decimal output. */
    fun rupees(money: Money): String = rupeesNoDecimals(money)

    /** Always shows exactly two decimals, for fields that need a fixed monetary shape. */
    fun rupeesWithDecimals(money: Money): String = format(money, 2)

    /**
     * Space-constrained variant for picker rows. Amounts below one lakh stay exact; larger
     * values are rounded to two decimals with an Indian suffix so a long balance never pushes
     * the account name and masked number off the row. Full detail screens use [rupeesNoDecimals].
     */
    fun rupeesCompact(money: Money): String {
        val absolute = abs(money.minorUnits)
        if (absolute < 10_000_000L) return rupeesNoDecimals(money)

        val rupees = BigDecimal(absolute).movePointLeft(2)
        val (scaled, suffix) = when {
            rupees >= BigDecimal("10000000") ->
                rupees.divide(BigDecimal("10000000"), 2, RoundingMode.HALF_UP) to "Cr"
            rupees >= BigDecimal("100000") ->
                rupees.divide(BigDecimal("100000"), 2, RoundingMode.HALF_UP) to "L"
            else ->
                rupees.divide(BigDecimal("1000"), 2, RoundingMode.HALF_UP) to "K"
        }
        val number = scaled.stripTrailingZeros().toPlainString()
        val sign = if (money.minorUnits < 0) "−" else ""
        return "$sign₹$number $suffix"
    }

    private fun format(money: Money, decimals: Int): String {
        val sign = if (money.minorUnits < 0) "−" else ""
        val amount = money.toBigDecimal().abs().setScale(decimals, RoundingMode.HALF_UP)
        val plain = amount.toPlainString()
        val parts = plain.split('.')
        val integer = groupIndian(parts[0])
        val fraction = parts.getOrNull(1)?.takeIf { decimals > 0 }?.let { ".$it" }.orEmpty()
        return "$sign₹$integer$fraction"
    }

    private fun groupIndian(integer: String): String {
        if (integer.length <= 3) return integer
        // Indian grouping works from the right: last three digits, then pairs, with a
        // one- or two-digit leading group (e.g. 1,23,45,67,890).
        val groups = ArrayDeque<String>()
        var remaining = integer
        groups.addFirst(remaining.takeLast(3))
        remaining = remaining.dropLast(3)
        while (remaining.length > 2) {
            groups.addFirst(remaining.takeLast(2))
            remaining = remaining.dropLast(2)
        }
        groups.addFirst(remaining)
        return groups.joinToString(",")
    }
}
