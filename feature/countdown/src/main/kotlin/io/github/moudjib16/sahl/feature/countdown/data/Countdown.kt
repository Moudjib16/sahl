package io.github.moudjib16.sahl.feature.countdown.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import io.github.moudjib16.sahl.core.featureapi.InstantAsMillis
import io.github.moudjib16.sahl.core.featureapi.LocalDateAsText
import io.github.moudjib16.sahl.core.featureapi.LocalTimeAsText
import kotlinx.serialization.Serializable
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

@Entity(tableName = "countdowns")
@Serializable
data class Countdown(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    /** A calendar day with no time or zone, so a trip abroad never moves it. */
    @Serializable(with = LocalDateAsText::class) val date: LocalDate,
    /** Optional time on [date], read in whatever zone the phone is in, like [date]. */
    @Serializable(with = LocalTimeAsText::class) val time: LocalTime? = null,
    /** Show the hours left instead of the days left. */
    @ColumnInfo(defaultValue = "0") val inHours: Boolean = false,
    /** ARGB color. */
    val color: Int,
    val archived: Boolean = false,
    @Serializable(with = InstantAsMillis::class) val createdAt: Instant,
) {
    /** Whole calendar days from [today] to [date]: 0 on the day itself, negative once it has passed. */
    fun daysLeft(today: LocalDate): Long = ChronoUnit.DAYS.between(today, date)

    /** The moment it ends in [zone]: [time] on [date], or the start of [date] without a time. */
    fun endsAt(zone: ZoneId): ZonedDateTime = time?.let { date.atTime(it).atZone(zone) } ?: date.atStartOfDay(zone)

    /** Real time left until [endsAt], so a day when the clocks change counts 23 or 25 hours. */
    fun timeLeft(now: ZonedDateTime): Duration = Duration.between(now, endsAt(now.zone))

    /** A countdown with a time is over once that moment comes; one without stays for its whole day. */
    fun isPast(now: ZonedDateTime): Boolean = if (time == null) date < now.toLocalDate() else !now.isBefore(endsAt(now.zone))
}
