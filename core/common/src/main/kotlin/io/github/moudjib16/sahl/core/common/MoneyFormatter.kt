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
        // Locale data such as en-US glues an ISO code to the number ("DZD85.00"); symbols like "$" stay attached.
        return format.format(BigDecimal.valueOf(amountMinor, digits))
            .replace(LetterNextToDigit, " ")
    }

    private val LetterNextToDigit = Regex("""(?<=\p{L})(?=\p{Nd})|(?<=\p{Nd})(?=\p{L})""")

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

    /** Like [parse], but a leading minus is allowed, for balances that can be overdrawn. */
    fun parseSigned(input: String, currencyCode: String): Long? {
        val text = input.trim()
        // Some keyboards type the Unicode minus sign rather than a hyphen.
        if (text.isEmpty() || (text[0] != '-' && text[0] != '\u2212')) return parse(text, currencyCode)
        return parse(text.substring(1), currencyCode)?.let { -it }
    }
}
