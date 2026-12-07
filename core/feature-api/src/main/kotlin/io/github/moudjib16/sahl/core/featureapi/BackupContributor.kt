package io.github.moudjib16.sahl.core.featureapi

import kotlinx.serialization.json.JsonElement

interface BackupContributor {
    val featureId: String

    suspend fun export(): JsonElement

    /** Replaces all of this feature's data with [data]. */
    suspend fun import(data: JsonElement)
}
