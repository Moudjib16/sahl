package io.github.moudjib16.sahl.feature.habits.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [Habit::class, HabitCheck::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class HabitsDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
}
