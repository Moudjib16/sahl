package io.github.moudjib16.sahl.feature.debts.data

import androidx.room.withTransaction
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.core.featureapi.BackupJson
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import javax.inject.Inject

@Serializable
internal data class DebtsBackupData(val debts: List<Debt>, val repayments: List<Repayment>)

class DebtsBackup @Inject constructor(private val database: DebtsDatabase) : BackupContributor {
    override val featureId = "debts"

    override suspend fun export(): JsonElement {
        val dao = database.debtsDao()
        return BackupJson.encodeToJsonElement(DebtsBackupData(dao.getDebts(), dao.getRepayments()))
    }

    override fun prepareImport(data: JsonElement): suspend () -> Unit {
        val backup = BackupJson.decodeFromJsonElement<DebtsBackupData>(data)
        // Checked here rather than left to the foreign keys, so a bad file fails before any feature is replaced.
        require(backup.debts.all { it.amountMinor > 0 }) { "A debt in the backup has no positive amount" }
        val amounts = backup.debts.associate { it.id to it.amountMinor }
        require(backup.repayments.all { it.debtId in amounts && it.amountMinor > 0 }) {
            "A repayment in the backup points to a debt that is not in it, or is not positive"
        }
        val paid = backup.repayments.groupBy { it.debtId }.mapValues { (_, repayments) -> repayments.sumOf { it.amountMinor } }
        require(paid.all { (debtId, total) -> total <= amounts.getValue(debtId) }) { "A debt in the backup is repaid more than it was" }
        return {
            val dao = database.debtsDao()
            database.withTransaction {
                dao.deleteAllRepayments()
                dao.deleteAllDebts()
                dao.insertDebts(backup.debts)
                dao.insertRepayments(backup.repayments)
            }
        }
    }
}
