package io.github.moudjib16.sahl.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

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

    /** ISO 4217 code used to display money. Changing it relabels amounts; it does not convert them. */
    val currencyCode: Flow<String> = preferences.map { it[CURRENCY_CODE] ?: DEFAULT_CURRENCY }

    suspend fun setCurrencyCode(code: String) {
        dataStore.edit { it[CURRENCY_CODE] = code }
    }

    /** Material You colors from the wallpaper; off by default so the app keeps its own palette. */
    val dynamicColor: Flow<Boolean> = preferences.map { it[DYNAMIC_COLOR] ?: false }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[DYNAMIC_COLOR] = enabled }
    }

    /** Ask for the fingerprint, face or screen lock when the app opens or returns after a while. */
    val appLockEnabled: Flow<Boolean> = preferences.map { it[APP_LOCK] ?: false }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        dataStore.edit { it[APP_LOCK] = enabled }
    }

    /** Ids of features the user hid; stored this way round so features added later start visible. */
    val hiddenFeatures: Flow<Set<String>> = preferences.map { it[HIDDEN_FEATURES].orEmpty() }

    suspend fun setFeatureHidden(featureId: String, hidden: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[HIDDEN_FEATURES].orEmpty()
            prefs[HIDDEN_FEATURES] = if (hidden) current + featureId else current - featureId
        }
    }

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val APP_LOCK = booleanPreferencesKey("app_lock")
        val HIDDEN_FEATURES = stringSetPreferencesKey("hidden_features")
        const val DEFAULT_CURRENCY = "DZD"
    }
}
