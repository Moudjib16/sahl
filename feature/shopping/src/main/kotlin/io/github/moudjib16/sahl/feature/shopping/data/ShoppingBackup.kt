package io.github.moudjib16.sahl.feature.shopping.data

import androidx.room.withTransaction
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.core.featureapi.BackupJson
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import javax.inject.Inject

@Serializable
internal data class ShoppingBackupData(val lists: List<ShoppingList>, val items: List<ShoppingItem>)

class ShoppingBackup @Inject constructor(private val database: ShoppingDatabase) : BackupContributor {
    override val featureId = "shopping"

    override suspend fun export(): JsonElement {
        val dao = database.shoppingDao()
        return BackupJson.encodeToJsonElement(ShoppingBackupData(dao.getLists(), dao.getItems()))
    }

    override fun prepareImport(data: JsonElement): suspend () -> Unit {
        val backup = BackupJson.decodeFromJsonElement<ShoppingBackupData>(data)
        // Checked here rather than left to the foreign keys, so a bad file fails before any feature is replaced.
        require(backup.lists.isNotEmpty()) { "A Shopping backup needs at least one list" }
        val listIds = backup.lists.map { it.id }.toSet()
        require(backup.items.all { it.listId in listIds }) { "An item in the backup points to a list that is not in it" }
        return {
            val dao = database.shoppingDao()
            database.withTransaction {
                dao.deleteAllItems()
                dao.deleteAllLists()
                dao.insertLists(backup.lists)
                dao.insertItems(backup.items)
            }
        }
    }
}
