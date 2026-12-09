package io.github.moudjib16.sahl.feature.timer.alarm

import android.app.AlarmManager
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject

class AndroidAlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : AlarmScheduler {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    // setAlarmClock fires on time even in Doze and, unlike other exact alarms, needs no permission.
    // The price is the alarm icon in the status bar while a timer runs.
    override fun schedule(at: Instant) {
        val info = AlarmManager.AlarmClockInfo(at.toEpochMilli(), TimerIntents.openTimer(context))
        alarmManager.setAlarmClock(info, TimerIntents.broadcast(context, TimerIntents.ACTION_ALARM))
    }

    override fun cancel() = alarmManager.cancel(TimerIntents.broadcast(context, TimerIntents.ACTION_ALARM))
}
