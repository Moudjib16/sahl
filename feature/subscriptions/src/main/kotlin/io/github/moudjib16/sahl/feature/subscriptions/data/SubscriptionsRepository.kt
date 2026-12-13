package io.github.moudjib16.sahl.feature.subscriptions.data

import io.github.moudjib16.sahl.core.common.escapeLikeQuery
import io.github.moudjib16.sahl.feature.subscriptions.work.SubscriptionReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SubscriptionsRepository @Inject constructor(
    private val dao: SubscriptionsDao,
    private val clock: Clock,
    private val scheduler: SubscriptionReminderScheduler,
) {
    val subscriptions: Flow<List<Subscription>> = dao.observeAll()

    fun today(): LocalDate = LocalDate.now(clock)

    fun search(query: String): Flow<List<Subscription>> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return flowOf(emptyList())
        return dao.search(escapeLikeQuery(trimmed))
    }

    suspend fun get(id: Long): Subscription? = dao.getById(id)

    suspend fun save(subscription: Subscription): Long {
        val normalized = subscription.copy(
            name = subscription.name.trim(),
            note = subscription.note?.trim()?.ifEmpty { null },
        )
        val id = if (normalized.id == 0L) dao.insert(normalized) else normalized.id.also { dao.update(normalized) }
        if (normalized.status == SubscriptionStatus.ACTIVE && normalized.reminderDaysBefore != null) {
            scheduler.ensureScheduled()
        }
        return id
    }

    /** Advances [subscription] by one billing cycle and returns the updated row. */
    suspend fun markPaid(subscription: Subscription): Subscription {
        val updated = subscription.copy(
            nextRenewalDate = subscription.cycle.nextAfter(subscription.nextRenewalDate),
            status = SubscriptionStatus.ACTIVE,
            lastRemindedForDate = null,
        )
        dao.update(updated)
        return updated
    }

    suspend fun setStatus(subscription: Subscription, status: SubscriptionStatus) {
        val updated = subscription.copy(status = status)
        dao.update(updated)
        if (status == SubscriptionStatus.ACTIVE && updated.reminderDaysBefore != null) {
            scheduler.ensureScheduled()
        }
    }

    suspend fun delete(subscription: Subscription) = dao.delete(subscription)

    /** Puts a deleted or overwritten subscription back with its original id, for undo. */
    suspend fun restore(subscription: Subscription) {
        dao.insert(subscription)
        if (subscription.status == SubscriptionStatus.ACTIVE && subscription.reminderDaysBefore != null) {
            scheduler.ensureScheduled()
        }
    }

    /** Returns active subscriptions whose renewal reminder should fire today and marks them reminded. */
    suspend fun claimDueReminders(): List<Subscription> {
        val today = today()
        val due = dao.getAll().filter { it.isReminderDueOn(today) }
        due.forEach { subscription ->
            dao.update(subscription.copy(lastRemindedForDate = subscription.nextRenewalDate))
        }
        return due
    }
}
