package io.github.moudjib16.sahl.core.notifications

import androidx.annotation.StringRes
import androidx.core.app.NotificationManagerCompat

enum class SahlChannel(
    val id: String,
    @StringRes val title: Int,
    @StringRes val description: Int,
    val importance: Int,
) {
    TaskReminders(
        id = "task_reminders",
        title = R.string.channel_task_reminders,
        description = R.string.channel_task_reminders_description,
        importance = NotificationManagerCompat.IMPORTANCE_HIGH,
    ),
}
