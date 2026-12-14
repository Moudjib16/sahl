package io.github.moudjib16.sahl.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.moudjib16.sahl.core.common.AppLanguage
import io.github.moudjib16.sahl.core.common.DigitStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.temporal.WeekFields
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** The bar also holds Home and Settings, and five items is what fits on a phone. */
const val MAX_PINNED_FEATURES = 3

/** Saturday is where the week starts in Algeria; Monday and Sunday cover most other calendars. */
val WEEK_START_CHOICES = listOf(DayOfWeek.MONDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

/** All three use two decimals, which is how amounts are stored, so switching never changes an amount. */
val SUPPORTED_CURRENCIES = listOf("DZD", "USD", "EUR")

@Singleton
class UserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private val preferences: Flow<Preferences> = dataStore.data.catch { error ->
        // An unreadable file falls back to defaults instead of crashing the app on launch.
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    val themeMode: Flow<ThemeMode> = preferences.map { prefs ->
        ThemeMode.entries.find { it.name == prefs[THEME_MODE] } ?: ThemeMode.SYSTEM
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    /** The app language; SYSTEM follows the phone and falls back to English. */
    val appLanguage: Flow<AppLanguage> = preferences.map(::appLanguageOf)

    suspend fun setAppLanguage(language: AppLanguage) {
        dataStore.edit { it[APP_LANGUAGE] = language.name }
    }

    /** Latin digits unless the user asks for Arabic-Indic ones. */
    val digitStyle: Flow<DigitStyle> = preferences.map(::digitStyleOf)

    suspend fun setDigitStyle(digits: DigitStyle) {
        dataStore.edit { it[DIGIT_STYLE] = digits.name }
    }

    /**
     * ISO 4217 code used to display money. Changing it relabels amounts; it does not convert them.
     * Versions before 1.2 offered every currency, so an older choice falls back to the default.
     */
    val currencyCode: Flow<String> = preferences.map { prefs ->
        prefs[CURRENCY_CODE]?.takeIf { it in SUPPORTED_CURRENCIES } ?: DEFAULT_CURRENCY
    }

    suspend fun setCurrencyCode(code: String) {
        dataStore.edit { it[CURRENCY_CODE] = code }
    }

    /** Material You colors from the wallpaper; off by default so the app keeps its own palette. */
    val dynamicColor: Flow<Boolean> = preferences.map { it[DYNAMIC_COLOR] ?: false }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[DYNAMIC_COLOR] = enabled }
    }

    /** Custom Zellige accent palette used when [dynamicColor] is off. */
    val accentColor: Flow<AccentColor> = preferences.map { prefs ->
        AccentColor.entries.find { it.name == prefs[ACCENT_COLOR] } ?: AccentColor.TEAL
    }

    suspend fun setAccentColor(accent: AccentColor) {
        dataStore.edit { it[ACCENT_COLOR] = accent.name }
    }

    /** Ask for the fingerprint, face or screen lock when the app opens or returns after a while. */
    val appLockEnabled: Flow<Boolean> = preferences.map { it[APP_LOCK] ?: false }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        dataStore.edit { it[APP_LOCK] = enabled }
    }

    /** The day weeks start on, or null to follow the phone's region. */
    val firstDayOfWeek: Flow<DayOfWeek?> = preferences.map { prefs ->
        WEEK_START_CHOICES.find { it.name == prefs[FIRST_DAY_OF_WEEK] }
    }

    suspend fun setFirstDayOfWeek(day: DayOfWeek?) {
        dataStore.edit { if (day == null) it.remove(FIRST_DAY_OF_WEEK) else it[FIRST_DAY_OF_WEEK] = day.name }
    }

    /** [firstDayOfWeek] with the region's first day filled in, for the features that count weeks. */
    val weekStart: Flow<DayOfWeek> = firstDayOfWeek.map { it ?: WeekFields.of(Locale.getDefault()).firstDayOfWeek }

    /** One missed habit day a week does not break a streak; off by default. */
    val streakFreeze: Flow<Boolean> = preferences.map { it[STREAK_FREEZE] ?: false }

    suspend fun setStreakFreeze(enabled: Boolean) {
        dataStore.edit { it[STREAK_FREEZE] = enabled }
    }

    /** Keep the screen awake while a study timer phase counts down; off by default. */
    val timerKeepScreenOn: Flow<Boolean> = preferences.map { it[TIMER_KEEP_SCREEN_ON] ?: false }

    suspend fun setTimerKeepScreenOn(enabled: Boolean) {
        dataStore.edit { it[TIMER_KEEP_SCREEN_ON] = enabled }
    }

    /** The time a reminder picker starts on for a new task. */
    val defaultReminderTime: Flow<LocalTime> = preferences.map { prefs ->
        prefs[DEFAULT_REMINDER_MINUTES]?.takeIf { it in 0 until MINUTES_PER_DAY }?.let { LocalTime.of(it / 60, it % 60) } ?: DEFAULT_REMINDER_TIME
    }

    suspend fun setDefaultReminderTime(time: LocalTime) {
        dataStore.edit { it[DEFAULT_REMINDER_MINUTES] = time.hour * 60 + time.minute }
    }

    /** A notification when the last backup is a month old; off by default. */
    val backupReminderEnabled: Flow<Boolean> = preferences.map { it[BACKUP_REMINDER] ?: false }

    /** Turning the reminder on starts its month from [now], so it never fires the day it is enabled. */
    suspend fun setBackupReminderEnabled(enabled: Boolean, now: Instant) {
        dataStore.edit {
            it[BACKUP_REMINDER] = enabled
            if (enabled) it[BACKUP_REMINDER_FROM] = now.toEpochMilli()
        }
    }

    /** When the reminder's month started: the reminder was turned on, a backup was exported, or it last fired. */
    val backupReminderFrom: Flow<Instant?> = preferences.map { prefs -> prefs[BACKUP_REMINDER_FROM]?.let(Instant::ofEpochMilli) }

    suspend fun setBackupReminderFrom(moment: Instant) {
        dataStore.edit { it[BACKUP_REMINDER_FROM] = moment.toEpochMilli() }
    }

    /** The versionCode the app was last opened at; null on a fresh install and on versions before 1.2. */
    val lastOpenedVersion: Flow<Int?> = preferences.map { it[LAST_OPENED_VERSION] }

    suspend fun setLastOpenedVersion(versionCode: Int) {
        dataStore.edit { it[LAST_OPENED_VERSION] = versionCode }
    }

    /** Ask GitHub once a day whether a newer release is out; on by default. */
    val updateCheckEnabled: Flow<Boolean> = preferences.map { it[UPDATE_CHECK] ?: true }

    suspend fun setUpdateCheckEnabled(enabled: Boolean) {
        dataStore.edit { it[UPDATE_CHECK] = enabled }
    }

    /** The animated opening screen; off, it shows as one still frame. On by default. */
    val splashAnimation: Flow<Boolean> = preferences.map { it[SPLASH_ANIMATION] ?: true }

    suspend fun setSplashAnimation(enabled: Boolean) {
        dataStore.edit { it[SPLASH_ANIMATION] = enabled }
    }

    /** When GitHub last answered the update check. */
    val lastUpdateCheck: Flow<Instant?> = preferences.map { prefs -> prefs[LAST_UPDATE_CHECK]?.let(Instant::ofEpochMilli) }

    suspend fun setLastUpdateCheck(moment: Instant) {
        dataStore.edit { it[LAST_UPDATE_CHECK] = moment.toEpochMilli() }
    }

    /** The newest version the user chose not to hear about again. */
    val dismissedUpdate: Flow<String?> = preferences.map { it[DISMISSED_UPDATE] }

    suspend fun setDismissedUpdate(version: String) {
        dataStore.edit { it[DISMISSED_UPDATE] = version }
    }

    /** Ids of features the user hid; stored this way round so features added later start visible. */
    val hiddenFeatures: Flow<Set<String>> = preferences.map { it[HIDDEN_FEATURES].orEmpty() }

    suspend fun setFeatureHidden(featureId: String, hidden: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[HIDDEN_FEATURES].orEmpty()
            prefs[HIDDEN_FEATURES] = if (hidden) current + featureId else current - featureId
            // A hidden feature would otherwise keep one of the few bar slots without showing in it.
            if (hidden) prefs[PINNED_FEATURES] = (prefs[PINNED_FEATURES] ?: DEFAULT_PINNED) - featureId
        }
    }

    suspend fun setHiddenFeatures(featureIds: Set<String>) {
        dataStore.edit { it[HIDDEN_FEATURES] = featureIds }
    }

    /**
     * Ids of features in the navigation bar, at most [MAX_PINNED_FEATURES]. Unset means Todo and
     * Budget, the two features of version 1, so features added later start on Home only.
     */
    val pinnedFeatures: Flow<Set<String>> = preferences.map { it[PINNED_FEATURES] ?: DEFAULT_PINNED }

    suspend fun setFeaturePinned(featureId: String, pinned: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[PINNED_FEATURES] ?: DEFAULT_PINNED
            if (pinned && current.size >= MAX_PINNED_FEATURES) return@edit
            prefs[PINNED_FEATURES] = if (pinned) current + featureId else current - featureId
        }
    }

    suspend fun setPinnedFeatures(featureIds: Set<String>) {
        dataStore.edit { it[PINNED_FEATURES] = featureIds.take(MAX_PINNED_FEATURES).toSet() }
    }

    /** Feature ids in the order the user arranged them; empty until the user drags one. */
    val featureOrder: Flow<List<String>> = preferences.map { prefs -> prefs[FEATURE_ORDER]?.split(',')?.filter(String::isNotEmpty).orEmpty() }

    suspend fun setFeatureOrder(featureIds: List<String>) {
        dataStore.edit { it[FEATURE_ORDER] = featureIds.joinToString(",") }
    }

    companion object {
        // Read by the Application before Hilt exists, so the names live in one place.
        fun appLanguageOf(preferences: Preferences): AppLanguage =
            AppLanguage.entries.find { it.name == preferences[APP_LANGUAGE] } ?: AppLanguage.SYSTEM

        fun digitStyleOf(preferences: Preferences): DigitStyle =
            DigitStyle.entries.find { it.name == preferences[DIGIT_STYLE] } ?: DigitStyle.LATIN

        private val THEME_MODE = stringPreferencesKey("theme_mode")
        private val APP_LANGUAGE = stringPreferencesKey("app_language")
        private val DIGIT_STYLE = stringPreferencesKey("digit_style")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val APP_LOCK = booleanPreferencesKey("app_lock")
        val HIDDEN_FEATURES = stringSetPreferencesKey("hidden_features")
        val PINNED_FEATURES = stringSetPreferencesKey("pinned_features")
        // A joined string, because a string set does not keep its order.
        val FEATURE_ORDER = stringPreferencesKey("feature_order")
        val DEFAULT_PINNED = setOf("todo", "budget")
        val FIRST_DAY_OF_WEEK = stringPreferencesKey("first_day_of_week")
        val DEFAULT_REMINDER_MINUTES = intPreferencesKey("default_reminder_minutes")
        val STREAK_FREEZE = booleanPreferencesKey("streak_freeze")
        val TIMER_KEEP_SCREEN_ON = booleanPreferencesKey("timer_keep_screen_on")
        val BACKUP_REMINDER = booleanPreferencesKey("backup_reminder")
        val BACKUP_REMINDER_FROM = longPreferencesKey("backup_reminder_from")
        val LAST_OPENED_VERSION = intPreferencesKey("last_opened_version")
        val UPDATE_CHECK = booleanPreferencesKey("update_check")
        val SPLASH_ANIMATION = booleanPreferencesKey("splash_animation")
        val LAST_UPDATE_CHECK = longPreferencesKey("last_update_check")
        val DISMISSED_UPDATE = stringPreferencesKey("dismissed_update")
        const val DEFAULT_CURRENCY = "DZD"
        const val MINUTES_PER_DAY = 24 * 60
        val DEFAULT_REMINDER_TIME: LocalTime = LocalTime.of(9, 0)
    }
}
