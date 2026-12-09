package io.github.moudjib16.sahl.feature.timer.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.moudjib16.sahl.feature.timer.data.TimerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** The alarm at the end of a phase, the buttons on the notifications, and the reboot that drops the alarm. */
class TimerReceiver : BroadcastReceiver() {

    // Android creates receivers itself, so the repository comes from Hilt through an entry point.
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun timerRepository(): TimerRepository
    }

    override fun onReceive(context: Context, intent: Intent) {
        val repository = EntryPointAccessors.fromApplication<Dependencies>(context.applicationContext).timerRepository()
        // goAsync keeps the process alive for the database work after onReceive returns; the scope lives
        // exactly as long as this one broadcast.
        val pending = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        scope.launch {
            try {
                when (intent.action) {
                    TimerIntents.ACTION_ALARM -> repository.finishIfElapsed()
                    TimerIntents.ACTION_PAUSE -> repository.pause()
                    TimerIntents.ACTION_RESUME -> repository.resume()
                    TimerIntents.ACTION_STOP -> repository.stop()
                    TimerIntents.ACTION_START_NEXT -> repository.start(label = null)
                    Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> repository.restore()
                }
            } finally {
                pending.finish()
                scope.cancel()
            }
        }
    }
}
