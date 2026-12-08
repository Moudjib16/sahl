package io.github.moudjib16.sahl.feature.budget.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.feature.budget.data.BudgetRepository
import io.github.moudjib16.sahl.feature.budget.data.Category
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val repository: BudgetRepository,
) : ViewModel() {

    val categories: StateFlow<List<Category>?> =
        repository.categories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun save(category: Category) {
        if (category.archived && isLastActiveOfItsType(category)) return
        viewModelScope.launch { repository.saveCategory(category) }
    }

    // Every transaction needs a category of its type, so each type keeps at least one active.
    private fun isLastActiveOfItsType(category: Category): Boolean =
        categories.value.orEmpty().filter { it.type == category.type && !it.archived }.map { it.id } == listOf(category.id)
}
