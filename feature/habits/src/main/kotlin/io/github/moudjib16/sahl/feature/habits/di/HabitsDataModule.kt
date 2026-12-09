package io.github.moudjib16.sahl.feature.habits.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.moudjib16.sahl.feature.habits.data.HabitDao
import io.github.moudjib16.sahl.feature.habits.data.HabitsDatabase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object HabitsDataModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): HabitsDatabase =
        Room.databaseBuilder(context, HabitsDatabase::class.java, "habits.db").build()

    @Provides
    fun provideHabitDao(database: HabitsDatabase): HabitDao = database.habitDao()
}
