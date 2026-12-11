package io.github.moudjib16.sahl.feature.counter.data

import io.github.moudjib16.sahl.core.featureapi.CounterWidgetSource
import io.github.moudjib16.sahl.core.featureapi.WidgetCounter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Feeds the Counter widget and runs its +1 through the same repository as the app. */
class CounterWidgetData @Inject constructor(
    private val repository: CounterRepository,
) : CounterWidgetSource {
    override val latest: Flow<WidgetCounter?> = repository.latest.map { counters ->
        counters.firstOrNull()?.let { counter ->
            WidgetCounter(
                id = counter.id,
                name = counter.name,
                count = counter.count,
                step = counter.step,
                target = counter.target,
            )
        }
    }

    override suspend fun increment(id: Long) {
        repository.increment(id)
    }
}
