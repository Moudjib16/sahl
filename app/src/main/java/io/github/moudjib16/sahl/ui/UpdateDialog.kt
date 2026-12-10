package io.github.moudjib16.sahl.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import io.github.moudjib16.sahl.R
import io.github.moudjib16.sahl.release.AvailableUpdate

/** Both buttons and dismissing count as an answer, so the same version is not offered again. */
@Composable
internal fun UpdateDialog(update: AvailableUpdate, onDone: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(stringResource(R.string.update_title, update.version)) },
        text = { Text(stringResource(R.string.update_message)) },
        confirmButton = {
            TextButton(
                onClick = {
                    // A phone without a browser throws here; closing the dialog beats crashing.
                    runCatching { uriHandler.openUri(update.url) }
                    onDone()
                },
            ) { Text(stringResource(R.string.update_open)) }
        },
        dismissButton = { TextButton(onClick = onDone) { Text(stringResource(R.string.update_later)) } },
    )
}
