package io.github.moudjib16.sahl.core.featureapi

import java.time.LocalDate

enum class TransactionKind { EXPENSE, INCOME }

/** Cross-feature actions handled by another feature without a direct module dependency. */
sealed interface FeatureIntent {
    data class RecordTransaction(
        val kind: TransactionKind,
        val amountMinor: Long? = null,
        val date: LocalDate? = null,
        val note: String? = null,
        /** Matches a default category icon key such as "shopping", "bills" or "other". */
        val categoryHint: String? = null,
    ) : FeatureIntent
}

/** Bound into a Hilt set by each feature that handles cross-feature intents, like [SearchSource]. */
interface FeatureIntentHandler {
    val targetFeatureId: String

    /** Returns a navigation route prefilled for [intent], or null if this handler ignores it. */
    fun routeFor(intent: FeatureIntent): Any?
}

/** Resolves cross-feature intents against registered handlers and feature visibility. */
fun interface FeatureLinks {
    /** Returns a route for [intent], or null if no handler supports it or its feature is hidden. */
    suspend fun routeFor(intent: FeatureIntent): Any?
}
