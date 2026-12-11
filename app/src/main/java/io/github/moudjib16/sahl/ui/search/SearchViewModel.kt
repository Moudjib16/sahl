package io.github.moudjib16.sahl.ui.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.featureapi.SearchResult
import io.github.moudjib16.sahl.core.featureapi.SearchSource
import io.github.moudjib16.sahl.ui.inUserOrder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

internal const val MAX_RESULTS_PER_GROUP = 5
private const val DEFAULT_DEBOUNCE_MILLIS = 180L

data class SearchGroup(
    val feature: AppFeature,
    val results: List<SearchResult>,
    val totalCount: Int,
)

sealed interface SearchUiState {
    data object Prompt : SearchUiState
    data object Loading : SearchUiState
    data class Results(
        val query: String,
        val groups: List<SearchGroup>,
    ) : SearchUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel internal constructor(
    private val sources: Set<@JvmSuppressWildcards SearchSource>,
    private val features: Set<@JvmSuppressWildcards AppFeature>,
    private val preferences: UserPreferencesRepository,
    private val savedStateHandle: SavedStateHandle,
    private val debounceMillis: Long,
) : ViewModel() {

    @Inject
    constructor(
        sources: Set<@JvmSuppressWildcards SearchSource>,
        features: Set<@JvmSuppressWildcards AppFeature>,
        preferences: UserPreferencesRepository,
        savedStateHandle: SavedStateHandle,
    ) : this(sources, features, preferences, savedStateHandle, DEFAULT_DEBOUNCE_MILLIS)

    var query by mutableStateOf(savedStateHandle[KEY_QUERY] ?: "")
        private set

    val uiState: StateFlow<SearchUiState> = snapshotFlow { query }
        .map { it.trim() }
        .distinctUntilChanged()
        .flatMapLatest { trimmed ->
            if (trimmed.isEmpty()) {
                flowOf(SearchUiState.Prompt)
            } else {
                flow<SearchUiState> {
                    if (debounceMillis > 0) delay(debounceMillis)
                    emitAll(searchActiveSources(trimmed))
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = if (query.isBlank()) SearchUiState.Prompt else SearchUiState.Loading,
        )

    fun updateQuery(value: String) {
        query = value
        savedStateHandle[KEY_QUERY] = value
    }

    private fun searchActiveSources(query: String): Flow<SearchUiState> =
        combine(preferences.hiddenFeatures, preferences.featureOrder) { hidden, order ->
            val sourcesById = sources.associateBy { it.featureId }
            features.inUserOrder(order)
                .filterNot { it.id in hidden }
                .mapNotNull { feature -> sourcesById[feature.id]?.let { feature to it } }
        }.flatMapLatest { active ->
            if (active.isEmpty()) {
                flowOf(SearchUiState.Results(query = query, groups = emptyList()))
            } else {
                combine(active.map { (feature, source) -> source.search(query).map { feature to it } }) { pairs ->
                    val groups = pairs.mapNotNull { (feature, results) ->
                        if (results.isEmpty()) return@mapNotNull null
                        SearchGroup(
                            feature = feature,
                            results = results.take(MAX_RESULTS_PER_GROUP),
                            totalCount = results.size,
                        )
                    }
                    SearchUiState.Results(query = query, groups = groups)
                }
            }
        }

    private companion object {
        const val KEY_QUERY = "query"
    }
}
