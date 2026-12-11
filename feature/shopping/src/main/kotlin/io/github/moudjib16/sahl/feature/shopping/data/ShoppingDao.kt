package io.github.moudjib16.sahl.feature.shopping.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class ShoppingSearchRow(
    val listId: Long,
    val listName: String,
    val itemName: String,
    val quantity: String?,
    val isChecked: Boolean,
)

// An abstract class rather than an interface so clearing ticked items can be one @Transaction.
@Dao
abstract class ShoppingDao {
    @Query("SELECT * FROM shopping_lists ORDER BY position, id")
    abstract fun observeLists(): Flow<List<ShoppingList>>

    @Query("SELECT * FROM shopping_lists")
    abstract suspend fun getLists(): List<ShoppingList>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM shopping_lists")
    abstract suspend fun nextListPosition(): Int

    @Insert
    abstract suspend fun insertList(list: ShoppingList): Long

    @Insert
    abstract suspend fun insertLists(lists: List<ShoppingList>)

    @Update
    abstract suspend fun updateList(list: ShoppingList)

    @Delete
    abstract suspend fun deleteList(list: ShoppingList)

    /** Newest first, ticked items after the rest. */
    @Query("SELECT * FROM shopping_items WHERE listId = :listId ORDER BY isChecked, position DESC")
    abstract fun observeItems(listId: Long): Flow<List<ShoppingItem>>

    /** Items still to buy across all lists, in list order, newest first within a list. */
    @Query(
        """
        SELECT i.* FROM shopping_items i JOIN shopping_lists l ON l.id = i.listId
        WHERE i.isChecked = 0
        ORDER BY l.position, l.id, i.position DESC
        """,
    )
    abstract fun observeItemsLeft(): Flow<List<ShoppingItem>>

    @Query(
        """
        SELECT i.listId AS listId, l.name AS listName, i.name AS itemName, i.quantity AS quantity, i.isChecked AS isChecked
        FROM shopping_items i
        JOIN shopping_lists l ON l.id = i.listId
        WHERE i.name LIKE '%' || :escapedQuery || '%' ESCAPE '\'
        ORDER BY i.isChecked, l.position, l.id, i.position DESC
        """,
    )
    abstract fun searchItems(escapedQuery: String): Flow<List<ShoppingSearchRow>>

    @Query("SELECT * FROM shopping_items")
    abstract suspend fun getItems(): List<ShoppingItem>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM shopping_items WHERE listId = :listId")
    abstract suspend fun nextItemPosition(listId: Long): Int

    @Insert
    abstract suspend fun insertItem(item: ShoppingItem): Long

    @Insert
    abstract suspend fun insertItems(items: List<ShoppingItem>)

    @Update
    abstract suspend fun updateItem(item: ShoppingItem)

    @Query("UPDATE shopping_items SET isChecked = :checked WHERE id = :id")
    abstract suspend fun setChecked(id: Long, checked: Boolean)

    @Delete
    abstract suspend fun deleteItem(item: ShoppingItem)

    @Query("SELECT * FROM shopping_items WHERE listId = :listId AND isChecked = 1")
    abstract suspend fun checkedItems(listId: Long): List<ShoppingItem>

    @Query("DELETE FROM shopping_items WHERE listId = :listId AND isChecked = 1")
    abstract suspend fun deleteCheckedItems(listId: Long)

    /** Removes the list's ticked items and returns them, for undo. */
    @Transaction
    open suspend fun clearChecked(listId: Long): List<ShoppingItem> = checkedItems(listId).also { deleteCheckedItems(listId) }

    @Query("DELETE FROM shopping_items")
    abstract suspend fun deleteAllItems()

    @Query("DELETE FROM shopping_lists")
    abstract suspend fun deleteAllLists()
}
