package io.github.moudjib16.sahl.feature.todo.data

import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TodoRepository @Inject constructor(
    private val taskDao: TaskDao,
    private val listDao: TaskListDao,
    private val clock: Clock,
) {
    val lists: Flow<List<TaskList>> = listDao.observeAll()

    /** Day boundaries follow the device time zone; they are fixed when the flow is created. */
    fun observeTasks(filter: TaskFilter, listId: Long?, query: String): Flow<List<Task>> {
        val today = LocalDate.now(clock)
        val startOfToday = today.atStartOfDay(clock.zone).toInstant().toEpochMilli()
        val startOfTomorrow = today.plusDays(1).atStartOfDay(clock.zone).toInstant().toEpochMilli()
        val search = query.trim()
        return when (filter) {
            TaskFilter.TODAY -> taskDao.observe(listId, false, startOfToday, startOfTomorrow, search)
            TaskFilter.UPCOMING -> taskDao.observe(listId, false, startOfTomorrow, null, search)
            TaskFilter.OVERDUE -> taskDao.observe(listId, false, null, clock.millis(), search)
            TaskFilter.COMPLETED -> taskDao.observe(listId, true, null, null, search)
            TaskFilter.ALL -> taskDao.observe(listId, null, null, null, search)
        }
    }

    suspend fun getTask(id: Long): Task? = taskDao.getById(id)

    /** Inserts a new task (id 0) or updates an existing one, and returns its id. */
    suspend fun saveTask(task: Task): Long =
        if (task.id == 0L) taskDao.insert(task) else task.id.also { taskDao.update(task) }

    suspend fun setDone(task: Task, isDone: Boolean) {
        taskDao.update(task.copy(isDone = isDone, completedAt = if (isDone) clock.instant() else null))
    }

    suspend fun deleteTask(task: Task) = taskDao.delete(task)

    /** Puts a deleted task back with its original id, for undo. */
    suspend fun restoreTask(task: Task) {
        taskDao.insert(task)
    }

    suspend fun addList(name: String, color: Int) {
        listDao.insert(TaskList(name = name.trim(), color = color, icon = SeedDefaultList.DEFAULT_ICON, position = listDao.nextPosition()))
    }

    suspend fun updateList(list: TaskList) = listDao.update(list.copy(name = list.name.trim()))

    suspend fun deleteList(list: TaskList) = listDao.delete(list)
}
