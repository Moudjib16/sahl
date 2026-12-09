package io.github.moudjib16.sahl.feature.countdown.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.moudjib16.sahl.feature.countdown.data.CountdownDao
import io.github.moudjib16.sahl.feature.countdown.data.CountdownDatabase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object CountdownDataModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CountdownDatabase =
        Room.databaseBuilder(context, CountdownDatabase::class.java, "countdown.db").build()

    @Provides
    fun provideCountdownDao(database: CountdownDatabase): CountdownDao = database.countdownDao()
}
