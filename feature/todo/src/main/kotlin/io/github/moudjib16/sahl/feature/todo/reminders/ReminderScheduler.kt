package io.github.moudjib16.sahl.feature.todo.reminders

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/** An interface so repository tests can record calls without a real WorkManager. */
interface ReminderScheduler {
    fun schedule(taskId: Long, at: Instant)
    fun cancel(taskId: Long)
}

class WorkManagerReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clock: Clock,
) : ReminderScheduler {

    // WorkManager keeps enqueued work across reboots, so nothing needs re-scheduling on boot.
    override fun schedule(taskId: Long, at: Instant) {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(Duration.between(clock.instant(), at).coerceAtLeast(Duration.ZERO))
            .setInputData(workDataOf(ReminderWorker.KEY_TASK_ID to taskId))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(workName(taskId), ExistingWorkPolicy.REPLACE, request)
    }

    override fun cancel(taskId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(taskId))
    }

    private fun workName(taskId: Long) = "task-reminder-$taskId"
}
