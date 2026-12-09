package io.github.moudjib16.sahl.feature.debts.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [Debt::class, Repayment::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class DebtsDatabase : RoomDatabase() {
    abstract fun debtsDao(): DebtsDao
}
