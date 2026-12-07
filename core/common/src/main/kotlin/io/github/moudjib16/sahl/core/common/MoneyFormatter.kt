package io.github.moudjib16.sahl.core.common

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

object MoneyFormatter {
    fun format(amountMinor: Long, currencyCode: String, locale: Locale = Locale.getDefault()): String {
        val currency = Currency.getInstance(currencyCode)
        val digits = currency.defaultFractionDigits
        val format = NumberFormat.getCurrencyInstance(locale).apply {
            this.currency = currency
            minimumFractionDigits = digits
            maximumFractionDigits = digits
        }
        return format.format(BigDecimal.valueOf(amountMinor, digits))
    }

    /**
     * Reads a typed amount such as "1500", "12.5" or "12,50" into minor units, or null when it is
     * not a positive-or-zero amount the currency can hold: grouping separators, signs, more
     * decimals than the currency has, and overflow are all rejected.
     */
    fun parse(input: String, currencyCode: String): Long? {
        val digits = Currency.getInstance(currencyCode).defaultFractionDigits
        val text = input.trim().replace(',', '.')
        val pattern = if (digits > 0) Regex("""\d+(\.\d{0,$digits})?""") else Regex("""\d+""")
        if (!text.matches(pattern)) return null
        return try {
            BigDecimal(text).movePointRight(digits).longValueExact()
        } catch (_: ArithmeticException) {
            null
        }
    }
}
