package io.github.moudjib16.sahl.feature.counter.data

import androidx.room.withTransaction
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.core.featureapi.BackupJson
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import javax.inject.Inject

@Serializable
internal data class CounterBackupData(val counters: List<Counter>)

class CounterBackup @Inject constructor(private val database: CounterDatabase) : BackupContributor {
    override val featureId = "counter"

    override suspend fun export(): JsonElement = BackupJson.encodeToJsonElement(CounterBackupData(database.counterDao().getAll()))

    override fun prepareImport(data: JsonElement): suspend () -> Unit {
        val backup = BackupJson.decodeFromJsonElement<CounterBackupData>(data)
        require(backup.counters.all { it.count >= 0 && it.step >= 1 && (it.target ?: 1) >= 1 }) {
            "A counter in the backup has a negative count, or a step or target below one"
        }
        return {
            database.withTransaction {
                database.counterDao().deleteAll()
                database.counterDao().insertAll(backup.counters)
            }
        }
    }
}
