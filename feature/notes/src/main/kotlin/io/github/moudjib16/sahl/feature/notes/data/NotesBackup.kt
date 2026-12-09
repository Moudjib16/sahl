package io.github.moudjib16.sahl.feature.notes.data

import androidx.room.withTransaction
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.core.featureapi.BackupJson
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import javax.inject.Inject

@Serializable
internal data class NotesBackupData(val notes: List<Note>)

class NotesBackup @Inject constructor(private val database: NotesDatabase) : BackupContributor {
    override val featureId = "notes"

    override suspend fun export(): JsonElement = BackupJson.encodeToJsonElement(NotesBackupData(database.noteDao().getAll()))

    // Decoding already checks every field; there are no rules between rows to check.
    override fun prepareImport(data: JsonElement): suspend () -> Unit {
        val backup = BackupJson.decodeFromJsonElement<NotesBackupData>(data)
        return {
            database.withTransaction {
                database.noteDao().deleteAll()
                database.noteDao().insertAll(backup.notes)
            }
        }
    }
}
