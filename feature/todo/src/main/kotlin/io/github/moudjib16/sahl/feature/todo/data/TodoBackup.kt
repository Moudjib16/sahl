package io.github.moudjib16.sahl.feature.todo.data

import androidx.room.withTransaction
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.core.featureapi.BackupJson
import io.github.moudjib16.sahl.feature.todo.reminders.ReminderScheduler
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import java.time.Clock
import javax.inject.Inject

@Serializable
internal data class TodoBackupData(
    val lists: List<TaskList>,
    val tasks: List<Task>,
    // Missing from backups written before subtasks existed.
    val subtasks: List<Subtask> = emptyList(),
)

class TodoBackup @Inject constructor(
    private val database: TodoDatabase,
    private val reminders: ReminderScheduler,
    private val clock: Clock,
) : BackupContributor {
    override val featureId = "todo"

    override suspend fun export(): JsonElement =
        BackupJson.encodeToJsonElement(
            TodoBackupData(database.taskListDao().getAll(), database.taskDao().getAll(), database.subtaskDao().getAll()),
        )

    override fun prepareImport(data: JsonElement): suspend () -> Unit {
        val backup = BackupJson.decodeFromJsonElement<TodoBackupData>(data)
        // Checked here rather than left to the foreign keys, so a bad file fails before any feature is replaced.
        require(backup.lists.isNotEmpty()) { "A Todo backup needs at least one list" }
        val listIds = backup.lists.map { it.id }.toSet()
        require(backup.tasks.all { it.listId in listIds }) { "A task in the backup points to a list that is not in it" }
        val taskIds = backup.tasks.map { it.id }.toSet()
        require(backup.subtasks.all { it.taskId in taskIds }) { "A subtask in the backup points to a task that is not in it" }
        return { replaceWith(backup) }
    }

    private suspend fun replaceWith(backup: TodoBackupData) {
        val tasks = database.taskDao()
        val lists = database.taskListDao()
        // A restored task can reuse an old id, so the old reminders go first or they would fire for it.
        tasks.allIds().forEach(reminders::cancel)
        database.withTransaction {
            tasks.deleteAll()
            lists.deleteAll()
            lists.insertAll(backup.lists)
            tasks.insertAll(backup.tasks)
            database.subtaskDao().insertAll(backup.subtasks)
        }
        tasks.pendingReminders(clock.millis()).forEach { task -> task.reminderAt?.let { reminders.schedule(task.id, it) } }
    }
}
