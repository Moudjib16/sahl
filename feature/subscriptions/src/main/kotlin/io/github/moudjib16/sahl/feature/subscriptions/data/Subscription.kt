package io.github.moudjib16.sahl.feature.subscriptions.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.moudjib16.sahl.core.featureapi.InstantAsMillis
import io.github.moudjib16.sahl.core.featureapi.LocalDateAsText
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate

enum class BillingCycle { WEEKLY, MONTHLY, QUARTERLY, YEARLY }

enum class SubscriptionStatus { ACTIVE, PAUSED, CANCELLED }

@Entity(
    tableName = "subscriptions",
    indices = [Index("status", "nextRenewalDate")],
)
@Serializable
data class Subscription(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amountMinor: Long,
    val cycle: BillingCycle,
    @Serializable(with = LocalDateAsText::class) val nextRenewalDate: LocalDate,
    val status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
    /** Days before [nextRenewalDate] to notify (0 = same day), or null when reminders are off. */
    val reminderDaysBefore: Int? = null,
    val color: Int,
    val note: String? = null,
    @Serializable(with = LocalDateAsText::class) val lastRemindedForDate: LocalDate? = null,
    @Serializable(with = InstantAsMillis::class) val createdAt: Instant,
)
