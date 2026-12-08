package io.github.moudjib16.sahl.backup

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.moudjib16.sahl.core.featureapi.BackupContributor
import io.github.moudjib16.sahl.core.featureapi.BackupJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.FileNotFoundException
import java.time.Clock
import java.time.Instant
import java.time.format.DateTimeParseException
import javax.inject.Inject

/** Why a file could not be restored, so the screen can say something useful. */
class BackupFileException(val reason: Reason, cause: Throwable? = null) : Exception(reason.name, cause) {
    enum class Reason { NOT_A_BACKUP, NEWER_VERSION }
}

/** A backup that has been read and checked in full; [run] replaces the app's data with it. */
class PreparedRestore(val exportedAt: Instant, private val actions: List<suspend () -> Unit>) {
    suspend fun run() = actions.forEach { it() }
}

class BackupRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val contributors: Set<@JvmSuppressWildcards BackupContributor>,
    private val clock: Clock,
) {
    suspend fun exportTo(uri: Uri) = withContext(Dispatchers.IO) {
        val text = export()
        val output = context.contentResolver.openOutputStream(uri, "wt") ?: throw FileNotFoundException(uri.toString())
        output.bufferedWriter().use { it.write(text) }
    }

    suspend fun prepareFrom(uri: Uri): PreparedRestore = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri) ?: throw FileNotFoundException(uri.toString())
        prepare(input.bufferedReader().use { it.readText() })
    }

    internal suspend fun export(): String = BackupJson.encodeToString(
        JsonObject.serializer(),
        JsonObject(
            mapOf(
                "version" to JsonPrimitive(VERSION),
                "exportedAt" to JsonPrimitive(clock.instant().toString()),
                "features" to JsonObject(contributors.associate { it.featureId to it.export() }),
            ),
        ),
    )

    /** Reads every feature's part before returning; nothing is replaced until [PreparedRestore.run]. */
    internal fun prepare(text: String): PreparedRestore {
        try {
            val root = BackupJson.parseToJsonElement(text).jsonObject
            val version = root["version"]?.jsonPrimitive?.intOrNull ?: throw BackupFileException(BackupFileException.Reason.NOT_A_BACKUP)
            if (version > VERSION) throw BackupFileException(BackupFileException.Reason.NEWER_VERSION)
            val exportedAt = Instant.parse(root.getValue("exportedAt").jsonPrimitive.content)
            val features = root.getValue("features").jsonObject
            // A feature missing from the file keeps its current data; one this app lacks is skipped.
            val actions = contributors.mapNotNull { contributor -> features[contributor.featureId]?.let(contributor::prepareImport) }
            if (actions.isEmpty()) throw BackupFileException(BackupFileException.Reason.NOT_A_BACKUP)
            return PreparedRestore(exportedAt, actions)
        } catch (e: BackupFileException) {
            throw e
        } catch (e: IllegalArgumentException) {
            // Covers malformed JSON, missing or mistyped fields and the features' own checks.
            throw BackupFileException(BackupFileException.Reason.NOT_A_BACKUP, e)
        } catch (e: NoSuchElementException) {
            throw BackupFileException(BackupFileException.Reason.NOT_A_BACKUP, e)
        } catch (e: DateTimeParseException) {
            throw BackupFileException(BackupFileException.Reason.NOT_A_BACKUP, e)
        }
    }

    private companion object {
        const val VERSION = 1
    }
}
