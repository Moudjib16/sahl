package io.github.moudjib16.sahl.core.common

import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.util.Locale

/**
 * Numbers as the chosen locale shows them. NumberFormat and String.format already follow
 * Locale.getDefault(), which AppLocale sets; this covers the places that build a number by hand.
 * A number typed in Arabic-Indic digits needs no reader here: String.toIntOrNull() reads it.
 */
object Digits {
    /** The locale's zero digit: 0 with Latin digits, ٠ with Arabic-Indic ones. */
    fun zero(): Char = DecimalFormatSymbols.getInstance().zeroDigit

    /** The same text with 0..9 replaced by the locale's digits, grouping untouched. */
    fun localize(text: String): String {
        val zero = zero()
        if (zero == '0') return text
        return text.map { if (it in '0'..'9') zero + (it - '0') else it }.joinToString("")
    }

    /** A whole number with the locale's grouping and digits ("1,250" or "١٬٢٥٠"). */
    fun format(value: Long): String = NumberFormat.getIntegerInstance().format(value)
}

/**
 * [this] formatter in the running language and digits. java.time writes Latin digits from a
 * pattern unless a [DecimalStyle] is given, and a formatter built when a screen first loaded keeps
 * the locale it was built with, so call this where the text is formatted.
 */
fun DateTimeFormatter.localized(): DateTimeFormatter {
    val locale = Locale.getDefault(Locale.Category.FORMAT)
    return withLocale(locale).withDecimalStyle(DecimalStyle.of(locale))
}
