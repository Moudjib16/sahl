package io.github.moudjib16.sahl.feature.counter.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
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
class CountersViewModel @Inject constructor(
    private val repository: CounterRepository,
) : ViewModel() {

    /** Null until the first read, so the empty state does not flash on open. */
    val counters: StateFlow<List<Counter>?> =
        repository.counters.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _deleted = Channel<Counter>(Channel.BUFFERED)

    /** Each deleted counter, as it was, for the undo snackbar. */
    val deleted: Flow<Counter> = _deleted.receiveAsFlow()

    fun add(name: String, color: Int, step: Int, target: Int?) {
        viewModelScope.launch { repository.add(name, color, step, target) }
    }

    fun update(counter: Counter) {
        viewModelScope.launch { repository.update(counter) }
    }

    fun move(counter: Counter, offset: Int) {
        viewModelScope.launch { repository.move(counter, offset) }
    }

    fun delete(counter: Counter) {
        viewModelScope.launch {
            repository.delete(counter)
            _deleted.send(counter)
        }
    }

    fun undoDelete(counter: Counter) {
        viewModelScope.launch { repository.restore(counter) }
    }
}
