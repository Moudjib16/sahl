package io.github.moudjib16.sahl.core.featureapi

import kotlinx.coroutines.flow.Flow

/** Provides global search results for one feature without coupling it to the shell or other features. */
interface SearchSource {
    val featureId: String

    fun search(query: String): Flow<List<SearchResult>>
}

data class SearchResult(
    val title: String,
    val detail: String? = null,
    val route: Any,
)
