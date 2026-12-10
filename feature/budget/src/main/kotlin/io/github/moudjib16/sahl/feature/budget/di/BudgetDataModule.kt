package io.github.moudjib16.sahl.feature.budget.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.moudjib16.sahl.feature.budget.R
import io.github.moudjib16.sahl.feature.budget.data.BudgetDatabase
import io.github.moudjib16.sahl.feature.budget.data.SeedBudgetDefaults
import io.github.moudjib16.sahl.feature.budget.recurring.RecurringScheduler
import io.github.moudjib16.sahl.feature.budget.recurring.WorkManagerRecurringScheduler
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object BudgetDataModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BudgetDatabase =
        Room.databaseBuilder(context, BudgetDatabase::class.java, "budget.db")
            .addCallback(SeedBudgetDefaults(context.getString(R.string.budget_default_account)) { context.getString(it.name) })
            .build()

    @Provides
    fun provideRecurringScheduler(scheduler: WorkManagerRecurringScheduler): RecurringScheduler = scheduler
}
