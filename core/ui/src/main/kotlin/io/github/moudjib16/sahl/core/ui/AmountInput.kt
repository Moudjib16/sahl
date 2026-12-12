package io.github.moudjib16.sahl.core.ui

import io.github.moudjib16.sahl.core.common.Digits
import java.text.DecimalFormatSymbols
import java.text.NumberFormat

/**
 * What the keypad types: plain text such as "1500" or "12.5", always with '.' as the separator,
 * so [io.github.moudjib16.sahl.core.common.MoneyFormatter.parse] can read it.
 */
object AmountInput {
    // Twelve digits keep any amount far inside a Long once converted to minor units.
    private const val MAX_WHOLE_DIGITS = 12

    fun digit(text: String, digit: Char, fractionDigits: Int): String {
        val separator = text.indexOf('.')
        return when {
            separator >= 0 -> if (text.length - separator - 1 < fractionDigits) text + digit else text
            text == "0" -> digit.toString()
            text.length < MAX_WHOLE_DIGITS -> text + digit
            else -> text
        }
    }

    fun separator(text: String, fractionDigits: Int): String = when {
        fractionDigits == 0 || '.' in text -> text
        text.isEmpty() -> "0."
        else -> "$text."
    }

    fun backspace(text: String): String = text.dropLast(1)

    /** The typed text for display: whole part grouped ("1,500"), separator and decimals as typed so far. */
    fun display(text: String): String {
        if (text.isEmpty()) return Digits.localize("0")
        val whole = text.substringBefore('.')
        val grouped = NumberFormat.getIntegerInstance().format(whole.toLong())
        return if ('.' in text) {
            grouped + DecimalFormatSymbols.getInstance().decimalSeparator + Digits.localize(text.substringAfter('.'))
        } else {
            grouped
        }
    }
}
