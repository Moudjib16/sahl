package io.github.moudjib16.sahl.feature.subscriptions.di

import android.content.Context
import androidx.room.Room
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.moudjib16.sahl.feature.subscriptions.data.SubscriptionsDao
import io.github.moudjib16.sahl.feature.subscriptions.data.SubscriptionsDatabase
import io.github.moudjib16.sahl.feature.subscriptions.work.SubscriptionReminderScheduler
import io.github.moudjib16.sahl.feature.subscriptions.work.WorkManagerSubscriptionReminderScheduler
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object SubscriptionsDataModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SubscriptionsDatabase =
        Room.databaseBuilder(context, SubscriptionsDatabase::class.java, "subscriptions.db").build()

    @Provides
    fun provideDao(database: SubscriptionsDatabase): SubscriptionsDao = database.subscriptionsDao()
}

@Module
@InstallIn(SingletonComponent::class)
internal abstract class SubscriptionsWorkModule {
    @Binds
    abstract fun bindScheduler(impl: WorkManagerSubscriptionReminderScheduler): SubscriptionReminderScheduler
}
