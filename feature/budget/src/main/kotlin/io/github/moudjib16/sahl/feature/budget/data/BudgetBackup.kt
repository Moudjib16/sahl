package io.github.moudjib16.sahl.feature.budget.data

import androidx.room.withTransaction
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.core.featureapi.BackupJson
import io.github.moudjib16.sahl.feature.budget.recurring.RecurringScheduler
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import javax.inject.Inject

@Serializable
internal data class BudgetBackupData(
    val accounts: List<Account>,
    val categories: List<Category>,
    val transactions: List<Transaction>,
    val budgets: List<Budget>,
    // Defaults so backups made before transfers and recurring rules existed still restore.
    val transfers: List<Transfer> = emptyList(),
    val recurring: List<Recurring> = emptyList(),
)

class BudgetBackup @Inject constructor(
    private val database: BudgetDatabase,
    private val scheduler: RecurringScheduler,
) : BackupContributor {
    override val featureId = "budget"

    override suspend fun export(): JsonElement = BackupJson.encodeToJsonElement(
        BudgetBackupData(
            accounts = database.accountDao().getAll(),
            categories = database.categoryDao().getAll(),
            transactions = database.transactionDao().getAll(),
            budgets = database.budgetDao().getAll(),
            transfers = database.transferDao().getAll(),
            recurring = database.recurringDao().getAll(),
        ),
    )

    override fun prepareImport(data: JsonElement): suspend () -> Unit {
        val backup = BackupJson.decodeFromJsonElement<BudgetBackupData>(data)
        // Checked here rather than left to the foreign keys, so a bad file fails before any feature is replaced.
        require(backup.accounts.any { !it.archived }) { "A Budget backup needs at least one active account" }
        val accountIds = backup.accounts.map { it.id }.toSet()
        val categoryIds = backup.categories.map { it.id }.toSet()
        require(backup.transactions.all { it.accountId in accountIds && it.categoryId in categoryIds }) {
            "A transaction in the backup points to an account or category that is not in it"
        }
        require(backup.transactions.all { it.amountMinor > 0 }) { "A transaction in the backup has no amount" }
        require(backup.budgets.all { it.categoryId in categoryIds && it.limitMinor > 0 }) {
            "A budget in the backup points to a missing category or has no limit"
        }
        require(backup.transfers.all { it.fromAccountId in accountIds && it.toAccountId in accountIds && it.amountMinor > 0 }) {
            "A transfer in the backup points to a missing account or has no amount"
        }
        require(backup.recurring.all { it.accountId in accountIds && it.categoryId in categoryIds && it.amountMinor > 0 && it.added > 0 }) {
            "A recurring transaction in the backup points to a missing account or category"
        }
        return { replaceWith(backup) }
    }

    private suspend fun replaceWith(backup: BudgetBackupData) {
        database.withTransaction {
            // Children before parents, so the foreign keys never see a dangling row.
            database.budgetDao().deleteAll()
            database.recurringDao().deleteAll()
            database.transferDao().deleteAll()
            database.transactionDao().deleteAll()
            database.categoryDao().deleteAll()
            database.accountDao().deleteAll()
            database.accountDao().insertAll(backup.accounts)
            database.categoryDao().insertAll(backup.categories)
            database.transactionDao().insertAll(backup.transactions)
            database.budgetDao().insertAll(backup.budgets)
            database.transferDao().insertAll(backup.transfers)
            database.recurringDao().insertAll(backup.recurring)
        }
        if (backup.recurring.isNotEmpty()) scheduler.ensureScheduled()
    }
}
