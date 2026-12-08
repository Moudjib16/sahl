package io.github.moudjib16.sahl.feature.budget.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class AmountInputTest {
    private fun type(keys: String, fractionDigits: Int = 2) = keys.fold("") { text, key ->
        when (key) {
            '.' -> AmountInput.separator(text, fractionDigits)
            '<' -> AmountInput.backspace(text)
            else -> AmountInput.digit(text, key, fractionDigits)
        }
    }

    @Test
    fun typesWholeAndDecimalAmounts() {
        assertEquals("1500", type("1500"))
        assertEquals("12.5", type("12.5"))
        assertEquals("0.75", type(".75"))
    }

    @Test
    fun ignoresKeysThatWouldMakeABadAmount() {
        assertEquals("7", type("007"))
        assertEquals("1.25", type("1..256"))
        assertEquals("999999999999", type("9999999999999"))
        assertEquals("15", type("1.5", fractionDigits = 0))
    }

    @Test
    fun backspaceRemovesTheLastKey() {
        assertEquals("12", type("12.<"))
        assertEquals("", type("1<<"))
    }
}
