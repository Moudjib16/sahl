package io.github.moudjib16.sahl.feature.habits.ui

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.feature.habits.data.EVERY_DAY
import io.github.moudjib16.sahl.feature.habits.data.HabitsDatabase
import io.github.moudjib16.sahl.feature.habits.data.HabitsRepository
import io.github.moudjib16.sahl.feature.habits.data.bit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class HabitsViewModelTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scheduler = TestCoroutineScheduler()
    private lateinit var database: HabitsDatabase
    private lateinit var repository: HabitsRepository

    // Wednesday 9 December 2026, 10:00 in Algiers, moving with virtual time.
    private val start = Instant.parse("2026-12-09T09:00:00Z")
    private val clock = object : Clock() {
        override fun getZone(): ZoneId = ZoneId.of("Africa/Algiers")
        override fun withZone(zone: ZoneId) = throw UnsupportedOperationException()
        override fun instant(): Instant = start.plusMillis(scheduler.currentTime)
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), HabitsDatabase::class.java)
            .setQueryCoroutineContext(StandardTestDispatcher(scheduler))
            .allowMainThreadQueries()
            .build()
        repository = HabitsRepository(database.habitDao(), clock)
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private fun TestScope.habits() = HabitsViewModel(
        repository,
        UserPreferencesRepository(PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "prefs.preferences_pb") }),
    ).also { viewModel ->
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
    }

    @Test
    fun habitsAreSplitByTodayAndTickingTodayStartsAStreak() = runTest {
        val viewModel = habits()
        viewModel.add("Read", 0, EVERY_DAY)
        viewModel.add("Swim", 0, DayOfWeek.SATURDAY.bit())
        viewModel.add("Old", 0, EVERY_DAY)
        runCurrent()
        viewModel.setArchived(viewModel.uiState.value.scheduled.single { it.habit.name == "Old" }.habit, true)
        runCurrent()

        val before = viewModel.uiState.value
        assertEquals(listOf("Read"), before.scheduled.map { it.habit.name })
        assertEquals(listOf("Swim"), before.notToday.map { it.habit.name })
        assertEquals(listOf("Old"), before.archived.map { it.habit.name })

        viewModel.toggleToday(before.scheduled.single().habit)
        runCurrent()

        val read = viewModel.uiState.value.scheduled.single()
        assertEquals(true to 1, read.doneToday to read.streak)
    }
}
