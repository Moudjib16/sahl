package io.github.moudjib16.sahl.feature.subscriptions.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [Subscription::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class SubscriptionsDatabase : RoomDatabase() {
    abstract fun subscriptionsDao(): SubscriptionsDao
}
