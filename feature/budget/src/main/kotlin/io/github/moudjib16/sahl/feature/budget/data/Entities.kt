package io.github.moudjib16.sahl.feature.budget.data

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.moudjib16.sahl.core.featureapi.InstantAsMillis
import io.github.moudjib16.sahl.core.featureapi.LocalDateAsText
import io.github.moudjib16.sahl.core.featureapi.YearMonthAsText
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

enum class AccountType { CASH, BANK, CCP, OTHER }

/** Whether money comes in or goes out; categories and transactions both carry one. */
// Navigation Compose resolves enum route arguments by FQCN at runtime.
@Keep
enum class TransactionType { INCOME, EXPENSE }

@Entity(tableName = "accounts")
@Serializable
data class Account(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: AccountType,
    val initialBalanceMinor: Long = 0,
    val archived: Boolean = false,
)

@Entity(tableName = "categories")
@Serializable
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
@Serializable
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: Long,
    val categoryId: Long,
    /** Always positive; [type] gives the direction. */
    val amountMinor: Long,
    val type: TransactionType,
    @Serializable(with = LocalDateAsText::class) val date: LocalDate,
    val note: String? = null,
    @Serializable(with = InstantAsMillis::class) val createdAt: Instant,
)

/** Money moved between two of the user's accounts: it changes both balances but is neither income nor spending. */
@Entity(
    tableName = "transfers",
    foreignKeys = [
        ForeignKey(entity = Account::class, parentColumns = ["id"], childColumns = ["fromAccountId"]),
        ForeignKey(entity = Account::class, parentColumns = ["id"], childColumns = ["toAccountId"]),
    ],
    indices = [Index("date"), Index("fromAccountId"), Index("toAccountId")],
)
@Serializable
data class Transfer(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fromAccountId: Long,
    val toAccountId: Long,
    val amountMinor: Long,
    @Serializable(with = LocalDateAsText::class) val date: LocalDate,
    val note: String? = null,
    @Serializable(with = InstantAsMillis::class) val createdAt: Instant,
)

enum class Repeat { WEEKLY, MONTHLY, YEARLY }

/**
 * A transaction that is added again every [repeat] from [startDate]. [added] counts the
 * occurrences already recorded, the first one included, so the next date is always counted
 * from [startDate] and a bill on the 31st comes back to the 31st after a shorter month.
 */
@Entity(
    tableName = "recurring",
    foreignKeys = [
        ForeignKey(entity = Account::class, parentColumns = ["id"], childColumns = ["accountId"]),
        ForeignKey(entity = Category::class, parentColumns = ["id"], childColumns = ["categoryId"]),
    ],
    indices = [Index("accountId"), Index("categoryId")],
)
@Serializable
data class Recurring(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: Long,
    val categoryId: Long,
    val amountMinor: Long,
    val type: TransactionType,
    val note: String? = null,
    val repeat: Repeat,
    @Serializable(with = LocalDateAsText::class) val startDate: LocalDate,
    val added: Int,
) {
    val nextDate: LocalDate get() = repeat.dateAfter(startDate, added)
}

internal fun Repeat.dateAfter(start: LocalDate, steps: Int): LocalDate = when (this) {
    Repeat.WEEKLY -> start.plusWeeks(steps.toLong())
    Repeat.MONTHLY -> start.plusMonths(steps.toLong())
    Repeat.YEARLY -> start.plusYears(steps.toLong())
}

@Entity(
    tableName = "budgets",
    foreignKeys = [
        ForeignKey(entity = Category::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index(value = ["categoryId", "month"], unique = true)],
)
@Serializable
data class Budget(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    @Serializable(with = YearMonthAsText::class) val month: YearMonth,
    val limitMinor: Long,
)
