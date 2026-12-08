package io.github.moudjib16.sahl.feature.todo.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "task_lists")
@Serializable
data class TaskList(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** ARGB color of the list's marker. */
    val color: Int,
    val icon: String,
    val position: Int,
)
