package io.github.moudjib16.sahl.feature.todo.ui

import io.github.moudjib16.sahl.feature.todo.data.DateOnlyTime
import io.github.moudjib16.sahl.feature.todo.data.Priority
import io.github.moudjib16.sahl.feature.todo.data.Task
import java.io.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * What the edit screen holds while the user types. It is Serializable, as are all its
 * fields, so SavedStateHandle can keep it across process death.
 */
data class TaskForm(
    val title: String = "",
    val notes: String = "",
    val dueDate: LocalDate? = null,
    val dueTime: LocalTime? = null,
    val priority: Priority = Priority.NONE,
    val listId: Long = 0,
    val reminder: LocalDateTime? = null,
) : Serializable {
    val canSave: Boolean get() = title.isNotBlank() && listId != 0L
}

internal fun Task.toForm(zone: ZoneId): TaskForm {
    val due = dueAt?.atZone(zone)
    return TaskForm(
        title = title,
        notes = notes.orEmpty(),
        dueDate = due?.toLocalDate(),
        dueTime = due?.toLocalTime()?.takeIf { it != DateOnlyTime },
        priority = priority,
        listId = listId,
        reminder = reminderAt?.atZone(zone)?.toLocalDateTime(),
    )
}

/** Applies the form to [original], or builds a new task when there is none. */
internal fun TaskForm.toTask(original: Task?, zone: ZoneId, now: Instant): Task {
    val base = original ?: Task(listId = listId, title = "", createdAt = now)
    return base.copy(
        listId = listId,
        title = title.trim(),
        notes = notes.trim().ifEmpty { null },
        dueAt = dueDate?.atTime(dueTime ?: DateOnlyTime)?.atZone(zone)?.toInstant(),
        priority = priority,
        reminderAt = reminder?.atZone(zone)?.toInstant(),
    )
}
