package io.github.moudjib16.sahl.feature.countdown.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import io.github.moudjib16.sahl.core.featureapi.InstantAsMillis
import io.github.moudjib16.sahl.core.featureapi.LocalDateAsText
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Entity(tableName = "countdowns")
@Serializable
data class Countdown(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    /** A calendar day with no time or zone, so a trip abroad never moves it. */
    @Serializable(with = LocalDateAsText::class) val date: LocalDate,
    /** ARGB color. */
    val color: Int,
    val archived: Boolean = false,
    @Serializable(with = InstantAsMillis::class) val createdAt: Instant,
) {
    /** Whole days from [today] to [date]: 0 on the day itself, negative once it has passed. */
    fun daysLeft(today: LocalDate): Long = ChronoUnit.DAYS.between(today, date)
}
