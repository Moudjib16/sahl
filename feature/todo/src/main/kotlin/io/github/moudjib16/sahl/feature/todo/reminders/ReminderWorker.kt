package io.github.moudjib16.sahl.feature.todo.reminders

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
import io.github.moudjib16.sahl.core.notifications.SahlChannel
import io.github.moudjib16.sahl.core.notifications.postNotification
import io.github.moudjib16.sahl.feature.todo.TaskDeepLinkBase
import io.github.moudjib16.sahl.feature.todo.data.TodoRepository

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    // WorkManager creates workers itself, so the repository comes from Hilt through an entry point
    // instead of constructor injection, which would need a custom WorkerFactory.
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun repository(): TodoRepository
    }

    override suspend fun doWork(): Result {
        val taskId = inputData.getLong(KEY_TASK_ID, 0)
        val repository = EntryPointAccessors.fromApplication<Dependencies>(applicationContext).repository()
        // The task may have been completed, or deleted along with its list, after this was scheduled.
        val task = repository.getTask(taskId)?.takeUnless { it.isDone } ?: return Result.success()
        applicationContext.postNotification(
            id = taskId.toInt(),
            channel = SahlChannel.TaskReminders,
            title = task.title,
            text = task.notes,
            contentIntent = openTaskIntent(taskId),
        )
        return Result.success()
    }

    // An explicit intent to the app's own launcher activity: the deep link stays private to the app,
    // and Navigation picks it up from the intent's data when the activity starts.
    private fun openTaskIntent(taskId: Long): PendingIntent {
        val intent = applicationContext.packageManager.getLaunchIntentForPackage(applicationContext.packageName)!!
            .setData("$TaskDeepLinkBase/$taskId".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        return PendingIntent.getActivity(
            applicationContext,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    companion object {
        const val KEY_TASK_ID = "taskId"
    }
}
