package io.github.moudjib16.sahl.feature.debts.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.feature.debts.DebtDetailRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class DebtsSearchSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var database: DebtsDatabase
    private lateinit var repository: DebtsRepository
    private val today = LocalDate.of(2026, 12, 10)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), DebtsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = DebtsRepository(database.debtsDao(), Clock.fixed(Instant.parse("2026-12-10T09:00:00Z"), ZoneOffset.UTC))
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun matchesPersonAndNoteWithOpenDebtsFirst() = runTest {
        val preferences = UserPreferencesRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "prefs.preferences_pb") },
        )
        val source = DebtsSearchSource(
            repository = repository,
            preferences = preferences,
            owedToMeLabel = { "Owed to me" },
            iOweLabel = { "I owe" },
            paidOffLabel = { "Paid off" },
        )

        val settledId = repository.add("Karim", DebtDirection.I_OWE, 50_000, today, null, "Taxi")
        repository.addRepayment(settledId, 50_000, today, "")
        val openId = repository.add("Amine", DebtDirection.OWED_TO_ME, 150_000, today, null, "Shared taxi fare")

        val byNote = source.search("TAXI").first()
        assertEquals(2, byNote.size)
        assertEquals("Amine", byNote[0].title)
        assertTrue(byNote[0].detail!!.contains("Owed to me"))
        assertTrue(byNote[0].detail!!.contains("Shared taxi fare"))
        assertEquals(DebtDetailRoute(openId), byNote[0].route)

        assertEquals("Karim", byNote[1].title)
        assertEquals("Paid off · Taxi", byNote[1].detail)
        assertEquals(DebtDetailRoute(settledId), byNote[1].route)

        assertEquals(listOf("Karim"), source.search("karim").first().map { it.title })
        assertTrue(source.search("nobody").first().isEmpty())
    }
}
