package io.github.moudjib16.sahl.feature.budget.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.feature.budget.TransactionEditRoute
import io.github.moudjib16.sahl.feature.budget.data.AccountBalance
import io.github.moudjib16.sahl.feature.budget.data.BudgetRepository
import io.github.moudjib16.sahl.feature.budget.data.Category
import io.github.moudjib16.sahl.feature.budget.data.Transaction
import io.github.moudjib16.sahl.feature.budget.data.Transfer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class TransactionEditViewModel @Inject constructor(
    private val repository: BudgetRepository,
    private val preferences: UserPreferencesRepository,
    private val clock: Clock,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<TransactionEditRoute>()
    val isNew = route.transactionId == 0L && route.transferId == 0L
    private var original: Transaction? = null
    private var originalTransfer: Transfer? = null

    /** Null until the transaction (or the defaults for a new one) has loaded. */
    var form by mutableStateOf(savedStateHandle.get<TransactionForm>(KEY_FORM))
        private set

    /** Read once on open: the amount being typed is interpreted in this currency. */
    var currencyCode by mutableStateOf<String?>(null)
        private set

    /** Set once the screen should close: after saving, or when the transaction no longer exists. */
    var isFinished by mutableStateOf(false)
        private set

    val accounts: StateFlow<List<AccountBalance>> =
        repository.accounts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val categories: StateFlow<List<Category>> =
        repository.categories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            val currency = preferences.currencyCode.first()
            if (route.transactionId != 0L) original = repository.getTransaction(route.transactionId)
            if (route.transferId != 0L) originalTransfer = repository.getTransfer(route.transferId)
            if (!isNew && original == null && originalTransfer == null) {
                isFinished = true
                return@launch
            }
            // After process death the saved form wins over the stored transaction.
            if (form == null) {
                val defaultAccount = repository.accounts.first().firstOrNull { !it.account.archived }?.account?.id ?: 0
                val initialCategory = route.initialCategoryHint?.let { hint ->
                    repository.categories.first()
                        .firstOrNull { !it.archived && it.type == route.initialType && it.icon == hint }
                        ?.id
                } ?: 0
                update(
                    original?.toForm(currency)
                        ?: originalTransfer?.toForm(currency)
                        ?: TransactionForm(
                            amountText = route.initialAmountMinor?.takeIf { it > 0 }?.let { amountText(it, currency) }.orEmpty(),
                            type = route.initialType,
                            categoryId = initialCategory,
                            accountId = defaultAccount,
                            date = route.initialDateEpochDay?.let(LocalDate::ofEpochDay) ?: repository.today(),
                            note = route.initialNote.orEmpty(),
                        ),
                )
            }
            currencyCode = currency
        }
    }

    fun update(form: TransactionForm) {
        this.form = form
        savedStateHandle[KEY_FORM] = form
    }

    fun save() {
        val currency = currencyCode ?: return
        val form = form?.takeIf { it.canSave(currency) } ?: return
        viewModelScope.launch {
            if (form.isTransfer) {
                repository.saveTransfer(form.toTransfer(originalTransfer, currency, clock.instant()))
            } else {
                repository.saveTransaction(form.toTransaction(original, currency, clock.instant()), form.repeat.takeIf { isNew })
            }
            isFinished = true
        }
    }

    private companion object {
        const val KEY_FORM = "form"
    }
}
