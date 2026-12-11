package io.github.moudjib16.sahl.widgets

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * Redraws the widgets just after the next local midnight, so "today" never comes from yesterday,
 * or sooner when the next countdown ends first, so a passed one leaves the widget. One-time work
 * queued again after each run instead of a repeating period, because a periodic job drifts away
 * from midnight once the system delays a run.
 */
class WidgetRefreshWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        WidgetUpdater.updateAll(applicationContext)
        scheduleNext(applicationContext)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "widget-refresh"

        /**
         * On app start: queues a midnight run only if none is pending. Keeping the pending one
         * matters because the process may have been started for that very run, and replacing it
         * would cancel it.
         */
        fun ensureScheduled(context: Context) =
            enqueue(context, nextWidgetRefresh(ZonedDateTime.now(), countdownEndsAt = null), ExistingWorkPolicy.KEEP)

        /** After a run, and when widget data changes while the app is open. */
        suspend fun scheduleNext(context: Context) {
            val endsAt = context.widgetEntryPoint().countdownWidgetSource().next.first()?.endsAt
            enqueue(context, nextWidgetRefresh(ZonedDateTime.now(), endsAt), ExistingWorkPolicy.REPLACE)
        }

        private fun enqueue(context: Context, at: Instant, policy: ExistingWorkPolicy) {
            val delay = Duration.between(Instant.now(), at).toMillis().coerceAtLeast(0)
            val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
        }
    }
}

/** A minute after the next local midnight, or the countdown's end if that comes sooner. */
internal fun nextWidgetRefresh(now: ZonedDateTime, countdownEndsAt: Instant?): Instant {
    val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone).plusMinutes(1).toInstant()
    return if (countdownEndsAt != null && countdownEndsAt.isAfter(now.toInstant()) && countdownEndsAt < midnight) {
        countdownEndsAt
    } else {
        midnight
    }
}
