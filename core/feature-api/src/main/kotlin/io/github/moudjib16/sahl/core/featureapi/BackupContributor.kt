package io.github.moudjib16.sahl.core.featureapi

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

interface BackupContributor {
    val featureId: String

    suspend fun export(): JsonElement

    /**
     * Reads [data] without touching stored data, throwing if it cannot be read. The returned action
     * then replaces all of this feature's data with it. Restore prepares every feature first, so an
     * unreadable part of a backup changes nothing.
     */
    fun prepareImport(data: JsonElement): suspend () -> Unit
}

/** The JSON settings every backup is written and read with; unknown keys from newer versions are skipped. */
val BackupJson = Json {
    ignoreUnknownKeys = true
    // Every field is written, so a default changing in a later version never alters an old backup.
    encodeDefaults = true
    prettyPrint = true
}
