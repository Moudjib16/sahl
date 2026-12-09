package io.github.moudjib16.sahl.feature.habits.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import io.github.moudjib16.sahl.core.featureapi.InstantAsMillis
import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

/** Every weekday set: Monday is bit 0 (1), Sunday bit 6 (64). */
const val EVERY_DAY = 127

@Entity(tableName = "habits")
@Serializable
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** ARGB color. */
    val color: Int,
    /** The days it is scheduled on, one bit per weekday; see [EVERY_DAY]. */
    val weekdays: Int = EVERY_DAY,
    val position: Int,
    val archived: Boolean = false,
    @Serializable(with = InstantAsMillis::class) val createdAt: Instant,
) {
    fun isScheduledOn(day: DayOfWeek): Boolean = weekdays and day.bit() != 0

    fun isScheduledOn(date: LocalDate): Boolean = isScheduledOn(date.dayOfWeek)
}

fun DayOfWeek.bit(): Int = 1 shl (value - 1)
