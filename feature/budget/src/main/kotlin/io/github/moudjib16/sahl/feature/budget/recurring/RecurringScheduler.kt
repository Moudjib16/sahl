package io.github.moudjib16.sahl.feature.budget.recurring

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import javax.inject.Inject

/** An interface so repository tests can check the call without a real WorkManager. */
interface RecurringScheduler {
    fun ensureScheduled()
}

class WorkManagerRecurringScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : RecurringScheduler {

    // KEEP leaves an existing daily run alone, so calling this on every save does not push it back.
    override fun ensureScheduled() {
        val request = PeriodicWorkRequestBuilder<RecurringWorker>(Duration.ofDays(1)).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    private companion object {
        const val WORK_NAME = "budget-recurring"
    }
}
