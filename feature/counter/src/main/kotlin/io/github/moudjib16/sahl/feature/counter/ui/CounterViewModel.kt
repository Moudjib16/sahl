package io.github.moudjib16.sahl.feature.counter.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.feature.counter.CounterDetailRoute
import io.github.moudjib16.sahl.feature.counter.data.Counter
import io.github.moudjib16.sahl.feature.counter.data.CounterRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CounterViewModel @Inject constructor(
    private val repository: CounterRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val id = savedStateHandle.toRoute<CounterDetailRoute>().id

    val counter: StateFlow<Counter?> =
        repository.observe(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _targetReached = Channel<Unit>(Channel.BUFFERED)

    /** Fires once for the tap that takes the count to its target, for the stronger haptic. */
    val targetReached: Flow<Unit> = _targetReached.receiveAsFlow()

    fun increment() {
        viewModelScope.launch {
            // Decided from the saved row, not the screen's copy, which can lag behind fast taps.
            if (repository.increment(id)?.stepReachedTarget() == true) _targetReached.send(Unit)
        }
    }

    fun decrement() {
        viewModelScope.launch { repository.decrement(id) }
    }

    fun reset() {
        viewModelScope.launch { repository.reset(id) }
    }

    fun update(counter: Counter) {
        viewModelScope.launch { repository.update(counter) }
    }
}
