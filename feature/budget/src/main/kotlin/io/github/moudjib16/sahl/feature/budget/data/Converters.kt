package io.github.moudjib16.sahl.feature.budget.data

import androidx.room.TypeConverter
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

internal class Converters {
    @TypeConverter
    fun instantToMillis(instant: Instant): Long = instant.toEpochMilli()

    @TypeConverter
    fun millisToInstant(millis: Long): Instant = Instant.ofEpochMilli(millis)

    // Day numbers sort and compare correctly in SQL, which month and range filters rely on.
    @TypeConverter
    fun dateToEpochDay(date: LocalDate): Long = date.toEpochDay()

    @TypeConverter
    fun epochDayToDate(day: Long): LocalDate = LocalDate.ofEpochDay(day)

    @TypeConverter
    fun monthToText(month: YearMonth): String = month.toString()

    @TypeConverter
    fun textToMonth(text: String): YearMonth = YearMonth.parse(text)
}
