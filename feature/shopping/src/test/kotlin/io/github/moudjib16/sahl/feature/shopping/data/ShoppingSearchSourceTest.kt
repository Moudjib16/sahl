package io.github.moudjib16.sahl.feature.shopping.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.moudjib16.sahl.feature.shopping.ShoppingRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class ShoppingSearchSourceTest {
    private lateinit var database: ShoppingDatabase
    private lateinit var repository: ShoppingRepository
    private lateinit var source: ShoppingSearchSource

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ShoppingDatabase::class.java)
            .addCallback(SeedDefaultList("Groceries"))
            .allowMainThreadQueries()
            .build()
        repository = ShoppingRepository(database.shoppingDao(), Clock.fixed(Instant.parse("2026-12-10T09:00:00Z"), ZoneOffset.UTC))
        source = ShoppingSearchSource(repository, inCartLabel = { "In the cart" })
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun searchesAcrossAllListsAndOpensTheItemsList() = runTest {
        val groceriesId = repository.lists.first().first().id
        val hardwareId = repository.addList("Hardware")

        repository.addItem(groceriesId, "Milk", "2 L")
        repository.addItem(hardwareId, "Almond milk paint", "")
        val checkedItem = repository.items(hardwareId).first().single()
        repository.setChecked(checkedItem, true)

        val results = source.search("milk").first()
        assertEquals(2, results.size)
        assertEquals("Milk (2 L)", results[0].title)
        assertEquals("Groceries", results[0].detail)
        assertEquals(ShoppingRoute(listId = groceriesId), results[0].route)

        assertEquals("Almond milk paint", results[1].title)
        assertEquals("Hardware · In the cart", results[1].detail)
        assertEquals(ShoppingRoute(listId = hardwareId), results[1].route)

        assertTrue(source.search("bread").first().isEmpty())
    }
}
