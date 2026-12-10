package io.github.moudjib16.sahl.feature.shopping.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.moudjib16.sahl.core.featureapi.InstantAsMillis
import kotlinx.serialization.Serializable
import java.time.Instant

@Entity(
    tableName = "shopping_items",
    foreignKeys = [
        ForeignKey(entity = ShoppingList::class, parentColumns = ["id"], childColumns = ["listId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("listId")],
)
@Serializable
data class ShoppingItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val listId: Long,
    val name: String,
    /** Free text such as "2 kg" or "x3". */
    val quantity: String? = null,
    val isChecked: Boolean = false,
    /** Higher is newer; lists show the newest item first. */
    val position: Int,
    @Serializable(with = InstantAsMillis::class) val createdAt: Instant,
)

/** The list as a message: its name, then one line per item. Items already in the cart are left out by the caller. */
fun shareText(listName: String, items: List<ShoppingItem>): String =
    (listOf(listName.trim()) + items.map { item -> "• ${item.name}" + item.quantity?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty() })
        .joinToString("\n")
