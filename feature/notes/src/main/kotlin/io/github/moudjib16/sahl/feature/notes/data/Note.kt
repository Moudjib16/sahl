package io.github.moudjib16.sahl.feature.notes.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.moudjib16.sahl.core.featureapi.InstantAsMillis
import kotlinx.serialization.Serializable
import java.time.Instant

@Entity(tableName = "notes", indices = [Index("pinned", "updatedAt")])
@Serializable
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val pinned: Boolean = false,
    @Serializable(with = InstantAsMillis::class) val createdAt: Instant,
    /** Last change to the title or body; pinning does not count as an edit. */
    @Serializable(with = InstantAsMillis::class) val updatedAt: Instant,
)

/** The note as plain text for sharing: the title, a blank line, then the body. */
fun shareText(title: String, body: String): String = listOf(title.trim(), body.trim()).filter { it.isNotEmpty() }.joinToString("\n\n")
