package io.github.moudjib16.sahl.core.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.res.stringResource

/**
 * Provided by the app shell when viewing an unpinned feature's root screen so the user can return
 * to Home from the top bar without using the system back button.
 */
val LocalBackToHome = compositionLocalOf<(() -> Unit)?> { null }

@Composable
fun BackToHomeButton() {
    val onBackToHome = LocalBackToHome.current ?: return
    IconButton(onClick = onBackToHome) {
        Icon(SahlIcons.ArrowBack, contentDescription = stringResource(R.string.back_to_home))
    }
}
