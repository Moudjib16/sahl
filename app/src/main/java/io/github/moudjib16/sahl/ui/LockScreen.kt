package io.github.moudjib16.sahl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import io.github.moudjib16.sahl.R
import io.github.moudjib16.sahl.core.ui.EmptyState

/** Covers the app until the user unlocks; it also swallows touches meant for the content underneath. */
@Composable
internal fun LockScreen(onUnlock: () -> Unit, modifier: Modifier = Modifier) {
    LaunchedEffect(Unit) { onUnlock() }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {}
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        EmptyState(
            title = stringResource(R.string.lock_title),
            message = stringResource(R.string.lock_message),
            action = { Button(onClick = onUnlock) { Text(stringResource(R.string.lock_unlock)) } },
        )
    }
}
