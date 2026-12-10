package io.github.moudjib16.sahl

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import io.github.moudjib16.sahl.backup.BackupReminderWorker
import io.github.moudjib16.sahl.core.notifications.createNotificationChannels

@HiltAndroidApp
class SahlApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        BackupReminderWorker.schedule(this)
    }
}
