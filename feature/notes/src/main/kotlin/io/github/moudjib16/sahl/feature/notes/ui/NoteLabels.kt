package io.github.moudjib16.sahl.feature.notes.ui

import android.content.Intent
import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.moudjib16.sahl.feature.notes.R
import io.github.moudjib16.sahl.feature.notes.data.Note
import io.github.moudjib16.sahl.feature.notes.data.shareText

/** The note's title, or its first line when it has none. */
@Composable
internal fun Note.heading(): String =
    title.trim().ifEmpty { body.trim().lineSequence().firstOrNull().orEmpty() }.ifEmpty { stringResource(R.string.notes_untitled) }

/** The body under [heading], without the line already used as the heading. */
internal fun Note.preview(): String {
    val text = body.trim()
    return if (title.isBlank()) text.substringAfter('\n', "").trim() else text
}

/** "5 min. ago", "Yesterday" or a date, in the user's language. */
internal fun Note.editedText(): String = DateUtils.getRelativeTimeSpanString(
    updatedAt.toEpochMilli(),
    System.currentTimeMillis(),
    DateUtils.MINUTE_IN_MILLIS,
    DateUtils.FORMAT_ABBREV_RELATIVE,
).toString()

/** Opens the system share sheet with the note as plain text. */
@Composable
internal fun rememberShareNote(): (title: String, body: String) -> Unit {
    val context = LocalContext.current
    return { title, body ->
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText(title, body))
        context.startActivity(Intent.createChooser(send, null))
    }
}
