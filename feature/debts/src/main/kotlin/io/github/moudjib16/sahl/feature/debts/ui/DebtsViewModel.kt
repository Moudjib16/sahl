package io.github.moudjib16.sahl.feature.debts.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.common.currentDate
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.feature.debts.data.DebtDirection
import io.github.moudjib16.sahl.feature.debts.data.DebtSummary
import io.github.moudjib16.sahl.feature.debts.data.DebtsRepository
import io.github.moudjib16.sahl.feature.debts.data.PersonBalance
import io.github.moudjib16.sahl.feature.debts.data.byPerson
import io.github.moudjib16.sahl.feature.debts.data.netMinor
import io.github.moudjib16.sahl.feature.debts.data.openTotalMinor
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

enum class DebtsView { OWED_TO_ME, I_OWE, PEOPLE }

data class DebtsUiState(
    /** Null until the first values have loaded. */
    val currencyCode: String? = null,
    val today: LocalDate = LocalDate.MIN,
    val view: DebtsView = DebtsView.OWED_TO_ME,
    val showSettled: Boolean = false,
    val owedToMeMinor: Long = 0,
    val iOweMinor: Long = 0,
    /** Debts of the chosen direction, open or settled depending on [showSettled]; empty in the people view. */
    val debts: List<DebtSummary> = emptyList(),
    val people: List<PersonBalance> = emptyList(),
) {
    val isLoading get() = currencyCode == null
    val netMinor get() = owedToMeMinor - iOweMinor
}

@HiltViewModel
class DebtsViewModel @Inject constructor(
    repository: DebtsRepository,
    preferences: UserPreferencesRepository,
    clock: Clock,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val uiState: StateFlow<DebtsUiState> = combine(
        repository.summaries,
        preferences.currencyCode,
        currentDate(clock),
        savedStateHandle.getStateFlow(KEY_VIEW, DebtsView.OWED_TO_ME.name),
        savedStateHandle.getStateFlow(KEY_SETTLED, false),
    ) { summaries, currencyCode, today, viewName, showSettled ->
        val view = DebtsView.valueOf(viewName)
        val direction = if (view == DebtsView.I_OWE) DebtDirection.I_OWE else DebtDirection.OWED_TO_ME
        DebtsUiState(
            currencyCode = currencyCode,
            today = today,
            view = view,
            showSettled = showSettled,
            owedToMeMinor = summaries.openTotalMinor(DebtDirection.OWED_TO_ME),
            iOweMinor = summaries.openTotalMinor(DebtDirection.I_OWE),
            debts = if (view == DebtsView.PEOPLE) emptyList() else summaries.filter { it.debt.direction == direction && it.isSettled == showSettled },
            people = if (view == DebtsView.PEOPLE) summaries.byPerson() else emptyList(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DebtsUiState())

    fun selectView(view: DebtsView) {
        savedStateHandle[KEY_VIEW] = view.name
        savedStateHandle[KEY_SETTLED] = false
    }

    fun setShowSettled(show: Boolean) {
        savedStateHandle[KEY_SETTLED] = show
    }

    private companion object {
        const val KEY_VIEW = "view"
        const val KEY_SETTLED = "settled"
    }
}
