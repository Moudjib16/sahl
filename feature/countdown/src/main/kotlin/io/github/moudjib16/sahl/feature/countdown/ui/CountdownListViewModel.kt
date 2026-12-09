package io.github.moudjib16.sahl.feature.countdown.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.feature.countdown.data.Countdown
import io.github.moudjib16.sahl.feature.countdown.data.CountdownRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import javax.inject.Inject

data class CountdownListUiState(
    /** Now, to the minute; null until loaded. */
    val now: ZonedDateTime? = null,
    /** Countdowns that have not passed, soonest first. */
    val upcoming: List<Countdown> = emptyList(),
    /** Passed countdowns not yet archived, most recent first. */
    val past: List<Countdown> = emptyList(),
    val archived: List<Countdown> = emptyList(),
) {
    val isLoading get() = now == null
}

sealed interface CountdownEvent {
    val countdown: Countdown

    data class Archived(override val countdown: Countdown) : CountdownEvent
    data class Deleted(override val countdown: Countdown) : CountdownEvent
}

@HiltViewModel
class CountdownListViewModel @Inject constructor(
    private val repository: CountdownRepository,
) : ViewModel() {

    val uiState: StateFlow<CountdownListUiState> =
        combine(repository.now, repository.countdowns) { now, countdowns ->
            val (archived, active) = countdowns.partition { it.archived }
            val (past, upcoming) = active.partition { it.isPast(now) }
            CountdownListUiState(now, upcoming, past.reversed(), archived.reversed())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CountdownListUiState())

    private val _events = Channel<CountdownEvent>(Channel.BUFFERED)
    val events: Flow<CountdownEvent> = _events.receiveAsFlow()

    fun add(title: String, date: LocalDate, time: LocalTime?, inHours: Boolean, color: Int) {
        viewModelScope.launch { repository.add(title, date, time, inHours, color) }
    }

    fun update(countdown: Countdown) {
        viewModelScope.launch { repository.update(countdown) }
    }

    fun archive(countdown: Countdown) {
        viewModelScope.launch {
            repository.update(countdown.copy(archived = true))
            _events.send(CountdownEvent.Archived(countdown))
        }
    }

    fun unarchive(countdown: Countdown) {
        viewModelScope.launch { repository.update(countdown.copy(archived = false)) }
    }

    fun delete(countdown: Countdown) {
        viewModelScope.launch {
            repository.delete(countdown)
            _events.send(CountdownEvent.Deleted(countdown))
        }
    }

    fun undo(event: CountdownEvent) {
        viewModelScope.launch {
            when (event) {
                // The event holds the countdown as it was before archiving, so saving it brings that back.
                is CountdownEvent.Archived -> repository.update(event.countdown)
                is CountdownEvent.Deleted -> repository.restore(event.countdown)
            }
        }
    }
}
