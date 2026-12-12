package io.github.moudjib16.sahl.core.common

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class DigitsTest {
    private val original = Locale.getDefault()

    @Before
    fun useArabicIndicDigits() {
        Locale.setDefault(Locale.forLanguageTag("ar-u-nu-arab"))
    }

    @After
    fun restoreLocale() {
        Locale.setDefault(original)
    }

    @Test
    fun localizeReplacesLatinDigitsWithTheLocaleOnes() {
        assertEquals("١٢٣", Digits.localize("123"))
        assertEquals("+١٢", Digits.localize("+12"))
    }

    @Test
    fun formatUsesTheLocaleDigits() {
        val text = Digits.format(1250)
        assertTrue(text.none { it in '0'..'9' })
        assertTrue('١' in text)
    }

    @Test
    fun formattedDatesUseTheLocaleDigitsAndLanguage() {
        val date = LocalDate.of(2026, 12, 12)
        val text = date.format(DateTimeFormatter.ofPattern("d MMMM").localized())
        assertTrue("١٢" in text)
        assertTrue(text.none { it in '0'..'9' })
    }

    // What the counter dialog and the timer lengths dialog rely on for typed numbers.
    @Test
    fun kotlinReadsArabicIndicAndExtendedArabicIndicDigits() {
        assertEquals(123, "١٢٣".toIntOrNull())
        assertEquals(456, "۴۵۶".toIntOrNull())
    }
}
