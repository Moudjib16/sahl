package io.github.moudjib16.sahl.feature.debts.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.moudjib16.sahl.core.common.MoneyFormatter
import io.github.moudjib16.sahl.core.common.matchingSnippet
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.featureapi.SearchResult
import io.github.moudjib16.sahl.core.featureapi.SearchSource
import io.github.moudjib16.sahl.feature.debts.DebtDetailRoute
import io.github.moudjib16.sahl.feature.debts.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

class DebtsSearchSource internal constructor(
    private val repository: DebtsRepository,
    private val preferences: UserPreferencesRepository,
    private val owedToMeLabel: () -> String,
    private val iOweLabel: () -> String,
    private val paidOffLabel: () -> String,
) : SearchSource {
    @Inject
    constructor(
        repository: DebtsRepository,
        preferences: UserPreferencesRepository,
        @ApplicationContext context: Context,
    ) : this(
        repository = repository,
        preferences = preferences,
        owedToMeLabel = { context.getString(R.string.debts_owed_to_me) },
        iOweLabel = { context.getString(R.string.debts_i_owe) },
        paidOffLabel = { context.getString(R.string.debts_paid_off) },
    )

    override val featureId: String = "debts"

    override fun search(query: String): Flow<List<SearchResult>> {
        if (query.isBlank()) return flowOf(emptyList())
        return combine(repository.search(query), preferences.currencyCode) { summaries, currency ->
            val paidOff = paidOffLabel()
            val owedToMe = owedToMeLabel()
            val iOwe = iOweLabel()
            summaries.map { summary ->
                val status = if (summary.isSettled) {
                    paidOff
                } else {
                    val direction = if (summary.debt.direction == DebtDirection.OWED_TO_ME) owedToMe else iOwe
                    "$direction · ${MoneyFormatter.format(summary.remainingMinor, currency)}"
                }
                val noteSnippet = matchingSnippet(summary.debt.note, query)
                SearchResult(
                    title = summary.debt.person,
                    detail = if (noteSnippet != null) "$status · $noteSnippet" else status,
                    route = DebtDetailRoute(debtId = summary.debt.id),
                )
            }
        }
    }
}
