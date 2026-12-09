package io.github.moudjib16.sahl.feature.shopping.data

import androidx.room.TypeConverter
import java.time.Instant

internal class Converters {
    @TypeConverter
    fun instantToMillis(instant: Instant): Long = instant.toEpochMilli()

    @TypeConverter
    fun millisToInstant(millis: Long): Instant = Instant.ofEpochMilli(millis)
}
