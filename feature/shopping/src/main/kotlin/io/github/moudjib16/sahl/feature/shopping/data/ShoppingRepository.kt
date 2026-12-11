package io.github.moudjib16.sahl.feature.shopping.data

import io.github.moudjib16.sahl.core.common.escapeLikeQuery
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShoppingRepository @Inject constructor(
    private val dao: ShoppingDao,
    private val clock: Clock,
) {
    val lists: Flow<List<ShoppingList>> = dao.observeLists()

    val itemsLeft: Flow<List<ShoppingItem>> = dao.observeItemsLeft()

    fun items(listId: Long): Flow<List<ShoppingItem>> = dao.observeItems(listId)

    fun search(query: String): Flow<List<ShoppingSearchRow>> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return flowOf(emptyList())
        return dao.searchItems(escapeLikeQuery(trimmed))
    }

    suspend fun addList(name: String): Long = dao.insertList(ShoppingList(name = name.trim(), position = dao.nextListPosition()))

    suspend fun renameList(list: ShoppingList, name: String) = dao.updateList(list.copy(name = name.trim()))

    /** Deleting a list deletes its items with it. */
    suspend fun deleteList(list: ShoppingList) = dao.deleteList(list)

    /** Adds an item at the top of the list; a blank name adds nothing and a blank quantity is dropped. */
    suspend fun addItem(listId: Long, name: String, quantity: String) {
        if (name.isBlank()) return
        dao.insertItem(
            ShoppingItem(
                listId = listId,
                name = name.trim(),
                quantity = quantity.trim().ifEmpty { null },
                position = dao.nextItemPosition(listId),
                createdAt = clock.instant(),
            ),
        )
    }

    suspend fun updateItem(item: ShoppingItem, name: String, quantity: String) {
        if (name.isBlank()) return
        dao.updateItem(item.copy(name = name.trim(), quantity = quantity.trim().ifEmpty { null }))
    }

    suspend fun setChecked(item: ShoppingItem, checked: Boolean) = dao.setChecked(item.id, checked)

    suspend fun deleteItem(item: ShoppingItem) = dao.deleteItem(item)

    /** Removes the list's ticked items and returns them, so they can be put back. */
    suspend fun clearChecked(listId: Long): List<ShoppingItem> = dao.clearChecked(listId)

    /** Puts deleted items back with their ids and places, for undo. */
    suspend fun restore(items: List<ShoppingItem>) = dao.insertItems(items)
}
