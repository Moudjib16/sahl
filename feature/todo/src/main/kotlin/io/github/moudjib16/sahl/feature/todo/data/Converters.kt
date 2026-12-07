package io.github.moudjib16.sahl.feature.todo.data

import androidx.room.TypeConverter
import java.time.Instant

internal class Converters {
    @TypeConverter
    fun instantToMillis(instant: Instant?): Long? = instant?.toEpochMilli()

    @TypeConverter
    fun millisToInstant(millis: Long?): Instant? = millis?.let(Instant::ofEpochMilli)

    @TypeConverter
    fun priorityToValue(priority: Priority): Int = priority.value

    @TypeConverter
    fun valueToPriority(value: Int): Priority = Priority.fromValue(value)
}
