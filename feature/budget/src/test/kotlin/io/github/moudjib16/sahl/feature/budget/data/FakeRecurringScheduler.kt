package io.github.moudjib16.sahl.feature.budget.data

import io.github.moudjib16.sahl.feature.budget.recurring.RecurringScheduler

class FakeRecurringScheduler : RecurringScheduler {
    var scheduled = false

    override fun ensureScheduled() {
        scheduled = true
    }
}
