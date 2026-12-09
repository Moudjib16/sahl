package io.github.moudjib16.sahl.feature.habits.data

import androidx.room.Entity
import androidx.room.ForeignKey
import io.github.moudjib16.sahl.core.featureapi.LocalDateAsText
import kotlinx.serialization.Serializable
import java.time.LocalDate

/** A habit done on [date]; one row per habit and day. */
@Entity(
    tableName = "habit_checks",
    primaryKeys = ["habitId", "date"],
    foreignKeys = [
        ForeignKey(entity = Habit::class, parentColumns = ["id"], childColumns = ["habitId"], onDelete = ForeignKey.CASCADE),
    ],
)
@Serializable
data class HabitCheck(
    val habitId: Long,
    @Serializable(with = LocalDateAsText::class) val date: LocalDate,
)
