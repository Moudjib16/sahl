package io.github.moudjib16.sahl.feature.debts.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.feature.debts.DebtEditRoute
import io.github.moudjib16.sahl.feature.debts.data.Debt
import io.github.moudjib16.sahl.feature.debts.data.DebtsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class DebtEditViewModel @Inject constructor(
    private val repository: DebtsRepository,
    private val preferences: UserPreferencesRepository,
    private val clock: Clock,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<DebtEditRoute>()
    val isNew = route.debtId == 0L
    private var original: Debt? = null

    /** Null until the debt (or the defaults for a new one) has loaded. */
    var form by mutableStateOf(savedStateHandle.get<DebtForm>(KEY_FORM))
        private set

    /** Read once on open: the amount being typed is interpreted in this currency. */
    var currencyCode by mutableStateOf<String?>(null)
        private set

    /** What has been paid back already; the amount cannot go below it. */
    var paidMinor by mutableStateOf(0L)
        private set

    /** Set once the screen should close: after saving, or when the debt no longer exists. */
    var isFinished by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            val currency = preferences.currencyCode.first()
            original = if (isNew) null else repository.debt(route.debtId)
            if (!isNew && original == null) {
                isFinished = true
                return@launch
            }
            if (!isNew) paidMinor = repository.paidMinor(route.debtId)
            // After process death the saved form wins over the stored debt.
            if (form == null) {
                update(original?.toForm(currency) ?: DebtForm(direction = route.direction, date = LocalDate.now(clock)))
            }
            currencyCode = currency
        }
    }

    fun update(form: DebtForm) {
        this.form = form
        savedStateHandle[KEY_FORM] = form
    }

    fun save() {
        val currency = currencyCode ?: return
        val form = form?.takeIf { it.canSave(currency, paidMinor) } ?: return
        val amount = requireNotNull(form.amountMinor(currency))
        viewModelScope.launch {
            val existing = original
            if (existing == null) {
                repository.add(form.person, form.direction, amount, form.date, form.dueDate, form.note)
            } else {
                repository.update(
                    existing.copy(
                        person = form.person,
                        direction = form.direction,
                        amountMinor = amount,
                        date = form.date,
                        dueDate = form.dueDate,
                        note = form.note,
                    ),
                )
            }
            isFinished = true
        }
    }

    private companion object {
        const val KEY_FORM = "form"
    }
}
