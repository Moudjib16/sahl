package io.github.moudjib16.sahl.backup

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.moudjib16.sahl.core.common.AppLanguage
import io.github.moudjib16.sahl.core.common.DigitStyle
import io.github.moudjib16.sahl.core.datastore.AccentColor
import io.github.moudjib16.sahl.core.datastore.SUPPORTED_CURRENCIES
import io.github.moudjib16.sahl.core.datastore.ThemeMode
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.datastore.WEEK_START_CHOICES
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.core.featureapi.BackupJson
import io.github.moudjib16.sahl.security.canUseAppLock
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import java.time.Clock
import java.time.LocalTime
import javax.inject.Inject

/** Every field is optional, so a file from a later version that drops one still restores. */
@Serializable
internal data class PreferencesBackupData(
    val themeMode: String? = null,
    val dynamicColor: Boolean? = null,
    val accentColor: String? = null,
    val appLanguage: String? = null,
    val digitStyle: String? = null,
    val currencyCode: String? = null,
    val appLock: Boolean? = null,
    val hiddenFeatures: Set<String>? = null,
    val pinnedFeatures: Set<String>? = null,
    val featureOrder: List<String>? = null,
    /** Null follows the phone's region. */
    val firstDayOfWeek: String? = null,
    val streakFreeze: Boolean? = null,
    val timerKeepScreenOn: Boolean? = null,
    val defaultReminderMinutes: Int? = null,
    val backupReminder: Boolean? = null,
    val updateCheck: Boolean? = null,
    val splashAnimation: Boolean? = null,
)

/**
 * Settings travel with the data through the same contributor mechanism as the features; version
 * 1.1 skips the unknown "preferences" entry, so it can still restore newer files.
 */
class PreferencesBackup internal constructor(
    private val preferences: UserPreferencesRepository,
    private val clock: Clock,
    private val appLockAvailable: () -> Boolean,
) : BackupContributor {

    @Inject
    constructor(preferences: UserPreferencesRepository, clock: Clock, @ApplicationContext context: Context) :
        this(preferences, clock, { canUseAppLock(context) })

    override val featureId = "preferences"

    override suspend fun export(): JsonElement = BackupJson.encodeToJsonElement(
        PreferencesBackupData(
            themeMode = preferences.themeMode.first().name,
            dynamicColor = preferences.dynamicColor.first(),
            accentColor = preferences.accentColor.first().name,
            appLanguage = preferences.appLanguage.first().name,
            digitStyle = preferences.digitStyle.first().name,
            currencyCode = preferences.currencyCode.first(),
            appLock = preferences.appLockEnabled.first(),
            hiddenFeatures = preferences.hiddenFeatures.first(),
            pinnedFeatures = preferences.pinnedFeatures.first(),
            featureOrder = preferences.featureOrder.first(),
            firstDayOfWeek = preferences.firstDayOfWeek.first()?.name,
            streakFreeze = preferences.streakFreeze.first(),
            timerKeepScreenOn = preferences.timerKeepScreenOn.first(),
            defaultReminderMinutes = preferences.defaultReminderTime.first().let { it.hour * 60 + it.minute },
            backupReminder = preferences.backupReminderEnabled.first(),
            updateCheck = preferences.updateCheckEnabled.first(),
            splashAnimation = preferences.splashAnimation.first(),
        ),
    )

    // A value this version does not know (a theme added later, say) keeps the current setting
    // instead of failing the restore: the user's data matters more than a preference.
    override fun prepareImport(data: JsonElement): suspend () -> Unit {
        val backup = BackupJson.decodeFromJsonElement<PreferencesBackupData>(data)
        return {
            ThemeMode.entries.find { it.name == backup.themeMode }?.let { preferences.setThemeMode(it) }
            backup.dynamicColor?.let { preferences.setDynamicColor(it) }
            AccentColor.entries.find { it.name == backup.accentColor }?.let { preferences.setAccentColor(it) }
            AppLanguage.entries.find { it.name == backup.appLanguage }?.let { preferences.setAppLanguage(it) }
            DigitStyle.entries.find { it.name == backup.digitStyle }?.let { preferences.setDigitStyle(it) }
            backup.currencyCode?.takeIf { it in SUPPORTED_CURRENCIES }?.let { preferences.setCurrencyCode(it) }
            // On a phone without a screen lock the app could never be opened again.
            backup.appLock?.let { preferences.setAppLockEnabled(it && appLockAvailable()) }
            backup.hiddenFeatures?.let { preferences.setHiddenFeatures(it) }
            backup.pinnedFeatures?.let { preferences.setPinnedFeatures(it) }
            backup.featureOrder?.let { preferences.setFeatureOrder(it) }
            if (backup.firstDayOfWeek == null) {
                preferences.setFirstDayOfWeek(null)
            } else {
                WEEK_START_CHOICES.find { it.name == backup.firstDayOfWeek }?.let { preferences.setFirstDayOfWeek(it) }
            }
            backup.streakFreeze?.let { preferences.setStreakFreeze(it) }
            backup.timerKeepScreenOn?.let { preferences.setTimerKeepScreenOn(it) }
            backup.defaultReminderMinutes?.takeIf { it in 0 until 24 * 60 }?.let { preferences.setDefaultReminderTime(LocalTime.of(it / 60, it % 60)) }
            backup.backupReminder?.let { preferences.setBackupReminderEnabled(it, clock.instant()) }
            backup.updateCheck?.let { preferences.setUpdateCheckEnabled(it) }
            backup.splashAnimation?.let { preferences.setSplashAnimation(it) }
        }
    }
}
