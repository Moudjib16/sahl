package io.github.moudjib16.sahl.feature.counter.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import io.github.moudjib16.sahl.core.featureapi.InstantAsMillis
import kotlinx.serialization.Serializable
import java.time.Instant

@Entity(tableName = "counters")
@Serializable
data class Counter(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Never below zero: laps, dhikr and stock do not go negative. */
    val count: Long = 0,
    val step: Int = 1,
    val target: Int? = null,
    /** ARGB color. */
    val color: Int,
    val position: Int,
    /** Last time the count changed; the Home card shows the counter used most recently. */
    @Serializable(with = InstantAsMillis::class) val updatedAt: Instant,
) {
    /** Whether the last added step is the one that took the count to its target. */
    fun stepReachedTarget(): Boolean = target != null && count >= target && count - step < target
}
