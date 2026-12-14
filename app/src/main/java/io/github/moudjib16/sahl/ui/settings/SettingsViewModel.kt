package io.github.moudjib16.sahl.ui.settings

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.moudjib16.sahl.backup.BackupFileException
import io.github.moudjib16.sahl.backup.BackupRepository
import io.github.moudjib16.sahl.backup.PreparedRestore
import io.github.moudjib16.sahl.core.common.AppLanguage
import io.github.moudjib16.sahl.core.common.AppLocale
import io.github.moudjib16.sahl.core.common.DigitStyle
import io.github.moudjib16.sahl.core.datastore.AccentColor
import io.github.moudjib16.sahl.core.datastore.ThemeMode
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.notifications.createNotificationChannels
import io.github.moudjib16.sahl.feature.timer.data.TimerRepository
import io.github.moudjib16.sahl.shortcuts.syncLauncherShortcuts
import io.github.moudjib16.sahl.widgets.WidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalTime
import javax.inject.Inject

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val accentColor: AccentColor = AccentColor.TEAL,
    val splashAnimation: Boolean = true,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val digitStyle: DigitStyle = DigitStyle.LATIN,
    val currencyCode: String = "DZD",
    val hiddenFeatures: Set<String> = emptySet(),
    val pinnedFeatures: Set<String> = emptySet(),
    val featureOrder: List<String> = emptyList(),
    val appLockEnabled: Boolean = false,
    /** Null follows the phone's region. */
    val firstDayOfWeek: DayOfWeek? = null,
    val streakFreeze: Boolean = false,
    val defaultReminderTime: LocalTime = LocalTime.of(9, 0),
    val backupReminderEnabled: Boolean = false,
    val updateCheckEnabled: Boolean = true,
)

// combine() takes at most five flows with their types kept, so the rest arrive together.
private data class OtherSettings(
    val appLockEnabled: Boolean,
    val firstDayOfWeek: DayOfWeek?,
    val defaultReminderTime: LocalTime,
    val backupReminderEnabled: Boolean,
    val updateCheckEnabled: Boolean,
)

enum class BackupMessage { EXPORTED, EXPORT_FAILED, RESTORED, RESTORE_FAILED, NOT_A_BACKUP, NEWER_VERSION }

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: UserPreferencesRepository,
    private val timers: TimerRepository,
    private val backup: BackupRepository,
    private val clock: Clock,
    @ApplicationContext private val context: Context,
    features: Set<@JvmSuppressWildcards AppFeature>,
) : ViewModel() {
    val uiState: StateFlow<SettingsUiState> = combine(
        preferences.themeMode,
        preferences.dynamicColor,
        preferences.currencyCode,
        combine(preferences.hiddenFeatures, preferences.pinnedFeatures, preferences.featureOrder, ::Triple),
        combine(preferences.appLockEnabled, preferences.firstDayOfWeek, preferences.defaultReminderTime, preferences.backupReminderEnabled, preferences.updateCheckEnabled, ::OtherSettings),
    ) { themeMode, dynamicColor, currencyCode, (hidden, pinned, order), other ->
        SettingsUiState(
            themeMode = themeMode,
            dynamicColor = dynamicColor,
            currencyCode = currencyCode,
            hiddenFeatures = hidden,
            pinnedFeatures = pinned,
            featureOrder = order,
            appLockEnabled = other.appLockEnabled,
            firstDayOfWeek = other.firstDayOfWeek,
            defaultReminderTime = other.defaultReminderTime,
            backupReminderEnabled = other.backupReminderEnabled,
            updateCheckEnabled = other.updateCheckEnabled,
        )
    }.combine(preferences.streakFreeze) { state, streakFreeze -> state.copy(streakFreeze = streakFreeze) }
        .combine(preferences.appLanguage) { state, language -> state.copy(appLanguage = language) }
        .combine(preferences.digitStyle) { state, digits -> state.copy(digitStyle = digits) }
        .combine(preferences.splashAnimation) { state, animated -> state.copy(splashAnimation = animated) }
        .combine(preferences.accentColor) { state, accent -> state.copy(accentColor = accent) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    private val _relocalized = Channel<Unit>(Channel.BUFFERED)
    val relocalized: Flow<Unit> = _relocalized.receiveAsFlow()

    val features: List<AppFeature> = features.sortedBy { it.order }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferences.setDynamicColor(enabled) }
    }

    fun setAccentColor(accent: AccentColor) {
        viewModelScope.launch {
            preferences.setAccentColor(accent)
            // Picking a custom color turns wallpaper colors off so the choice applies at once.
            preferences.setDynamicColor(false)
        }
    }

    fun setCurrencyCode(code: String) {
        viewModelScope.launch { preferences.setCurrencyCode(code) }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            if (preferences.appLanguage.first() == language) return@launch
            preferences.setAppLanguage(language)
            relocalize(language, preferences.digitStyle.first())
        }
    }

    fun setDigitStyle(digits: DigitStyle) {
        viewModelScope.launch {
            if (preferences.digitStyle.first() == digits) return@launch
            preferences.setDigitStyle(digits)
            relocalize(preferences.appLanguage.first(), digits)
        }
    }

    // The application context's Resources follow AppLocale, so channel names, shortcuts and
    // widgets repaint from it here; the screen itself is rebuilt by the relocalized signal.
    private suspend fun relocalize(language: AppLanguage, digits: DigitStyle) {
        AppLocale.update(language, digits)
        context.createNotificationChannels()
        // A running timer's notification was posted in the old language; posting it again redraws it.
        timers.restore()
        syncLauncherShortcuts(context, preferences.hiddenFeatures.first())
        WidgetUpdater.updateAll(context)
        _relocalized.send(Unit)
    }

    fun setFirstDayOfWeek(day: DayOfWeek?) {
        viewModelScope.launch { preferences.setFirstDayOfWeek(day) }
    }

    fun setStreakFreeze(enabled: Boolean) {
        viewModelScope.launch { preferences.setStreakFreeze(enabled) }
    }

    fun setDefaultReminderTime(time: LocalTime) {
        viewModelScope.launch { preferences.setDefaultReminderTime(time) }
    }

    fun setBackupReminderEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setBackupReminderEnabled(enabled, clock.instant()) }
    }

    fun setSplashAnimation(enabled: Boolean) {
        viewModelScope.launch { preferences.setSplashAnimation(enabled) }
    }

    fun setUpdateCheckEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setUpdateCheckEnabled(enabled) }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setAppLockEnabled(enabled) }
    }

    fun setFeatureVisible(featureId: String, visible: Boolean) {
        viewModelScope.launch { preferences.setFeatureHidden(featureId, hidden = !visible) }
    }

    fun setFeatureOrder(featureIds: List<String>) {
        viewModelScope.launch { preferences.setFeatureOrder(featureIds) }
    }

    fun setFeaturePinned(featureId: String, pinned: Boolean) {
        viewModelScope.launch { preferences.setFeaturePinned(featureId, pinned) }
    }

    /** A backup that has been read and checked, waiting for the user to confirm replacing their data. */
    var pendingRestore by mutableStateOf<PreparedRestore?>(null)
        private set

    /** True while a file is being written or read, so the rows cannot start a second run. */
    var isWorking by mutableStateOf(false)
        private set

    private val _messages = Channel<BackupMessage>(Channel.BUFFERED)
    val messages: Flow<BackupMessage> = _messages.receiveAsFlow()

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun exportTo(uri: Uri) = work {
        _messages.send(
            try {
                backup.exportTo(uri)
                preferences.setBackupReminderFrom(clock.instant())
                BackupMessage.EXPORTED
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                BackupMessage.EXPORT_FAILED
            },
        )
    }

    fun prepareRestore(uri: Uri) = work {
        try {
            pendingRestore = backup.prepareFrom(uri)
        } catch (e: BackupFileException) {
            _messages.send(if (e.reason == BackupFileException.Reason.NEWER_VERSION) BackupMessage.NEWER_VERSION else BackupMessage.NOT_A_BACKUP)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _messages.send(BackupMessage.RESTORE_FAILED)
        }
    }

    fun confirmRestore() {
        val restore = pendingRestore ?: return
        pendingRestore = null
        work {
            try {
                val languageBefore = preferences.appLanguage.first()
                val digitsBefore = preferences.digitStyle.first()
                restore.run()
                _messages.send(BackupMessage.RESTORED)
                val languageAfter = preferences.appLanguage.first()
                val digitsAfter = preferences.digitStyle.first()
                // Recreating the screen for a new language would cut the snackbar off above.
                if (languageAfter != languageBefore || digitsAfter != digitsBefore) {
                    relocalize(languageAfter, digitsAfter)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.send(BackupMessage.RESTORE_FAILED)
            }
        }
    }

    fun cancelRestore() {
        pendingRestore = null
    }

    private fun work(block: suspend () -> Unit) {
        if (isWorking) return
        isWorking = true
        viewModelScope.launch {
            try {
                block()
            } finally {
                isWorking = false
            }
        }
    }
}
