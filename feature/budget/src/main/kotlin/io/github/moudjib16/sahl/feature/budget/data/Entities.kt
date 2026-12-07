package io.github.moudjib16.sahl.feature.budget.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

enum class AccountType { CASH, BANK, CCP, OTHER }

/** Whether money comes in or goes out; categories and transactions both carry one. */
enum class TransactionType { INCOME, EXPENSE }

@Entity(tableName = "accounts")
data class Account(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: AccountType,
    val initialBalanceMinor: Long = 0,
    val archived: Boolean = false,
)

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: TransactionType,
    val icon: String,
    /** ARGB, one of the shared swatch colors. */
    val color: Int,
    val archived: Boolean = false,
)

// Accounts and categories are archived rather than deleted, so their transactions never lose them.
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(entity = Account::class, parentColumns = ["id"], childColumns = ["accountId"]),
        ForeignKey(entity = Category::class, parentColumns = ["id"], childColumns = ["categoryId"]),
    ],
    indices = [Index("date"), Index("accountId"), Index("categoryId")],
)
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: Long,
    val categoryId: Long,
    /** Always positive; [type] gives the direction. */
    val amountMinor: Long,
    val type: TransactionType,
    val date: LocalDate,
    val note: String? = null,
    val createdAt: Instant,
)

@Entity(
    tableName = "budgets",
    foreignKeys = [
        ForeignKey(entity = Category::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index(value = ["categoryId", "month"], unique = true)],
)
data class Budget(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val month: YearMonth,
    val limitMinor: Long,
)
