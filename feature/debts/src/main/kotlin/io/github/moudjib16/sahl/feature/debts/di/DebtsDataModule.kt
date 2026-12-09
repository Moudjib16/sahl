package io.github.moudjib16.sahl.feature.debts.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.moudjib16.sahl.feature.debts.data.DebtsDao
import io.github.moudjib16.sahl.feature.debts.data.DebtsDatabase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DebtsDataModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): DebtsDatabase =
        Room.databaseBuilder(context, DebtsDatabase::class.java, "debts.db").build()

    @Provides
    fun provideDebtsDao(database: DebtsDatabase): DebtsDao = database.debtsDao()
}
