package io.github.moudjib16.sahl

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.datastore.preferences.core.emptyPreferences
import dagger.hilt.android.HiltAndroidApp
import io.github.moudjib16.sahl.backup.BackupReminderWorker
import io.github.moudjib16.sahl.core.common.AppLocale
import io.github.moudjib16.sahl.core.datastore.PreferencesStore
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.notifications.createNotificationChannels
import io.github.moudjib16.sahl.widgets.WidgetRefreshWorker
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.IOException

@HiltAndroidApp
class SahlApplication : Application() {
    // Before Hilt and the Activity exist: the whole process (activities, workers, widgets,
    // notifications) is built from this context, so the language has to be read here.
    override fun attachBaseContext(newBase: Context) {
        val preferences = runBlocking {
            PreferencesStore.get(newBase).data
                .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
                .first()
        }
        AppLocale.apply(
            newBase,
            UserPreferencesRepository.appLanguageOf(preferences),
            UserPreferencesRepository.digitStyleOf(preferences),
        )
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    // The base context keeps the locale it was created with; these Resources are rebuilt on a
    // language switch, so the application context follows it.
    override fun getResources(): Resources = AppLocale.resources ?: super.getResources()

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        AppLocale.onDeviceLocaleChanged(newConfig.locales[0])
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        BackupReminderWorker.schedule(this)
        WidgetRefreshWorker.ensureScheduled(this)
    }
}
