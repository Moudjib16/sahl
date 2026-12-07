package io.github.moudjib16.sahl.feature.todo.data

import io.github.moudjib16.sahl.feature.todo.reminders.ReminderScheduler
import java.time.Instant

class FakeReminderScheduler : ReminderScheduler {
    val scheduled = mutableMapOf<Long, Instant>()

    override fun schedule(taskId: Long, at: Instant) {
        scheduled[taskId] = at
    }

    override fun cancel(taskId: Long) {
        scheduled.remove(taskId)
    }
}
