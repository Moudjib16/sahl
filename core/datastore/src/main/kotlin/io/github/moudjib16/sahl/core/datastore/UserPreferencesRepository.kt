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

/** The bar also holds Home and Settings, and five items is what fits on a phone. */
const val MAX_PINNED_FEATURES = 3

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
            // A hidden feature would otherwise keep one of the few bar slots without showing in it.
            if (hidden) prefs[PINNED_FEATURES] = (prefs[PINNED_FEATURES] ?: DEFAULT_PINNED) - featureId
        }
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

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val APP_LOCK = booleanPreferencesKey("app_lock")
        val HIDDEN_FEATURES = stringSetPreferencesKey("hidden_features")
        val PINNED_FEATURES = stringSetPreferencesKey("pinned_features")
        val DEFAULT_PINNED = setOf("todo", "budget")
        const val DEFAULT_CURRENCY = "DZD"
    }
}
