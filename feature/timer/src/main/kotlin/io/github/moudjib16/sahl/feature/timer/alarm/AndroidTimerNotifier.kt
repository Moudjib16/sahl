package io.github.moudjib16.sahl.feature.timer.alarm

import android.content.Context
import androidx.core.app.NotificationCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.moudjib16.sahl.core.notifications.SahlChannel
import io.github.moudjib16.sahl.core.notifications.cancelNotification
import io.github.moudjib16.sahl.core.notifications.notificationBuilder
import io.github.moudjib16.sahl.core.notifications.notifyIfAllowed
import io.github.moudjib16.sahl.feature.timer.R
import io.github.moudjib16.sahl.feature.timer.data.ActiveTimer
import io.github.moudjib16.sahl.feature.timer.data.PhaseKind
import javax.inject.Inject

class AndroidTimerNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) : TimerNotifier {

    override fun showRunning(timer: ActiveTimer) {
        context.cancelNotification(FINISHED_ID)
        val notification = context.notificationBuilder(SahlChannel.TimerRunning)
            .setContentTitle(title(timer))
            .setContentIntent(TimerIntents.openTimer(context))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            // The system draws the countdown from the end time itself, so nothing has to keep ticking
            // it while the app is closed.
            .setShowWhen(true)
            .setWhen(requireNotNull(timer.endAt).toEpochMilli())
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .addAction(0, context.getString(R.string.timer_pause), TimerIntents.broadcast(context, TimerIntents.ACTION_PAUSE))
            .addAction(0, context.getString(R.string.timer_stop), TimerIntents.broadcast(context, TimerIntents.ACTION_STOP))
            .build()
        context.notifyIfAllowed(RUNNING_ID, notification)
    }

    override fun showPaused(timer: ActiveTimer) {
        context.cancelNotification(FINISHED_ID)
        val left = "%d:%02d".format(timer.pausedRemainingSeconds / 60, timer.pausedRemainingSeconds % 60)
        val notification = context.notificationBuilder(SahlChannel.TimerRunning)
            .setContentTitle(title(timer))
            .setContentText(context.getString(R.string.timer_notification_paused, left))
            .setContentIntent(TimerIntents.openTimer(context))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .addAction(0, context.getString(R.string.timer_resume), TimerIntents.broadcast(context, TimerIntents.ACTION_RESUME))
            .addAction(0, context.getString(R.string.timer_stop), TimerIntents.broadcast(context, TimerIntents.ACTION_STOP))
            .build()
        context.notifyIfAllowed(RUNNING_ID, notification)
    }

    override fun ring(finished: PhaseKind, next: PhaseKind, nextMinutes: Int) {
        context.cancelNotification(RUNNING_ID)
        val nextName = kindName(next)
        val notification = context.notificationBuilder(SahlChannel.TimerFinished)
            .setContentTitle(context.getString(if (finished == PhaseKind.FOCUS) R.string.timer_focus_finished else R.string.timer_break_finished))
            .setContentText(context.getString(R.string.timer_notification_next, nextName, nextMinutes))
            .setContentIntent(TimerIntents.openTimer(context))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .addAction(0, context.getString(R.string.timer_start_phase, nextName), TimerIntents.broadcast(context, TimerIntents.ACTION_START_NEXT))
            .build()
        context.notifyIfAllowed(FINISHED_ID, notification)
    }

    override fun clear() {
        context.cancelNotification(RUNNING_ID)
        context.cancelNotification(FINISHED_ID)
    }

    private fun title(timer: ActiveTimer): String {
        val name = kindName(timer.kind)
        return timer.label?.let { "$name · $it" } ?: name
    }

    private fun kindName(kind: PhaseKind) = context.getString(
        when (kind) {
            PhaseKind.FOCUS -> R.string.timer_focus
            PhaseKind.SHORT_BREAK -> R.string.timer_short_break
            PhaseKind.LONG_BREAK -> R.string.timer_long_break
        },
    )

    private companion object {
        // Negative ids below BackupReminderWorker (-1) and above SubscriptionReminderWorker (-10_000)
        // so they never collide with positive task reminder ids.
        const val RUNNING_ID = -2
        const val FINISHED_ID = -3
    }
}
