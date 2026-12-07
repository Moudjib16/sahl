package io.github.moudjib16.sahl.core.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** Creates every [SahlChannel]; safe to call on each app start. */
fun Context.createNotificationChannels() {
    val channels = SahlChannel.entries.map { channel ->
        NotificationChannelCompat.Builder(channel.id, channel.importance)
            .setName(getString(channel.title))
            .setDescription(getString(channel.description))
            .build()
    }
    NotificationManagerCompat.from(this).createNotificationChannelsCompat(channels)
}

fun Context.canPostNotifications(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

/** Posts a notification, or does nothing when the user has not granted the permission. */
fun Context.postNotification(
    id: Int,
    channel: SahlChannel,
    title: String,
    text: String?,
    contentIntent: PendingIntent,
) {
    if (!canPostNotifications()) return
    val notification = NotificationCompat.Builder(this, channel.id)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(title)
        .setContentText(text)
        .setContentIntent(contentIntent)
        .setAutoCancel(true)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .build()
    NotificationManagerCompat.from(this).notify(id, notification)
}
