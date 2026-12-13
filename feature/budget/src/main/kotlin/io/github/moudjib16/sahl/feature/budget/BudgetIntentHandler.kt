package io.github.moudjib16.sahl.feature.budget

import io.github.moudjib16.sahl.core.featureapi.FeatureIntent
import io.github.moudjib16.sahl.core.featureapi.FeatureIntentHandler
import io.github.moudjib16.sahl.core.featureapi.TransactionKind
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import javax.inject.Inject

/** Maps cross-feature transaction intents to a prefilled [TransactionEditRoute]. */
internal class BudgetIntentHandler @Inject constructor() : FeatureIntentHandler {
    override val targetFeatureId = "budget"

    override fun routeFor(intent: FeatureIntent): Any? = when (intent) {
        is FeatureIntent.RecordTransaction -> TransactionEditRoute(
            initialType = when (intent.kind) {
                TransactionKind.EXPENSE -> TransactionType.EXPENSE
                TransactionKind.INCOME -> TransactionType.INCOME
            },
            initialAmountMinor = intent.amountMinor?.takeIf { it > 0 },
            initialDateEpochDay = intent.date?.toEpochDay(),
            initialNote = intent.note?.trim()?.ifEmpty { null },
            initialCategoryHint = intent.categoryHint,
        )
    }
}
