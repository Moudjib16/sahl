package io.github.moudjib16.sahl.backup

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.moudjib16.sahl.R
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.notifications.SahlChannel
import io.github.moudjib16.sahl.core.notifications.canPostNotifications
import io.github.moudjib16.sahl.core.notifications.postNotification
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit

/** The reminder is due once a month has passed since [from]; it never fires without a start. */
internal fun isBackupReminderDue(from: Instant?, now: Instant): Boolean =
    from != null && Duration.between(from, now) >= BackupReminderInterval

private val BackupReminderInterval: Duration = Duration.ofDays(30)

class BackupReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    // WorkManager creates workers itself, so dependencies come from Hilt through an entry point.
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun preferences(): UserPreferencesRepository
        fun clock(): Clock
    }

    override suspend fun doWork(): Result {
        val dependencies = EntryPointAccessors.fromApplication<Dependencies>(applicationContext)
        val preferences = dependencies.preferences()
        val now = dependencies.clock().instant()
        if (!preferences.backupReminderEnabled.first() || !isBackupReminderDue(preferences.backupReminderFrom.first(), now)) {
            return Result.success()
        }
        // Without permission the month is not restarted, so the reminder shows once it is granted.
        if (!applicationContext.canPostNotifications()) return Result.success()
        applicationContext.postNotification(
            id = NOTIFICATION_ID,
            channel = SahlChannel.BackupReminders,
            title = applicationContext.getString(R.string.backup_reminder_title),
            text = applicationContext.getString(R.string.backup_reminder_text),
            contentIntent = openAppIntent(),
        )
        preferences.setBackupReminderFrom(now)
        return Result.success()
    }

    // Opens the app rather than deep linking to Settings: a deep link to a bar tab leaves a back
    // stack where tapping Home brings that tab back.
    private fun openAppIntent(): PendingIntent {
        val intent = applicationContext.packageManager.getLaunchIntentForPackage(applicationContext.packageName)!!
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        return PendingIntent.getActivity(applicationContext, NOTIFICATION_ID, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    companion object {
        // Task reminders use their positive task ids, so a negative id never replaces one.
        private const val NOTIFICATION_ID = -1

        /**
         * Runs daily whether or not the reminder is on, and returns at once when it is off. That way
         * turning it on, or restoring a backup that does, needs no scheduling of its own.
         */
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<BackupReminderWorker>(1, TimeUnit.DAYS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("backup_reminder", ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
