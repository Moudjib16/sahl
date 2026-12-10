package io.github.moudjib16.sahl.release

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Duration
import java.time.Instant

private const val RELEASES_URL = "https://github.com/Moudjib16/sahl/releases"
private const val LATEST_RELEASE_API = "https://api.github.com/repos/Moudjib16/sahl/releases/latest"
private const val TIMEOUT_MILLIS = 10_000

/** A published release newer than the installed version. */
data class AvailableUpdate(val version: String, val url: String)

@Serializable
private data class LatestRelease(@SerialName("tag_name") val tagName: String)

private val json = Json { ignoreUnknownKeys = true }

/** A clock moved backwards also counts as due, so the check cannot stall until it catches up. */
internal fun isUpdateCheckDue(lastCheck: Instant?, now: Instant): Boolean =
    lastCheck == null || now < lastCheck || Duration.between(lastCheck, now) >= Duration.ofDays(1)

/** "v1.2.0" or "1.2.0" as numbers; anything else, such as a pre-release suffix, is not understood. */
internal fun parseVersion(text: String): List<Int>? {
    val parts = text.removePrefix("v").split('.').map { it.toIntOrNull() ?: return null }
    return parts.takeIf { it.all { part -> part >= 0 } }
}

private fun isNewer(candidate: List<Int>, than: List<Int>): Boolean {
    for (i in 0 until maxOf(candidate.size, than.size)) {
        val difference = candidate.getOrElse(i) { 0 } - than.getOrElse(i) { 0 }
        if (difference != 0) return difference > 0
    }
    return false
}

/** The update to offer, if [latestTag] is newer than both the installed version and the one last dismissed. */
internal fun availableUpdate(installed: String, latestTag: String, dismissed: String?): AvailableUpdate? {
    val latest = parseVersion(latestTag) ?: return null
    val current = parseVersion(installed) ?: return null
    if (!isNewer(latest, current)) return null
    if (dismissed != null && parseVersion(dismissed)?.let { isNewer(latest, it) } == false) return null
    // The tag parsed as plain numbers, so it is safe to put in the link.
    return AvailableUpdate(latestTag.removePrefix("v"), "$RELEASES_URL/tag/$latestTag")
}

/** The latest release's tag, or null without a network, on a GitHub error or an unexpected answer. */
internal suspend fun fetchLatestReleaseTag(): String? = withContext(Dispatchers.IO) {
    try {
        val connection = URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MILLIS
            connection.readTimeout = TIMEOUT_MILLIS
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
            json.decodeFromString<LatestRelease>(connection.inputStream.bufferedReader().use { it.readText() }).tagName
        } finally {
            connection.disconnect()
        }
    } catch (e: IOException) {
        null
    } catch (e: IllegalArgumentException) {
        // SerializationException is an IllegalArgumentException.
        null
    }
}
