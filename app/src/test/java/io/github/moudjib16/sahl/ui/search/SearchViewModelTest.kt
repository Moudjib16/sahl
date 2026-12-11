package io.github.moudjib16.sahl.ui.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.Snapshot
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.featureapi.SearchResult
import io.github.moudjib16.sahl.core.featureapi.SearchSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun groupsResultsInUserFeatureOrderCapsEachGroupAndSkipsHiddenFeatures() = runTest(testDispatcher) {
        val prefs = UserPreferencesRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "prefs.preferences_pb") },
        )
        prefs.setFeatureOrder(listOf("notes", "shopping", "todo"))
        prefs.setFeatureHidden("shopping", hidden = true)

        val viewModel = createViewModel(prefs, SavedStateHandle())
        val collector = backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()
        assertEquals(SearchUiState.Prompt, viewModel.uiState.value)

        viewModel.updateQuery("a")
        // Compose applies snapshot writes through the Recomposer on a device; unit tests must ask
        // explicitly before snapshotFlow sees the new query.
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()

        val state = viewModel.uiState.value as SearchUiState.Results
        assertEquals("a", state.query)
        assertEquals(listOf("notes", "todo"), state.groups.map { it.feature.id })
        assertEquals(MAX_RESULTS_PER_GROUP, state.groups[0].results.size)
        assertEquals(8, state.groups[0].totalCount)
        assertEquals(1, state.groups[1].results.size)

        viewModel.updateQuery("   ")
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()
        assertEquals(SearchUiState.Prompt, viewModel.uiState.value)
        collector.cancel()
    }

    @Test
    fun querySurvivesRotationThroughSavedStateHandle() = runTest(testDispatcher) {
        val prefs = UserPreferencesRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "prefs.preferences_pb") },
        )
        val savedStateHandle = SavedStateHandle()
        val first = createViewModel(prefs, savedStateHandle)
        first.updateQuery("bread")

        val restored = createViewModel(prefs, savedStateHandle)
        assertEquals("bread", restored.query)
        val collector = backgroundScope.launch { restored.uiState.collect {} }
        advanceUntilIdle()

        val state = restored.uiState.value as SearchUiState.Results
        assertEquals("bread", state.query)
        assertTrue(state.groups.isNotEmpty())
        collector.cancel()
    }

    private fun TestScope.createViewModel(
        prefs: UserPreferencesRepository,
        savedStateHandle: SavedStateHandle,
    ): SearchViewModel {
        val features = setOf<AppFeature>(
            FakeFeature("todo", 0),
            FakeFeature("notes", 4),
            FakeFeature("shopping", 5),
        )
        val sources = setOf<SearchSource>(
            FakeSource("todo", listOf(SearchResult("Task 1", route = "todo/1"))),
            FakeSource("notes", (1..8).map { SearchResult("Note $it", route = "notes/$it") }),
            FakeSource("shopping", listOf(SearchResult("Item 1", route = "shopping/1"))),
        )
        return SearchViewModel(sources, features, prefs, savedStateHandle, debounceMillis = 50L)
    }

    private class FakeFeature(override val id: String, override val order: Int) : AppFeature {
        override val title get() = 0
        override val icon get() = error("unused")
        override val startRoute: Any get() = id
        override fun NavGraphBuilder.registerGraph(navController: NavController) = Unit

        @Composable
        override fun DashboardCard(onOpen: () -> Unit, onNavigate: (route: Any) -> Unit) = Unit
    }

    private class FakeSource(
        override val featureId: String,
        private val items: List<SearchResult>,
    ) : SearchSource {
        override fun search(query: String): Flow<List<SearchResult>> = flowOf(items)
    }
}
