package io.github.moudjib16.sahl.feature.counter.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.moudjib16.sahl.feature.counter.data.CounterDao
import io.github.moudjib16.sahl.feature.counter.data.CounterDatabase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object CounterDataModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CounterDatabase =
        Room.databaseBuilder(context, CounterDatabase::class.java, "counter.db").build()

    @Provides
    fun provideCounterDao(database: CounterDatabase): CounterDao = database.counterDao()
}
