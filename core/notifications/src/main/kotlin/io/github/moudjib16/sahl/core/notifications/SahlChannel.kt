package io.github.moudjib16.sahl.core.notifications

import androidx.annotation.StringRes
import androidx.core.app.NotificationManagerCompat

enum class SahlChannel(
    val id: String,
    @StringRes val title: Int,
    @StringRes val description: Int,
    val importance: Int,
    val vibrates: Boolean = false,
) {
    TaskReminders(
        id = "task_reminders",
        title = R.string.channel_task_reminders,
        description = R.string.channel_task_reminders_description,
        importance = NotificationManagerCompat.IMPORTANCE_HIGH,
    ),
    TimerRunning(
        id = "timer_running",
        title = R.string.channel_timer_running,
        description = R.string.channel_timer_running_description,
        importance = NotificationManagerCompat.IMPORTANCE_LOW,
    ),
    TimerFinished(
        id = "timer_finished",
        title = R.string.channel_timer_finished,
        description = R.string.channel_timer_finished_description,
        importance = NotificationManagerCompat.IMPORTANCE_HIGH,
        vibrates = true,
    ),
    BackupReminders(
        id = "backup_reminders",
        title = R.string.channel_backup_reminders,
        description = R.string.channel_backup_reminders_description,
        importance = NotificationManagerCompat.IMPORTANCE_DEFAULT,
    ),
    SubscriptionReminders(
        id = "subscription_reminders",
        title = R.string.channel_subscription_reminders,
        description = R.string.channel_subscription_reminders_description,
        importance = NotificationManagerCompat.IMPORTANCE_DEFAULT,
    ),
}
