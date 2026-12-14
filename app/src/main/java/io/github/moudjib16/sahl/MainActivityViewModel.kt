package io.github.moudjib16.sahl

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.pm.PackageInfoCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.moudjib16.sahl.core.datastore.AccentColor
import io.github.moudjib16.sahl.core.datastore.ThemeMode
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.featureapi.CounterWidgetSource
import io.github.moudjib16.sahl.core.featureapi.CountdownWidgetSource
import io.github.moudjib16.sahl.core.featureapi.HabitsWidgetSource
import io.github.moudjib16.sahl.core.featureapi.TodoWidgetSource
import io.github.moudjib16.sahl.release.AvailableUpdate
import io.github.moudjib16.sahl.release.UPDATE_CHECK_SUPPORTED
import io.github.moudjib16.sahl.release.availableUpdate
import io.github.moudjib16.sahl.release.fetchLatestReleaseTag
import io.github.moudjib16.sahl.release.isUpdateCheckDue
import io.github.moudjib16.sahl.release.shouldShowWelcome
import io.github.moudjib16.sahl.release.shouldShowWhatsNew
import io.github.moudjib16.sahl.security.needsRelock
import io.github.moudjib16.sahl.shortcuts.syncLauncherShortcuts
import io.github.moudjib16.sahl.widgets.WidgetRefreshWorker
import io.github.moudjib16.sahl.widgets.WidgetUpdater
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.DayOfWeek
import java.time.temporal.WeekFields
import java.util.Locale
import javax.inject.Inject

enum class LockState { UNKNOWN, LOCKED, UNLOCKED }

@HiltViewModel
class MainActivityViewModel @Inject constructor(
    private val preferences: UserPreferencesRepository,
    private val clock: Clock,
    todoWidgetSource: TodoWidgetSource,
    counterWidgetSource: CounterWidgetSource,
    habitsWidgetSource: HabitsWidgetSource,
    countdownWidgetSource: CountdownWidgetSource,
    @ApplicationContext context: Context,
) : ViewModel() {
    private val appContext = context.applicationContext
    private val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)

    val versionName: String = packageInfo.versionName.orEmpty()

    /** True on the first launch of a fresh install, until dismissed. */
    var showWelcome by mutableStateOf(false)
        private set

    /** True on the first launch after an update, until the notes are dismissed. */
    var showWhatsNew by mutableStateOf(false)
        private set

    /** A newer release found by today's check, until the user answers. */
    var availableUpdate by mutableStateOf<AvailableUpdate?>(null)
        private set

    val themeMode: StateFlow<ThemeMode> = preferences.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)

    val dynamicColor: StateFlow<Boolean> = preferences.dynamicColor
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val accentColor: StateFlow<AccentColor> = preferences.accentColor
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccentColor.TEAL)

    /** Null until DataStore answers, so the splash neither plays nor skips on a guess. */
    val splashAnimation: StateFlow<Boolean?> = preferences.splashAnimation
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val hiddenFeatures: StateFlow<Set<String>> = preferences.hiddenFeatures
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val pinnedFeatures: StateFlow<Set<String>> = preferences.pinnedFeatures
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val featureOrder: StateFlow<List<String>> = preferences.featureOrder
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val weekStart: StateFlow<DayOfWeek> = preferences.weekStart
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeekFields.of(Locale.getDefault()).firstDayOfWeek)

    // Eager, so the lock decision on return never waits for a collector.
    val appLockEnabled: StateFlow<Boolean> = preferences.appLockEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** UNKNOWN until the preference is read, so neither the lock nor the content flashes on start. */
    var lockState by mutableStateOf(LockState.UNKNOWN)
        private set

    // Lives in the ViewModel so a rotation, which also stops the activity, keeps the moment it left.
    private var backgroundedAt: Long? = null

    init {
        viewModelScope.launch {
            lockState = if (preferences.appLockEnabled.first()) LockState.LOCKED else LockState.UNLOCKED
        }
        viewModelScope.launch {
            preferences.hiddenFeatures.distinctUntilChanged().collect { hidden ->
                syncLauncherShortcuts(context, hidden)
            }
        }
        viewModelScope.launch {
            // A widget placed on Home follows the data while the app is open, not only on resume.
            // Room re-emits on any write to a table, so only a real change redraws.
            combine(
                todoWidgetSource.today,
                counterWidgetSource.latest,
                habitsWidgetSource.today,
                countdownWidgetSource.next,
            ) { tasks, counter, habits, countdown -> listOf(tasks, counter, habits, countdown) }
                .distinctUntilChanged()
                .collect {
                    WidgetUpdater.updateAll(appContext)
                    WidgetRefreshWorker.scheduleNext(appContext)
                }
        }
        viewModelScope.launch {
            // Widgets paint with the app palette and their buttons follow app lock, so either redraws them.
            combine(preferences.themeMode, preferences.accentColor, preferences.appLockEnabled, ::Triple)
                .distinctUntilChanged()
                .collect { WidgetUpdater.updateAll(appContext) }
        }
        viewModelScope.launch {
            val current = PackageInfoCompat.getLongVersionCode(packageInfo).toInt()
            val freshInstall = packageInfo.firstInstallTime == packageInfo.lastUpdateTime
            val lastOpened = preferences.lastOpenedVersion.first()
            showWelcome = shouldShowWelcome(lastOpened, freshInstall)
            showWhatsNew = shouldShowWhatsNew(lastOpened, current, freshInstall)
            preferences.setLastOpenedVersion(current)
        }
        if (UPDATE_CHECK_SUPPORTED) {
            viewModelScope.launch {
                if (!preferences.updateCheckEnabled.first() || !isUpdateCheckDue(preferences.lastUpdateCheck.first(), clock.instant())) return@launch
                // Only an answer counts as the day's check, so a launch without a network tries again next time.
                val tag = fetchLatestReleaseTag() ?: return@launch
                preferences.setLastUpdateCheck(clock.instant())
                availableUpdate = availableUpdate(versionName, tag, preferences.dismissedUpdate.first())
            }
        }
    }

    fun onBackground(now: Long) {
        if (lockState == LockState.UNLOCKED) backgroundedAt = now
    }

    fun onForeground(now: Long) {
        if (needsRelock(appLockEnabled.value, backgroundedAt, now)) lockState = LockState.LOCKED
        backgroundedAt = null
    }

    fun dismissWelcome() {
        showWelcome = false
    }

    fun dismissWhatsNew() {
        showWhatsNew = false
    }

    fun dismissUpdate() {
        val update = availableUpdate ?: return
        availableUpdate = null
        viewModelScope.launch { preferences.setDismissedUpdate(update.version) }
    }

    fun unlock() {
        lockState = LockState.UNLOCKED
        backgroundedAt = null
    }
}
