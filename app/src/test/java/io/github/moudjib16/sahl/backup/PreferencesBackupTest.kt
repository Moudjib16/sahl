package io.github.moudjib16.sahl.backup

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.moudjib16.sahl.core.datastore.AccentColor
import io.github.moudjib16.sahl.core.datastore.ThemeMode
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.featureapi.BackupJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneOffset

class PreferencesBackupTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val clock = Clock.fixed(Instant.parse("2026-12-10T12:00:00Z"), ZoneOffset.UTC)

    private fun preferences(scope: CoroutineScope, name: String) = UserPreferencesRepository(
        PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "$name.preferences_pb") },
    )

    @Test
    fun everySettingComesBack() = runTest {
        val source = preferences(backgroundScope, "source")
        source.setThemeMode(ThemeMode.AMOLED)
        source.setDynamicColor(true)
        source.setAccentColor(AccentColor.INDIGO)
        source.setCurrencyCode("EUR")
        source.setAppLockEnabled(true)
        source.setFeatureHidden("notes", hidden = true)
        source.setFeaturePinned("timer", pinned = true)
        source.setFeatureOrder(listOf("timer", "todo", "budget"))
        source.setFirstDayOfWeek(DayOfWeek.SATURDAY)
        source.setStreakFreeze(true)
        source.setTimerKeepScreenOn(true)
        source.setDefaultReminderTime(LocalTime.of(18, 30))
        source.setBackupReminderEnabled(true, Instant.parse("2026-01-01T00:00:00Z"))
        source.setUpdateCheckEnabled(false)
        source.setSplashAnimation(false)
        val exported = PreferencesBackup(source, clock) { true }.export()

        val target = preferences(backgroundScope, "target")
        PreferencesBackup(target, clock) { true }.prepareImport(exported)()

        assertEquals(ThemeMode.AMOLED, target.themeMode.first())
        assertEquals(true, target.dynamicColor.first())
        assertEquals(AccentColor.INDIGO, target.accentColor.first())
        assertEquals("EUR", target.currencyCode.first())
        assertEquals(true, target.appLockEnabled.first())
        assertEquals(setOf("notes"), target.hiddenFeatures.first())
        assertEquals(source.pinnedFeatures.first(), target.pinnedFeatures.first())
        assertEquals(listOf("timer", "todo", "budget"), target.featureOrder.first())
        assertEquals(DayOfWeek.SATURDAY, target.firstDayOfWeek.first())
        assertEquals(true, target.streakFreeze.first())
        assertEquals(true, target.timerKeepScreenOn.first())
        assertEquals(LocalTime.of(18, 30), target.defaultReminderTime.first())
        assertEquals(true, target.backupReminderEnabled.first())
        // The reminder's month starts at the restore, not at a moment from the other phone.
        assertEquals(clock.instant(), target.backupReminderFrom.first())
        assertEquals(false, target.updateCheckEnabled.first())
        assertEquals(false, target.splashAnimation.first())
    }

    @Test
    fun appLockStaysOffOnAPhoneWithoutAScreenLock() = runTest {
        val target = preferences(backgroundScope, "target")
        PreferencesBackup(target, clock) { false }.prepareImport(BackupJson.encodeToJsonElement(PreferencesBackupData(appLock = true)))()
        assertFalse(target.appLockEnabled.first())
    }

    @Test
    fun valuesThisVersionDoesNotKnowKeepTheCurrentSettings() = runTest {
        val target = preferences(backgroundScope, "target")
        target.setThemeMode(ThemeMode.DARK)
        target.setFirstDayOfWeek(DayOfWeek.MONDAY)
        val data = PreferencesBackupData(themeMode = "NEON", currencyCode = "GBP", firstDayOfWeek = "FRIDAY", defaultReminderMinutes = 5_000)

        PreferencesBackup(target, clock) { true }.prepareImport(BackupJson.encodeToJsonElement(data))()

        assertEquals(ThemeMode.DARK, target.themeMode.first())
        assertEquals("DZD", target.currencyCode.first())
        assertEquals(DayOfWeek.MONDAY, target.firstDayOfWeek.first())
        assertEquals(LocalTime.of(9, 0), target.defaultReminderTime.first())
    }

    @Test
    fun anEntryThatIsNotPreferencesIsRejected() = runTest {
        val backup = PreferencesBackup(preferences(backgroundScope, "target"), clock) { true }
        assertThrows(IllegalArgumentException::class.java) { backup.prepareImport(JsonPrimitive("tasks")) }
    }
}
