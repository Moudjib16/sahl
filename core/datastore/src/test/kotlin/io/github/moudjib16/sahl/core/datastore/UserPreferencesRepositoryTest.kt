package io.github.moudjib16.sahl.core.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.moudjib16.sahl.core.common.AppLanguage
import io.github.moudjib16.sahl.core.common.DigitStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.DayOfWeek
import java.time.LocalTime

class UserPreferencesRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun repository(scope: CoroutineScope) = UserPreferencesRepository(
        PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "test.preferences_pb") },
    )

    @Test
    fun themeModeDefaultsToSystem() = runTest {
        assertEquals(ThemeMode.SYSTEM, repository(backgroundScope).themeMode.first())
    }

    @Test
    fun themeModeIsPersisted() = runTest {
        val repository = repository(backgroundScope)
        repository.setThemeMode(ThemeMode.AMOLED)
        assertEquals(ThemeMode.AMOLED, repository.themeMode.first())
    }

    @Test
    fun currencyDefaultsToAlgerianDinarAndCanChange() = runTest {
        val repository = repository(backgroundScope)
        assertEquals("DZD", repository.currencyCode.first())
        repository.setCurrencyCode("EUR")
        assertEquals("EUR", repository.currencyCode.first())
    }

    @Test
    fun unsupportedCurrencyFallsBackToAlgerianDinar() = runTest {
        val repository = repository(backgroundScope)
        repository.setCurrencyCode("GBP")
        assertEquals("DZD", repository.currencyCode.first())
    }

    @Test
    fun firstDayOfWeekFollowsTheRegionUntilChosen() = runTest {
        val repository = repository(backgroundScope)
        assertEquals(null, repository.firstDayOfWeek.first())
        repository.setFirstDayOfWeek(DayOfWeek.SATURDAY)
        assertEquals(DayOfWeek.SATURDAY, repository.weekStart.first())
        repository.setFirstDayOfWeek(null)
        assertEquals(null, repository.firstDayOfWeek.first())
    }

    @Test
    fun defaultReminderTimeStartsAtNineAndCanChange() = runTest {
        val repository = repository(backgroundScope)
        assertEquals(LocalTime.of(9, 0), repository.defaultReminderTime.first())
        repository.setDefaultReminderTime(LocalTime.of(18, 45))
        assertEquals(LocalTime.of(18, 45), repository.defaultReminderTime.first())
    }

    @Test
    fun dynamicColorIsOffUntilTurnedOn() = runTest {
        val repository = repository(backgroundScope)
        assertEquals(false, repository.dynamicColor.first())
        repository.setDynamicColor(true)
        assertEquals(true, repository.dynamicColor.first())
    }

    @Test
    fun accentColorDefaultsToTealAndPersists() = runTest {
        val repository = repository(backgroundScope)
        assertEquals(AccentColor.TEAL, repository.accentColor.first())
        repository.setAccentColor(AccentColor.PLUM)
        assertEquals(AccentColor.PLUM, repository.accentColor.first())
    }

    @Test
    fun appLockIsOffUntilTurnedOn() = runTest {
        val repository = repository(backgroundScope)
        assertEquals(false, repository.appLockEnabled.first())
        repository.setAppLockEnabled(true)
        assertEquals(true, repository.appLockEnabled.first())
    }

    @Test
    fun featuresCanBeHiddenAndShownAgain() = runTest {
        val repository = repository(backgroundScope)
        assertEquals(emptySet<String>(), repository.hiddenFeatures.first())
        repository.setFeatureHidden("budget", true)
        repository.setFeatureHidden("todo", true)
        repository.setFeatureHidden("budget", false)
        assertEquals(setOf("todo"), repository.hiddenFeatures.first())
    }

    @Test
    fun todoAndBudgetArePinnedUntilChangedAndAtMostThreeFit() = runTest {
        val repository = repository(backgroundScope)
        assertEquals(setOf("todo", "budget"), repository.pinnedFeatures.first())
        repository.setFeaturePinned("counter", true)
        repository.setFeaturePinned("notes", true)
        assertEquals(setOf("todo", "budget", "counter"), repository.pinnedFeatures.first())
        repository.setFeaturePinned("todo", false)
        assertEquals(setOf("budget", "counter"), repository.pinnedFeatures.first())
    }

    @Test
    fun hidingAFeatureUnpinsIt() = runTest {
        val repository = repository(backgroundScope)
        repository.setFeatureHidden("budget", true)
        repository.setFeatureHidden("budget", false)
        assertEquals(setOf("todo"), repository.pinnedFeatures.first())
    }

    @Test
    fun appLanguageFollowsThePhoneUntilChosen() = runTest {
        val repository = repository(backgroundScope)
        assertEquals(AppLanguage.SYSTEM, repository.appLanguage.first())
        repository.setAppLanguage(AppLanguage.ARABIC)
        assertEquals(AppLanguage.ARABIC, repository.appLanguage.first())
        repository.setAppLanguage(AppLanguage.SYSTEM)
        assertEquals(AppLanguage.SYSTEM, repository.appLanguage.first())
    }

    @Test
    fun digitStyleIsLatinUntilArabicIndicIsChosen() = runTest {
        val repository = repository(backgroundScope)
        assertEquals(DigitStyle.LATIN, repository.digitStyle.first())
        repository.setDigitStyle(DigitStyle.ARABIC_INDIC)
        assertEquals(DigitStyle.ARABIC_INDIC, repository.digitStyle.first())
    }

    @Test
    fun splashAnimationIsOnUntilTurnedOff() = runTest {
        val repository = repository(backgroundScope)
        assertEquals(true, repository.splashAnimation.first())
        repository.setSplashAnimation(false)
        assertEquals(false, repository.splashAnimation.first())
    }
}
