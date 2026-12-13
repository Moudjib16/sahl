package io.github.moudjib16.sahl.feature.subscriptions.data

import androidx.room.withTransaction
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.core.featureapi.BackupJson
import io.github.moudjib16.sahl.feature.subscriptions.work.SubscriptionReminderScheduler
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import javax.inject.Inject

@Serializable
internal data class SubscriptionsBackupData(val subscriptions: List<Subscription>)

class SubscriptionsBackup @Inject constructor(
    private val database: SubscriptionsDatabase,
    private val scheduler: SubscriptionReminderScheduler,
) : BackupContributor {
    override val featureId = "subscriptions"

    override suspend fun export(): JsonElement =
        BackupJson.encodeToJsonElement(SubscriptionsBackupData(database.subscriptionsDao().getAll()))

    override fun prepareImport(data: JsonElement): suspend () -> Unit {
        val backup = BackupJson.decodeFromJsonElement<SubscriptionsBackupData>(data)
        require(backup.subscriptions.all { it.name.isNotBlank() && it.amountMinor > 0 }) {
            "A subscription in the backup has an empty name or non-positive amount"
        }
        require(backup.subscriptions.all { it.reminderDaysBefore == null || it.reminderDaysBefore >= 0 }) {
            "A subscription in the backup has a negative reminder offset"
        }
        return {
            val dao = database.subscriptionsDao()
            database.withTransaction {
                dao.deleteAll()
                dao.insertAll(backup.subscriptions)
            }
            if (backup.subscriptions.any { it.status == SubscriptionStatus.ACTIVE && it.reminderDaysBefore != null }) {
                scheduler.ensureScheduled()
            }
        }
    }
}
