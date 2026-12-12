package io.github.moudjib16.sahl.feature.shopping.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.moudjib16.sahl.core.featureapi.SearchResult
import io.github.moudjib16.sahl.core.featureapi.SearchSource
import io.github.moudjib16.sahl.feature.shopping.R
import io.github.moudjib16.sahl.feature.shopping.ShoppingRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ShoppingSearchSource internal constructor(
    private val repository: ShoppingRepository,
    private val inCartLabel: () -> String,
) : SearchSource {
    @Inject
    constructor(
        repository: ShoppingRepository,
        @ApplicationContext context: Context,
    ) : this(repository, { context.getString(R.string.shopping_search_in_cart) })

    override val featureId: String = "shopping"

    override fun search(query: String): Flow<List<SearchResult>> = repository.search(query).map { rows ->
        val label = inCartLabel()
        rows.map { row ->
            SearchResult(
                title = if (row.quantity != null) "${row.itemName} (${row.quantity})" else row.itemName,
                detail = if (row.isChecked) "${row.listName} · $label" else row.listName,
                route = ShoppingRoute(listId = row.listId),
            )
        }
    }
}
