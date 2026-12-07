package io.github.moudjib16.sahl.core.common

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class MoneyFormatterTest {
    @Test
    fun formatsMinorUnitsWithCurrencyFractionDigits() {
        assertEquals("DZD1,234.50", format(123_450, "DZD"))
    }

    @Test
    fun formatsNegativeAmounts() {
        assertEquals("-DZD0.05", format(-5, "DZD"))
    }

    @Test
    fun respectsCurrenciesWithoutMinorUnits() {
        assertEquals("¥1,500", format(1_500, "JPY"))
    }

    // Spacing between symbol and number varies with the platform's locale data, so it is ignored.
    private fun format(amountMinor: Long, currencyCode: String) =
        MoneyFormatter.format(amountMinor, currencyCode, Locale.US).filterNot { it.isWhitespace() || it == '\u00A0' || it == '\u202F' }
}
