package io.github.moudjib16.sahl.feature.budget.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.moudjib16.sahl.feature.budget.R
import io.github.moudjib16.sahl.feature.budget.data.AccountDao
import io.github.moudjib16.sahl.feature.budget.data.BudgetDao
import io.github.moudjib16.sahl.feature.budget.data.BudgetDatabase
import io.github.moudjib16.sahl.feature.budget.data.CategoryDao
import io.github.moudjib16.sahl.feature.budget.data.SeedBudgetDefaults
import io.github.moudjib16.sahl.feature.budget.data.TransactionDao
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
    fun provideAccountDao(database: BudgetDatabase): AccountDao = database.accountDao()

    @Provides
    fun provideCategoryDao(database: BudgetDatabase): CategoryDao = database.categoryDao()

    @Provides
    fun provideTransactionDao(database: BudgetDatabase): TransactionDao = database.transactionDao()

    @Provides
    fun provideBudgetDao(database: BudgetDatabase): BudgetDao = database.budgetDao()
}
