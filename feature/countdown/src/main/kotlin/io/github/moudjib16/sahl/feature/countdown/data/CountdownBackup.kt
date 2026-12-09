package io.github.moudjib16.sahl.feature.countdown.data

import androidx.room.withTransaction
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.core.featureapi.BackupJson
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import javax.inject.Inject

@Serializable
internal data class CountdownBackupData(val countdowns: List<Countdown>)

class CountdownBackup @Inject constructor(private val database: CountdownDatabase) : BackupContributor {
    override val featureId = "countdown"

    override suspend fun export(): JsonElement =
        BackupJson.encodeToJsonElement(CountdownBackupData(database.countdownDao().getAll()))

    // Decoding already checks every field; there are no rules between rows to check.
    override fun prepareImport(data: JsonElement): suspend () -> Unit {
        val backup = BackupJson.decodeFromJsonElement<CountdownBackupData>(data)
        return {
            database.withTransaction {
                database.countdownDao().deleteAll()
                database.countdownDao().insertAll(backup.countdowns)
            }
        }
    }
}
