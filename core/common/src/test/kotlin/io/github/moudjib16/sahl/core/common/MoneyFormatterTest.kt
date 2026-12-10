package io.github.moudjib16.sahl.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun separatesCurrencyCodeFromNumberWithANonBreakingSpace() {
        assertEquals("DZD 85,000.00", MoneyFormatter.format(8_500_000, "DZD", Locale.US))
        assertEquals("-DZD 0.05", MoneyFormatter.format(-5, "DZD", Locale.US))
        assertEquals("$12.00", MoneyFormatter.format(1_200, "USD", Locale.US))
    }

    @Test
    fun respectsCurrenciesWithoutMinorUnits() {
        assertEquals("¥1,500", format(1_500, "JPY"))
    }

    @Test
    fun parsesWholeAndDecimalAmountsIntoMinorUnits() {
        assertEquals(150_000L, MoneyFormatter.parse("1500", "DZD"))
        assertEquals(1_250L, MoneyFormatter.parse("12.5", "DZD"))
        assertEquals(1_250L, MoneyFormatter.parse(" 12,50 ", "DZD"))
        assertEquals(1_200L, MoneyFormatter.parse("12.", "DZD"))
        assertEquals(0L, MoneyFormatter.parse("0", "DZD"))
    }

    @Test
    fun rejectsInputThatIsNotAnAmount() {
        listOf("", "abc", "-5", "+5", "1,500.00", "12.505", ".5", "1e3", "١٥").forEach { input ->
            assertNull(input, MoneyFormatter.parse(input, "DZD"))
        }
    }

    @Test
    fun rejectsAmountsTooLargeForALong() {
        assertNull(MoneyFormatter.parse("92233720368547758.08", "DZD"))
        assertEquals(Long.MAX_VALUE, MoneyFormatter.parse("92233720368547758.07", "DZD"))
    }

    @Test
    fun parsesCurrenciesWithoutMinorUnits() {
        assertEquals(1_500L, MoneyFormatter.parse("1500", "JPY"))
        assertNull(MoneyFormatter.parse("15.5", "JPY"))
    }

    @Test
    fun parseSignedAcceptsOneLeadingMinus() {
        assertEquals(-1_250L, MoneyFormatter.parseSigned("-12.5", "DZD"))
        assertEquals(-1_250L, MoneyFormatter.parseSigned(" \u221212,50", "DZD"))
        assertEquals(1_500L, MoneyFormatter.parseSigned("15", "DZD"))
        assertNull(MoneyFormatter.parseSigned("--5", "DZD"))
        assertNull(MoneyFormatter.parseSigned("-", "DZD"))
        assertNull(MoneyFormatter.parseSigned("5-", "DZD"))
    }

    // Spacing between symbol and number varies with the platform's locale data, so it is ignored.
    private fun format(amountMinor: Long, currencyCode: String) =
        MoneyFormatter.format(amountMinor, currencyCode, Locale.US).filterNot { it.isWhitespace() || it == '\u00A0' || it == '\u202F' }
}
