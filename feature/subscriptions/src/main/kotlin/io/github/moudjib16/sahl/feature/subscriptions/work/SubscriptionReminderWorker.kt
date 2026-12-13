package io.github.moudjib16.sahl.feature.subscriptions.work

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.moudjib16.sahl.core.common.MoneyFormatter
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.notifications.SahlChannel
import io.github.moudjib16.sahl.core.notifications.canPostNotifications
import io.github.moudjib16.sahl.core.notifications.postNotification
import io.github.moudjib16.sahl.feature.subscriptions.R
import io.github.moudjib16.sahl.feature.subscriptions.SubscriptionsDeepLink
import io.github.moudjib16.sahl.feature.subscriptions.data.SubscriptionsRepository
import io.github.moudjib16.sahl.feature.subscriptions.data.daysUntilRenewal
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/** Checks daily for active subscriptions entering their reminder window. */
class SubscriptionReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        // Entry point getters share SingletonC, so names must not clash with Todo or Backup workers.
        fun subscriptionsRepository(): SubscriptionsRepository
        fun subscriptionsPreferences(): UserPreferencesRepository
    }

    override suspend fun doWork(): Result {
        // Without permission, leave reminders unclaimed so they can fire if the user grants it later.
        if (!applicationContext.canPostNotifications()) return Result.success()
        val dependencies = EntryPointAccessors.fromApplication<Dependencies>(applicationContext)
        val repository = dependencies.subscriptionsRepository()
        val due = repository.claimDueReminders()
        if (due.isEmpty()) return Result.success()

        val currency = dependencies.subscriptionsPreferences().currencyCode.first()
        val today = repository.today()
        val openIntent = openSubscriptionsIntent()

        due.forEach { subscription ->
            val days = subscription.daysUntilRenewal(today)
            val amount = MoneyFormatter.format(subscription.amountMinor, currency)
            val body = reminderText(applicationContext, days, amount)
            applicationContext.postNotification(
                id = NOTIFICATION_ID_OFFSET - subscription.id.toInt(),
                channel = SahlChannel.SubscriptionReminders,
                title = subscription.name,
                text = body,
                contentIntent = openIntent,
            )
        }
        return Result.success()
    }

    private fun openSubscriptionsIntent(): PendingIntent {
        val intent = applicationContext.packageManager.getLaunchIntentForPackage(applicationContext.packageName)!!
            .setData(SubscriptionsDeepLink.toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        return PendingIntent.getActivity(
            applicationContext,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    companion object {
        // Negative offset below BackupReminderWorker (-1) and positive task IDs (1..N) to avoid collisions.
        private const val NOTIFICATION_ID_OFFSET = -10_000
        private const val REQUEST_CODE = -10_000
    }
}

internal fun reminderText(context: Context, daysUntilRenewal: Long, formattedAmount: String): String = when {
    daysUntilRenewal < 0 -> context.getString(R.string.subscriptions_reminder_overdue, formattedAmount)
    daysUntilRenewal == 0L -> context.getString(R.string.subscriptions_reminder_today, formattedAmount)
    daysUntilRenewal == 1L -> context.getString(R.string.subscriptions_reminder_tomorrow, formattedAmount)
    else -> context.resources.getQuantityString(
        R.plurals.subscriptions_reminder_in_days,
        daysUntilRenewal.toInt(),
        formattedAmount,
        daysUntilRenewal.toInt(),
    )
}
