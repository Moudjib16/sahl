package io.github.moudjib16.sahl.feature.counter.data

import kotlinx.coroutines.flow.Flow
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CounterRepository @Inject constructor(
    private val dao: CounterDao,
    private val clock: Clock,
) {
    val counters: Flow<List<Counter>> = dao.observeAll()

    /** See [CounterDao.observeLatest]. */
    val latest: Flow<List<Counter>> = dao.observeLatest()

    fun observe(id: Long): Flow<Counter?> = dao.observe(id)

    suspend fun add(name: String, color: Int, step: Int, target: Int?) {
        dao.insert(
            Counter(
                name = name.trim(),
                step = step,
                target = target,
                color = color,
                position = dao.nextPosition(),
                updatedAt = clock.instant(),
            ),
        )
    }

    suspend fun update(counter: Counter) = dao.update(counter.copy(name = counter.name.trim()))

    suspend fun increment(id: Long): Counter? = dao.increment(id, clock.instant())

    suspend fun decrement(id: Long) = dao.decrement(id, clock.instant())

    suspend fun reset(id: Long) = dao.reset(id, clock.instant())

    suspend fun move(counter: Counter, offset: Int) = dao.move(counter.id, offset)

    suspend fun delete(counter: Counter) = dao.delete(counter)

    /** Puts a deleted counter back with its original id and position, for undo. */
    suspend fun restore(counter: Counter) {
        dao.insert(counter)
    }
}
