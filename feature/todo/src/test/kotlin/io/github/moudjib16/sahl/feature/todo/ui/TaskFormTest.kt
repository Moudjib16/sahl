package io.github.moudjib16.sahl.feature.todo.ui

import io.github.moudjib16.sahl.feature.todo.data.Priority
import io.github.moudjib16.sahl.feature.todo.data.Repeat
import io.github.moudjib16.sahl.feature.todo.data.Subtask
import io.github.moudjib16.sahl.feature.todo.data.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class TaskFormTest {
    private val zone = ZoneId.of("Africa/Algiers")
    private val now = Instant.parse("2026-12-07T10:00:00Z")

    @Test
    fun dateWithoutTimeIsDueAtTheEndOfThatLocalDay() {
        val task = TaskForm(title = "Pay rent", listId = 1, dueDate = LocalDate.of(2026, 12, 8)).toTask(null, zone, now)

        assertEquals(Instant.parse("2026-12-08T22:59:00Z"), task.dueAt)
        assertNull(task.toForm(zone, emptyList()).dueTime)
    }

    @Test
    fun formRoundTripsThroughTask() {
        val form = TaskForm(
            title = "Call the bank",
            notes = "Ask about the card",
            dueDate = LocalDate.of(2026, 12, 9),
            dueTime = LocalTime.of(14, 30),
            priority = Priority.HIGH,
            listId = 2,
            reminder = LocalDateTime.of(2026, 12, 9, 14, 0),
            repeat = Repeat.WEEKLY,
            subtasks = listOf(SubtaskDraft(1, "Card number", isDone = true), SubtaskDraft(2, "Address")),
        )

        assertEquals(form, form.toTask(null, zone, now).toForm(zone, form.subtasksToSave()))
    }

    @Test
    fun aReminderInTheHourSkippedByTheClocksMovesToTheSameTimeAfterTheJump() {
        val paris = ZoneId.of("Europe/Paris")
        val form = TaskForm(title = "Water the plants", listId = 1, reminder = LocalDateTime.of(2026, 3, 29, 2, 30))

        val task = form.toTask(null, paris, now)

        assertEquals(Instant.parse("2026-03-29T01:30:00Z"), task.reminderAt) // 03:30 local, UTC+2
    }

    @Test
    fun editingKeepsIdCompletionAndCreationTime() {
        val original = Task(
            id = 7,
            listId = 1,
            title = "Old",
            isDone = true,
            completedAt = now,
            createdAt = Instant.parse("2026-01-01T00:00:00Z"),
        )

        val edited = original.toForm(zone, emptyList()).copy(title = "  New  ", notes = "  ").toTask(original, zone, now)

        assertEquals(original.copy(title = "New"), edited)
    }

    @Test
    fun pickingARepeatWithoutADueDateStartsToday() {
        val today = LocalDate.of(2026, 12, 7)
        val form = TaskForm(title = "Gym", listId = 1)

        assertEquals(today, form.withRepeat(Repeat.DAILY, today).dueDate)
        assertNull(form.withRepeat(Repeat.NONE, today).dueDate)
        assertEquals(Repeat.NONE, form.withRepeat(Repeat.DAILY, today).withoutDueDate().repeat)
    }

    @Test
    fun blankSubtasksAreDroppedAndTitlesTrimmed() {
        val form = TaskForm(title = "Trip", listId = 1).withNewSubtask().withNewSubtask().withNewSubtask()
        val edited = form.copy(subtasks = form.subtasks.mapIndexed { index, draft -> draft.copy(title = listOf(" Tickets ", "  ", "Hotel")[index]) })

        assertEquals(listOf(1L, 2L, 3L), form.subtasks.map { it.key })
        assertEquals(listOf("Tickets", "Hotel"), edited.subtasksToSave().map(Subtask::title))
    }
}
