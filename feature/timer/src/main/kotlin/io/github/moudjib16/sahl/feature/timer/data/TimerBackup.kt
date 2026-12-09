package io.github.moudjib16.sahl.feature.timer.data

import androidx.room.withTransaction
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.core.featureapi.BackupJson
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import javax.inject.Inject

/** Sessions and lengths; a timer that is running right now is not part of a backup. */
@Serializable
internal data class TimerBackupData(val sessions: List<StudySession>, val settings: TimerSettings = TimerSettings())

class TimerBackup @Inject constructor(private val database: TimerDatabase) : BackupContributor {
    override val featureId = "timer"

    override suspend fun export(): JsonElement {
        val dao = database.timerDao()
        return BackupJson.encodeToJsonElement(TimerBackupData(dao.getSessions(), dao.getSettings() ?: TimerSettings()))
    }

    override fun prepareImport(data: JsonElement): suspend () -> Unit {
        val backup = BackupJson.decodeFromJsonElement<TimerBackupData>(data)
        require(backup.settings.isValid) { "The timer lengths in the backup are out of range" }
        require(backup.sessions.all { it.plannedSeconds > 0 && it.actualSeconds in 1..it.plannedSeconds }) {
            "A session in the backup has an impossible length"
        }
        return {
            val dao = database.timerDao()
            database.withTransaction {
                dao.deleteAllSessions()
                dao.deleteSettings()
                dao.insertSessions(backup.sessions)
                dao.putSettings(backup.settings.copy(id = 1))
            }
        }
    }
}
