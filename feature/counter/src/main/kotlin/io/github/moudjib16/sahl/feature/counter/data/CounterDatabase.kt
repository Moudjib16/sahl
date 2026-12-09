package io.github.moudjib16.sahl.feature.counter.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [Counter::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class CounterDatabase : RoomDatabase() {
    abstract fun counterDao(): CounterDao
}
