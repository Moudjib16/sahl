package io.github.moudjib16.sahl.feature.todo.data

import androidx.room.withTransaction
import io.github.moudjib16.sahl.core.common.currentDate
import io.github.moudjib16.sahl.core.common.escapeLikeQuery
import io.github.moudjib16.sahl.feature.todo.reminders.ReminderScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TodoRepository @Inject constructor(
    private val database: TodoDatabase,
    private val clock: Clock,
    private val reminders: ReminderScheduler,
) {
    private val taskDao = database.taskDao()
    private val listDao = database.taskListDao()
    private val subtaskDao = database.subtaskDao()

    val lists: Flow<List<TaskList>> = listDao.observeAll()

    /** Subtask progress keyed by task id; tasks without subtasks are absent. */
    val subtaskProgress: Flow<Map<Long, SubtaskProgress>> =
        subtaskDao.observeProgress().map { progress -> progress.associateBy { it.taskId } }

    /**
     * Day boundaries follow the device time zone and move on at each midnight while the flow is
     * collected. "Overdue" compares with the time the day's query started, as before.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeTasks(filter: TaskFilter, listId: Long?, query: String): Flow<List<Task>> {
        val search = query.trim()
        return currentDate(clock).flatMapLatest { today ->
            val startOfToday = today.startMillis()
            val startOfTomorrow = today.plusDays(1).startMillis()
            when (filter) {
                TaskFilter.TODAY -> taskDao.observe(listId, false, startOfToday, startOfTomorrow, search)
                TaskFilter.UPCOMING -> taskDao.observe(listId, false, startOfTomorrow, null, search)
                TaskFilter.OVERDUE -> taskDao.observe(listId, false, null, clock.millis(), search)
                TaskFilter.COMPLETED -> taskDao.observe(listId, true, null, null, search)
                TaskFilter.ALL -> taskDao.observe(listId, null, null, null, search)
            }
        }
    }

    fun search(query: String): Flow<List<Task>> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return flowOf(emptyList())
        return taskDao.search(escapeLikeQuery(trimmed))
    }

    /** The Home card's figures for today, moving on at midnight like [observeTasks]. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeToday(): Flow<TodaySummary> = currentDate(clock).flatMapLatest { today ->
        val startOfToday = today.startMillis()
        val startOfTomorrow = today.plusDays(1).startMillis()
        combine(
            taskDao.observe(null, null, startOfToday, startOfTomorrow, ""),
            taskDao.observe(null, false, null, startOfToday, ""),
        ) { dueToday, overdue ->
            TodaySummary(dueToday = dueToday.size, doneToday = dueToday.count { it.isDone }, overdue = overdue.size)
        }
    }

    /**
     * The home-screen widget's tasks as (open ones overdue from before today, today's with done
     * ones included). Overdue is counted from the start of today, like the Home card.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeWidgetTasks(): Flow<Pair<List<Task>, List<Task>>> = currentDate(clock).flatMapLatest { today ->
        val startOfToday = today.startMillis()
        combine(
            taskDao.observe(null, false, null, startOfToday, ""),
            taskDao.observe(null, null, startOfToday, today.plusDays(1).startMillis(), ""),
            ::Pair,
        )
    }

    private fun LocalDate.startMillis() = atStartOfDay(clock.zone).toInstant().toEpochMilli()

    suspend fun getTask(id: Long): Task? = taskDao.getById(id)

    suspend fun getSubtasks(taskId: Long): List<Subtask> = subtaskDao.forTask(taskId)

    /**
     * Inserts a new task (id 0) or updates an existing one, and returns its id.
     * [subtasks] replace the task's subtasks in their given order; null leaves them as they are.
     */
    suspend fun saveTask(task: Task, subtasks: List<Subtask>? = null): Long {
        val id = database.withTransaction {
            val id = if (task.id == 0L) taskDao.insert(task) else task.id.also { taskDao.update(task) }
            if (subtasks != null) replaceSubtasks(id, subtasks)
            id
        }
        syncReminder(task.copy(id = id))
        return id
    }

    private suspend fun replaceSubtasks(taskId: Long, subtasks: List<Subtask>) {
        subtaskDao.deleteForTask(taskId)
        subtaskDao.insertAll(subtasks.mapIndexed { position, subtask -> subtask.copy(id = 0, taskId = taskId, position = position) })
    }

    /**
     * Completing a repeating task also creates its next occurrence, with the subtasks unticked;
     * its id is returned so [undoDone] can remove it again.
     */
    suspend fun setDone(task: Task, isDone: Boolean): Long? {
        val updated = task.copy(isDone = isDone, completedAt = if (isDone) clock.instant() else null)
        val next = if (isDone && !task.isDone) task.nextOccurrence() else null
        val nextId = database.withTransaction {
            taskDao.update(updated)
            next?.let {
                taskDao.insert(it).also { id -> replaceSubtasks(id, subtaskDao.forTask(task.id).map { subtask -> subtask.copy(isDone = false) }) }
            }
        }
        syncReminder(updated)
        if (next != null && nextId != null) syncReminder(next.copy(id = nextId))
        return nextId
    }

    /** Puts [task] back as it was before [setDone], removing the occurrence that created, if any. */
    suspend fun undoDone(task: Task, nextId: Long?) {
        database.withTransaction {
            if (nextId != null) taskDao.deleteById(nextId)
            taskDao.update(task)
        }
        nextId?.let(reminders::cancel)
        syncReminder(task)
    }

    private fun Task.nextOccurrence(): Task? {
        if (repeat == Repeat.NONE) return null
        val due = dueAt?.atZone(clock.zone)?.toLocalDateTime() ?: return null
        val steps = repeat.stepsPast(due, LocalDate.now(clock))
        // The reminder moves by the same number of steps, so it keeps its place relative to the due date.
        fun shift(moment: Instant) = repeat.advance(moment.atZone(clock.zone).toLocalDateTime(), steps).atZone(clock.zone).toInstant()
        return copy(
            id = 0,
            dueAt = shift(dueAt),
            reminderAt = reminderAt?.let(::shift),
            isDone = false,
            completedAt = null,
            createdAt = clock.instant(),
        )
    }

    /** Returns the task's subtasks, which are deleted with it, so undo can put them back. */
    suspend fun deleteTask(task: Task): List<Subtask> {
        val subtasks = subtaskDao.forTask(task.id)
        taskDao.delete(task)
        reminders.cancel(task.id)
        return subtasks
    }

    /** Puts a deleted task back with its original id and its subtasks, for undo. */
    suspend fun restoreTask(task: Task, subtasks: List<Subtask>) {
        database.withTransaction {
            taskDao.insert(task)
            subtaskDao.insertAll(subtasks)
        }
        syncReminder(task)
    }

    /**
     * Moves [tasks] to today at their own time of day, or to the end of today once that time has
     * passed, so they do not turn overdue again at once. Reminders are left alone.
     */
    suspend fun moveToToday(tasks: List<Task>) {
        val now = clock.instant()
        val today = LocalDate.now(clock)
        taskDao.updateAll(
            tasks.map { task ->
                val time = task.dueAt?.atZone(clock.zone)?.toLocalTime() ?: DateOnlyTime
                val sameTime = today.atTime(time).atZone(clock.zone).toInstant()
                task.copy(dueAt = if (sameTime.isAfter(now)) sameTime else today.atTime(DateOnlyTime).atZone(clock.zone).toInstant())
            },
        )
    }

    /** Writes [tasks] back as they were, for undo after [moveToToday]. */
    suspend fun restoreDueDates(tasks: List<Task>) = taskDao.updateAll(tasks)

    private fun syncReminder(task: Task) {
        val at = task.reminderAt
        if (at != null && !task.isDone && at.isAfter(clock.instant())) reminders.schedule(task.id, at) else reminders.cancel(task.id)
    }

    suspend fun addList(name: String, color: Int) {
        listDao.insert(TaskList(name = name.trim(), color = color, icon = SeedDefaultList.DEFAULT_ICON, position = listDao.nextPosition()))
    }

    suspend fun updateList(list: TaskList) = listDao.update(list.copy(name = list.name.trim()))

    /** Saves [ids] as the new order of the lists. */
    suspend fun reorderLists(ids: List<Long>) = database.withTransaction {
        ids.forEachIndexed { position, id -> listDao.setPosition(id, position) }
    }

    // Reminders of the list's tasks are left queued; the worker skips tasks that no longer exist.
    suspend fun deleteList(list: TaskList) = listDao.delete(list)
}
