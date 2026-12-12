package io.github.moudjib16.sahl.core.common

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class AppLocaleTest {
    @Test
    fun followsThePhoneWhenItIsALanguageSahlSpeaks() {
        val locale = resolveAppLocale(Locale.forLanguageTag("fr-FR"), AppLanguage.SYSTEM, DigitStyle.LATIN)
        assertEquals("fr", locale.language)
        assertEquals("FR", locale.country)
    }

    @Test
    fun fallsBackToEnglishForAnyOtherPhoneLanguage() {
        val locale = resolveAppLocale(Locale.forLanguageTag("de-DE"), AppLanguage.SYSTEM, DigitStyle.LATIN)
        assertEquals("en", locale.language)
        assertEquals("DE", locale.country)
    }

    @Test
    fun anExplicitChoiceOverridesThePhoneLanguageButKeepsItsRegion() {
        val locale = resolveAppLocale(Locale.forLanguageTag("en-US"), AppLanguage.ARABIC, DigitStyle.LATIN)
        assertEquals("ar", locale.language)
        assertEquals("US", locale.country)
    }

    @Test
    fun frenchCanBeChosenOnAnEnglishPhone() {
        val locale = resolveAppLocale(Locale.forLanguageTag("en-GB"), AppLanguage.FRENCH, DigitStyle.LATIN)
        assertEquals("fr", locale.language)
        assertEquals("GB", locale.country)
    }

    @Test
    fun latinDigitsAreTheDefaultNumberingSystem() {
        val locale = resolveAppLocale(Locale.forLanguageTag("ar-DZ"), AppLanguage.SYSTEM, DigitStyle.LATIN)
        assertEquals("latn", locale.getUnicodeLocaleType("nu"))
    }

    @Test
    fun arabicIndicDigitsCanBeChosenOnAnyLanguage() {
        val locale = resolveAppLocale(Locale.forLanguageTag("en-US"), AppLanguage.ENGLISH, DigitStyle.ARABIC_INDIC)
        assertEquals("arab", locale.getUnicodeLocaleType("nu"))
    }

    @Test
    fun aPhoneLanguageChangeReresolvesSystemAndKeepsTheChosenDigits() {
        val original = Locale.getDefault()
        try {
            AppLocale.onDeviceLocaleChanged(Locale.forLanguageTag("fr-FR"))
            AppLocale.update(AppLanguage.SYSTEM, DigitStyle.ARABIC_INDIC)
            assertEquals("fr", Locale.getDefault().language)

            AppLocale.onDeviceLocaleChanged(Locale.forLanguageTag("de-DE"))
            assertEquals("en", Locale.getDefault().language)
            assertEquals("DE", Locale.getDefault().country)
            assertEquals("arab", Locale.getDefault().getUnicodeLocaleType("nu"))
        } finally {
            Locale.setDefault(original)
        }
    }
}
