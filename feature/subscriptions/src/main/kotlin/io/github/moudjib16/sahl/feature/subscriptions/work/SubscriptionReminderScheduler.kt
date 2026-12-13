package io.github.moudjib16.sahl.feature.subscriptions.work

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import javax.inject.Inject

/** An interface so repository tests can verify scheduling without a real WorkManager. */
fun interface SubscriptionReminderScheduler {
    fun ensureScheduled()
}

class WorkManagerSubscriptionReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : SubscriptionReminderScheduler {

    override fun ensureScheduled() {
        val request = PeriodicWorkRequestBuilder<SubscriptionReminderWorker>(Duration.ofDays(1)).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    private companion object {
        const val WORK_NAME = "subscription-reminders"
    }
}
