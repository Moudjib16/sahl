package io.github.moudjib16.sahl.feature.todo.ui

import io.github.moudjib16.sahl.feature.todo.data.DateOnlyTime
import io.github.moudjib16.sahl.feature.todo.data.Priority
import io.github.moudjib16.sahl.feature.todo.data.Repeat
import io.github.moudjib16.sahl.feature.todo.data.Subtask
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
    val repeat: Repeat = Repeat.NONE,
    val subtasks: List<SubtaskDraft> = emptyList(),
) : Serializable {
    val canSave: Boolean get() = title.isNotBlank() && listId != 0L

    /** Repeating counts from the due date, so a repeat picked without one starts today. */
    fun withRepeat(repeat: Repeat, today: LocalDate): TaskForm =
        copy(repeat = repeat, dueDate = dueDate ?: today.takeIf { repeat != Repeat.NONE })

    fun withoutDueDate(): TaskForm = copy(dueDate = null, dueTime = null, repeat = Repeat.NONE)

    fun withNewSubtask(): TaskForm =
        copy(subtasks = subtasks + SubtaskDraft(key = (subtasks.maxOfOrNull { it.key } ?: 0) + 1, title = ""))
}

/** [key] only tells rows apart while editing; saved subtasks get fresh ids. */
data class SubtaskDraft(val key: Long, val title: String, val isDone: Boolean = false) : Serializable

internal fun Task.toForm(zone: ZoneId, subtasks: List<Subtask>): TaskForm {
    val due = dueAt?.atZone(zone)
    return TaskForm(
        title = title,
        notes = notes.orEmpty(),
        dueDate = due?.toLocalDate(),
        dueTime = due?.toLocalTime()?.takeIf { it != DateOnlyTime },
        priority = priority,
        listId = listId,
        reminder = reminderAt?.atZone(zone)?.toLocalDateTime(),
        repeat = repeat,
        subtasks = subtasks.mapIndexed { index, subtask -> SubtaskDraft(index + 1L, subtask.title, subtask.isDone) },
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
        repeat = repeat,
    )
}

/** Blank rows are dropped; the repository sets the task id and the positions. */
internal fun TaskForm.subtasksToSave(): List<Subtask> =
    subtasks.filter { it.title.isNotBlank() }.map { Subtask(taskId = 0, title = it.title.trim(), isDone = it.isDone, position = 0) }
