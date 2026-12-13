package io.github.moudjib16.sahl.feature.subscriptions.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.feature.subscriptions.SubscriptionEditRoute
import io.github.moudjib16.sahl.feature.subscriptions.data.Subscription
import io.github.moudjib16.sahl.feature.subscriptions.data.SubscriptionsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

@HiltViewModel
class SubscriptionEditViewModel @Inject constructor(
    private val repository: SubscriptionsRepository,
    private val preferences: UserPreferencesRepository,
    private val clock: Clock,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val subscriptionId = savedStateHandle.toRoute<SubscriptionEditRoute>().subscriptionId
    val isNew = subscriptionId == 0L
    private var original: Subscription? = null

    var form by mutableStateOf(savedStateHandle.get<SubscriptionForm>(KEY_FORM))
        private set

    var currencyCode by mutableStateOf<String?>(null)
        private set

    var isFinished by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            val currency = preferences.currencyCode.first()
            if (!isNew) {
                original = repository.get(subscriptionId)
                if (original == null) {
                    isFinished = true
                    return@launch
                }
            }
            if (form == null) {
                update(original?.toForm(currency) ?: SubscriptionForm(nextRenewalDate = repository.today()))
            }
            currencyCode = currency
        }
    }

    fun update(form: SubscriptionForm) {
        this.form = form
        savedStateHandle[KEY_FORM] = form
    }

    fun save() {
        val currency = currencyCode ?: return
        val form = form?.takeIf { it.canSave(currency) } ?: return
        viewModelScope.launch {
            repository.save(form.toSubscription(original, currency, clock.instant()))
            isFinished = true
        }
    }

    private companion object {
        const val KEY_FORM = "form"
    }
}
