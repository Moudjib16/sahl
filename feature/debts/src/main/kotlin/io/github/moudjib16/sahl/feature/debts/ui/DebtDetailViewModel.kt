package io.github.moudjib16.sahl.feature.debts.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.common.currentDate
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.featureapi.FeatureIntent
import io.github.moudjib16.sahl.core.featureapi.FeatureLinks
import io.github.moudjib16.sahl.core.featureapi.TransactionKind
import io.github.moudjib16.sahl.feature.debts.DebtDetailRoute
import io.github.moudjib16.sahl.feature.debts.data.DebtDirection
import io.github.moudjib16.sahl.feature.debts.data.DebtSummary
import io.github.moudjib16.sahl.feature.debts.data.DebtsRepository
import io.github.moudjib16.sahl.feature.debts.data.Repayment
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class DebtDetailUiState(
    val currencyCode: String? = null,
    val today: LocalDate = LocalDate.MIN,
    /** Null while loading, and after the debt has been deleted. */
    val summary: DebtSummary? = null,
    val repayments: List<Repayment> = emptyList(),
) {
    val isLoading get() = currencyCode == null

    /** True once the debt has been deleted, so the screen can close. */
    val isGone get() = currencyCode != null && summary == null
}

sealed interface DebtDetailEvent {
    data class RepaymentRecorded(val budgetRoute: Any) : DebtDetailEvent
    data class RepaymentDeleted(val repayment: Repayment) : DebtDetailEvent
}

@HiltViewModel
class DebtDetailViewModel @Inject constructor(
    private val repository: DebtsRepository,
    private val links: FeatureLinks,
    preferences: UserPreferencesRepository,
    clock: Clock,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val debtId = savedStateHandle.toRoute<DebtDetailRoute>().debtId

    val uiState: StateFlow<DebtDetailUiState> = combine(
        repository.summary(debtId),
        repository.repayments(debtId),
        preferences.currencyCode,
        currentDate(clock),
    ) { summary, repayments, currencyCode, today ->
        DebtDetailUiState(currencyCode, today, summary, repayments)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DebtDetailUiState())

    private val _events = Channel<DebtDetailEvent>(Channel.BUFFERED)
    val events: Flow<DebtDetailEvent> = _events.receiveAsFlow()

    /** The repository refuses an amount that is not positive or is more than what is left. */
    fun addRepayment(amountMinor: Long, date: LocalDate, note: String) {
        val currentDebt = uiState.value.summary?.debt
        viewModelScope.launch {
            if (!repository.addRepayment(debtId, amountMinor, date, note)) return@launch
            val debt = currentDebt ?: repository.debt(debtId) ?: return@launch
            val trimmedNote = note.trim()
            val budgetNote = if (trimmedNote.isNotEmpty()) "${debt.person} — $trimmedNote" else debt.person
            val kind = when (debt.direction) {
                DebtDirection.OWED_TO_ME -> TransactionKind.INCOME
                DebtDirection.I_OWE -> TransactionKind.EXPENSE
            }
            val route = links.routeFor(
                FeatureIntent.RecordTransaction(
                    kind = kind,
                    amountMinor = amountMinor,
                    date = date,
                    note = budgetNote,
                    categoryHint = "other",
                ),
            )
            if (route != null) _events.send(DebtDetailEvent.RepaymentRecorded(route))
        }
    }

    fun deleteRepayment(repayment: Repayment) {
        viewModelScope.launch {
            repository.deleteRepayment(repayment)
            _events.send(DebtDetailEvent.RepaymentDeleted(repayment))
        }
    }

    fun undo(event: DebtDetailEvent) {
        if (event is DebtDetailEvent.RepaymentDeleted) viewModelScope.launch { repository.restoreRepayment(event.repayment) }
    }

    fun deleteDebt() {
        val debt = uiState.value.summary?.debt ?: return
        viewModelScope.launch { repository.delete(debt) }
    }
}
