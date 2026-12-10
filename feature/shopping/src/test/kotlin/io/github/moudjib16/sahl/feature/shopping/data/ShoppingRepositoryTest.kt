package io.github.moudjib16.sahl.feature.shopping.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class ShoppingRepositoryTest {
    private lateinit var database: ShoppingDatabase
    private lateinit var repository: ShoppingRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ShoppingDatabase::class.java)
            .addCallback(SeedDefaultList("Groceries"))
            .allowMainThreadQueries()
            .build()
        repository = ShoppingRepository(database.shoppingDao(), Clock.fixed(Instant.parse("2026-12-09T08:00:00Z"), ZoneOffset.UTC))
    }

    @After
    fun tearDown() = database.close()

    private suspend fun groceries() = repository.lists.first().single { it.name == "Groceries" }

    private suspend fun names(listId: Long) = repository.items(listId).first().map { it.name }

    @Test
    fun newItemsComeFirstAndTickedOnesGoLast() = runTest {
        val list = groceries().id
        repository.addItem(list, "Bread", "")
        repository.addItem(list, "Milk", "2 L")
        repository.addItem(list, "Eggs", "")
        repository.setChecked(repository.items(list).first().single { it.name == "Eggs" }, true)

        assertEquals(listOf("Milk", "Bread", "Eggs"), names(list))
        assertEquals("2 L", repository.items(list).first().single { it.name == "Milk" }.quantity)
    }

    @Test
    fun blankNamesAreIgnoredAndTextIsTrimmed() = runTest {
        val list = groceries().id
        repository.addItem(list, "  ", "3")
        repository.addItem(list, " Tea ", "  ")

        assertEquals(listOf("Tea"), names(list))
        assertEquals(null, repository.items(list).first().single().quantity)
    }

    @Test
    fun itemsLeftCountsUntickedItemsInEveryList() = runTest {
        val groceries = groceries().id
        val hardware = repository.addList("Hardware")
        repository.addItem(groceries, "Bread", "")
        repository.addItem(groceries, "Milk", "")
        repository.addItem(hardware, "Screws", "")
        repository.setChecked(repository.items(groceries).first().single { it.name == "Bread" }, true)

        assertEquals(listOf("Milk", "Screws"), repository.itemsLeft.first().map { it.name })
    }

    @Test
    fun clearingTickedItemsCanBeUndone() = runTest {
        val list = groceries().id
        repository.addItem(list, "Bread", "")
        repository.addItem(list, "Milk", "")
        repository.items(list).first().forEach { repository.setChecked(it, true) }
        val before = repository.items(list).first()

        val cleared = repository.clearChecked(list)
        assertEquals(emptyList<String>(), names(list))

        repository.restore(cleared)
        assertEquals(before, repository.items(list).first())
    }

    @Test
    fun deletingAListDeletesItsItems() = runTest {
        val hardware = repository.addList("Hardware")
        repository.addItem(hardware, "Screws", "")

        repository.deleteList(repository.lists.first().single { it.id == hardware })

        assertEquals(emptyList<ShoppingItem>(), database.shoppingDao().getItems())
    }

    @Test
    fun shareTextListsItemsWithTheirQuantities() {
        val now = Instant.EPOCH
        val items = listOf(
            ShoppingItem(listId = 1, name = "Milk", quantity = "2 L", position = 1, createdAt = now),
            ShoppingItem(listId = 1, name = "Bread", quantity = " ", position = 0, createdAt = now),
        )
        assertEquals("Groceries\n• Milk (2 L)\n• Bread", shareText(" Groceries ", items))
    }
}
