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
import io.github.moudjib16.sahl.core.datastore.ThemeMode
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.release.shouldShowWhatsNew
import io.github.moudjib16.sahl.security.needsRelock
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.temporal.WeekFields
import java.util.Locale
import javax.inject.Inject

enum class LockState { UNKNOWN, LOCKED, UNLOCKED }

@HiltViewModel
class MainActivityViewModel @Inject constructor(
    preferences: UserPreferencesRepository,
    @ApplicationContext context: Context,
) : ViewModel() {
    private val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)

    val versionName: String = packageInfo.versionName.orEmpty()

    /** True on the first launch after an update, until the notes are dismissed. */
    var showWhatsNew by mutableStateOf(false)
        private set

    val themeMode: StateFlow<ThemeMode> = preferences.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)

    val dynamicColor: StateFlow<Boolean> = preferences.dynamicColor
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val hiddenFeatures: StateFlow<Set<String>> = preferences.hiddenFeatures
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val pinnedFeatures: StateFlow<Set<String>> = preferences.pinnedFeatures
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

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
            val current = PackageInfoCompat.getLongVersionCode(packageInfo).toInt()
            val freshInstall = packageInfo.firstInstallTime == packageInfo.lastUpdateTime
            showWhatsNew = shouldShowWhatsNew(preferences.lastOpenedVersion.first(), current, freshInstall)
            preferences.setLastOpenedVersion(current)
        }
    }

    fun onBackground(now: Long) {
        if (lockState == LockState.UNLOCKED) backgroundedAt = now
    }

    fun onForeground(now: Long) {
        if (needsRelock(appLockEnabled.value, backgroundedAt, now)) lockState = LockState.LOCKED
        backgroundedAt = null
    }

    fun dismissWhatsNew() {
        showWhatsNew = false
    }

    fun unlock() {
        lockState = LockState.UNLOCKED
        backgroundedAt = null
    }
}
