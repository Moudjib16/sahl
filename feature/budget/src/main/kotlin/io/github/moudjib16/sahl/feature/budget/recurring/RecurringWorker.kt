package io.github.moudjib16.sahl.feature.budget.recurring

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.moudjib16.sahl.feature.budget.data.BudgetRepository

/** Adds the recurring transactions that came due while the app was closed. */
class RecurringWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    // WorkManager creates workers itself, so the repository comes from Hilt through an entry point.
    // Entry point getters share one component, hence a name that cannot clash with Todo's.
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun budgetRepository(): BudgetRepository
    }

    override suspend fun doWork(): Result {
        EntryPointAccessors.fromApplication<Dependencies>(applicationContext).budgetRepository().addDueRecurring()
        return Result.success()
    }
}
