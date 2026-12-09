package io.github.moudjib16.sahl.feature.timer.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.moudjib16.sahl.feature.timer.data.TimerDao
import io.github.moudjib16.sahl.feature.timer.data.TimerDatabase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object TimerDataModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TimerDatabase =
        Room.databaseBuilder(context, TimerDatabase::class.java, "timer.db").build()

    @Provides
    fun provideTimerDao(database: TimerDatabase): TimerDao = database.timerDao()
}
