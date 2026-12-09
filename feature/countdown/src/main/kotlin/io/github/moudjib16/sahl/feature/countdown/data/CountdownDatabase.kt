package io.github.moudjib16.sahl.feature.countdown.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [Countdown::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class CountdownDatabase : RoomDatabase() {
    abstract fun countdownDao(): CountdownDao
}
