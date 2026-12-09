package io.github.moudjib16.sahl.feature.debts.data

import androidx.annotation.Keep
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.moudjib16.sahl.core.featureapi.InstantAsMillis
import io.github.moudjib16.sahl.core.featureapi.LocalDateAsText
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate

// Navigation looks this enum up by name when it restores a route, and R8 would otherwise remove it.
@Keep
enum class DebtDirection { I_OWE, OWED_TO_ME }

@Entity(tableName = "debts")
@Serializable
data class Debt(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val person: String,
    val direction: DebtDirection,
    /** Always positive; the direction says who owes whom. Minor units, never a floating-point amount. */
    val amountMinor: Long,
    @Serializable(with = LocalDateAsText::class) val date: LocalDate,
    @Serializable(with = LocalDateAsText::class) val dueDate: LocalDate? = null,
    val note: String? = null,
    @Serializable(with = InstantAsMillis::class) val createdAt: Instant,
)

@Entity(
    tableName = "debt_repayments",
    foreignKeys = [
        ForeignKey(entity = Debt::class, parentColumns = ["id"], childColumns = ["debtId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("debtId")],
)
@Serializable
data class Repayment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val debtId: Long,
    val amountMinor: Long,
    @Serializable(with = LocalDateAsText::class) val date: LocalDate,
    val note: String? = null,
)

/** A debt with what has been paid back so far; the remaining amount is worked out, never stored. */
data class DebtSummary(
    @Embedded val debt: Debt,
    val paidMinor: Long,
) {
    val remainingMinor: Long get() = debt.amountMinor - paidMinor
    val isSettled: Boolean get() = remainingMinor <= 0

    fun isOverdue(today: LocalDate): Boolean = !isSettled && debt.dueDate?.isBefore(today) == true
}
