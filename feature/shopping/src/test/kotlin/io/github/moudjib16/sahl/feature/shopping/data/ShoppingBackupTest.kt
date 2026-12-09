package io.github.moudjib16.sahl.feature.shopping.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
class ShoppingBackupTest {
    private val databases = mutableListOf<ShoppingDatabase>()
    private val now = Instant.parse("2026-12-09T08:00:00Z")

    private fun database() = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ShoppingDatabase::class.java)
        .addCallback(SeedDefaultList("Groceries"))
        .allowMainThreadQueries()
        .build()
        .also(databases::add)

    @After
    fun tearDown() = databases.forEach { it.close() }

    @Test
    fun exportedDataReplacesWhatWasThere() = runTest {
        val source = database()
        val dao = source.shoppingDao()
        val hardware = dao.insertList(ShoppingList(name = "Hardware", position = 1))
        dao.insertItem(ShoppingItem(listId = hardware, name = "Screws", quantity = "x20", isChecked = true, position = 0, createdAt = now))
        dao.insertItem(ShoppingItem(listId = dao.getLists().first().id, name = "Bread", position = 0, createdAt = now))
        val exported = ShoppingBackup(source).export()

        val target = database()
        target.shoppingDao().insertList(ShoppingList(name = "Old", position = 5))
        ShoppingBackup(target).prepareImport(exported)()

        assertEquals(dao.getLists(), target.shoppingDao().getLists())
        assertEquals(dao.getItems(), target.shoppingDao().getItems())
    }

    @Test
    fun anItemWhoseListIsMissingIsRejectedBeforeAnythingChanges() = runTest {
        val source = database()
        source.shoppingDao().insertItem(ShoppingItem(listId = source.shoppingDao().getLists().first().id, name = "Bread", position = 0, createdAt = now))
        val exported = ShoppingBackup(source).export().jsonObject
        val lists = exported.getValue("lists").jsonArray.map { JsonObject(it.jsonObject + ("id" to JsonPrimitive(99))) }
        val broken = JsonObject(exported + ("lists" to JsonArray(lists)))

        val target = database()
        val before = target.shoppingDao().getLists()
        assertThrows(IllegalArgumentException::class.java) { ShoppingBackup(target).prepareImport(broken) }
        assertEquals(before, target.shoppingDao().getLists())
    }
}
