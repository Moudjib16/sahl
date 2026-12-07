package io.github.moudjib16.sahl.feature.budget.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.feature.budget.data.BudgetRepository
import kotlinx.coroutines.flow.StateFlow
import java.time.YearMonth
import javax.inject.Inject

/** The month shown by every Budget tab; the tabs read it so they always agree. */
@HiltViewModel
class BudgetViewModel @Inject constructor(
    repository: BudgetRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val month: StateFlow<YearMonth> = savedStateHandle.getStateFlow(KEY_MONTH, YearMonth.from(repository.today()))

    fun showMonth(month: YearMonth) {
        savedStateHandle[KEY_MONTH] = month
    }

    private companion object {
        const val KEY_MONTH = "month"
    }
}
