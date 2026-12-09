package io.github.moudjib16.sahl.feature.timer.alarm

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import io.github.moudjib16.sahl.feature.timer.TimerDeepLink

/** The pending intents behind the timer's alarm and notification buttons. */
internal object TimerIntents {
    const val ACTION_ALARM = "io.github.moudjib16.sahl.timer.ALARM"
    const val ACTION_PAUSE = "io.github.moudjib16.sahl.timer.PAUSE"
    const val ACTION_RESUME = "io.github.moudjib16.sahl.timer.RESUME"
    const val ACTION_STOP = "io.github.moudjib16.sahl.timer.STOP"
    const val ACTION_START_NEXT = "io.github.moudjib16.sahl.timer.START_NEXT"

    /** Delivered to [TimerReceiver] by an explicit intent, so no other app can send it. */
    fun broadcast(context: Context, action: String): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, TimerReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    // An explicit intent to the app's own launcher activity: the deep link stays private to the app,
    // and Navigation picks it up from the intent's data when the activity starts.
    fun openTimer(context: Context): PendingIntent {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)!!
            .setData(TimerDeepLink.toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
}
