package io.github.moudjib16.sahl.feature.habits.data

import androidx.room.withTransaction
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.core.featureapi.BackupJson
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import javax.inject.Inject

@Serializable
internal data class HabitsBackupData(val habits: List<Habit>, val checks: List<HabitCheck>)

class HabitsBackup @Inject constructor(private val database: HabitsDatabase) : BackupContributor {
    override val featureId = "habits"

    override suspend fun export(): JsonElement {
        val dao = database.habitDao()
        return BackupJson.encodeToJsonElement(HabitsBackupData(dao.getHabits(), dao.getChecks()))
    }

    override fun prepareImport(data: JsonElement): suspend () -> Unit {
        val backup = BackupJson.decodeFromJsonElement<HabitsBackupData>(data)
        // Checked here rather than left to the foreign keys, so a bad file fails before any feature is replaced.
        require(backup.habits.all { it.weekdays in 1..EVERY_DAY }) { "A habit in the backup is scheduled on no day" }
        val habitIds = backup.habits.map { it.id }.toSet()
        require(backup.checks.all { it.habitId in habitIds }) { "A check in the backup points to a habit that is not in it" }
        return {
            val dao = database.habitDao()
            database.withTransaction {
                dao.deleteAllChecks()
                dao.deleteAllHabits()
                dao.insertHabits(backup.habits)
                dao.insertChecks(backup.checks)
            }
        }
    }
}
