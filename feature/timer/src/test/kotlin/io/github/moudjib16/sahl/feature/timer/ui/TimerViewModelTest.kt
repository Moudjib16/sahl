package io.github.moudjib16.sahl.feature.timer.ui

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.feature.timer.data.FakeNotifier
import io.github.moudjib16.sahl.feature.timer.data.FakeScheduler
import io.github.moudjib16.sahl.feature.timer.data.PhaseKind
import io.github.moudjib16.sahl.feature.timer.data.TestClock
import io.github.moudjib16.sahl.feature.timer.data.TimerDatabase
import io.github.moudjib16.sahl.feature.timer.data.TimerRepository
import io.github.moudjib16.sahl.feature.timer.data.TimerSettings
import io.github.moudjib16.sahl.feature.timer.data.TimerStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class TimerViewModelTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scheduler = TestCoroutineScheduler()
    private val clock = TestClock(Instant.parse("2026-12-09T08:00:00Z"))
    private val notifier = FakeNotifier()
    private lateinit var database: TimerDatabase
    private lateinit var repository: TimerRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), TimerDatabase::class.java)
            .setQueryCoroutineContext(StandardTestDispatcher(scheduler))
            .allowMainThreadQueries()
            .build()
        repository = TimerRepository(database.timerDao(), clock, FakeScheduler(), notifier)
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    /** A view model whose state is being watched, as the screen would. */
    private fun TestScope.timer() = TimerViewModel(
        repository,
        UserPreferencesRepository(PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "prefs.preferences_pb") }),
        clock,
        SavedStateHandle(),
    ).also { viewModel ->
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
    }

    @Test
    fun theStateFollowsTheStoredTimerAndTheClock() = runTest {
        val viewModel = timer()
        assertNull(viewModel.uiState.value.timer)
        assertEquals(PhaseKind.FOCUS, viewModel.uiState.value.nextKind)

        viewModel.updateLabel("Chemistry")
        viewModel.start()
        runCurrent()
        assertEquals(1500, viewModel.uiState.value.remainingSeconds)
        assertEquals("Chemistry", viewModel.uiState.value.timer!!.label)
        assertEquals(0f, viewModel.uiState.value.progress, 0f)

        clock.now = clock.now.plusSeconds(750)
        advanceTimeBy(1000)
        runCurrent()
        assertEquals(750, viewModel.uiState.value.remainingSeconds)
        assertEquals(0.5f, viewModel.uiState.value.progress, 0.001f)
    }

    @Test
    fun savingSettingsStoresTheLengthsAndKeepScreenOn() = runTest {
        val viewModel = timer()
        assertFalse(viewModel.uiState.value.keepScreenOn)

        viewModel.saveSettings(TimerSettings(focusMinutes = 50), keepScreenOn = true)
        runCurrent()

        assertEquals(50, viewModel.uiState.value.settings.focusMinutes)
        assertTrue(viewModel.uiState.value.keepScreenOn)
    }

    @Test
    fun aPhaseThatRunsOutWhileTheScreenIsOpenEndsAndOffersTheBreak() = runTest {
        val viewModel = timer()
        viewModel.start()
        runCurrent()

        clock.now = clock.now.plusSeconds(1500)
        advanceTimeBy(1000)
        runCurrent()

        assertEquals(TimerStatus.DONE, viewModel.uiState.value.timer!!.status)
        assertEquals(PhaseKind.SHORT_BREAK, viewModel.uiState.value.nextKind)
        assertEquals(1, notifier.rings)
        assertEquals(1500, viewModel.uiState.value.stats.weekSeconds)
    }
}
