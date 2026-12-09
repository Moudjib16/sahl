package io.github.moudjib16.sahl.feature.timer.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [StudySession::class, TimerSettings::class, ActiveTimer::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class TimerDatabase : RoomDatabase() {
    abstract fun timerDao(): TimerDao
}
