package io.github.moudjib16.sahl.feature.todo.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.moudjib16.sahl.core.featureapi.InstantAsMillis
import kotlinx.serialization.Serializable
import java.time.Instant

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskList::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("listId"), Index("isDone", "dueAt")],
)
@Serializable
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val listId: Long,
    val title: String,
    val notes: String? = null,
    @Serializable(with = InstantAsMillis::class) val dueAt: Instant? = null,
    val priority: Priority = Priority.NONE,
    val isDone: Boolean = false,
    @Serializable(with = InstantAsMillis::class) val completedAt: Instant? = null,
    @Serializable(with = InstantAsMillis::class) val reminderAt: Instant? = null,
    @Serializable(with = InstantAsMillis::class) val createdAt: Instant,
    @ColumnInfo(defaultValue = "NONE") val repeat: Repeat = Repeat.NONE,
)
