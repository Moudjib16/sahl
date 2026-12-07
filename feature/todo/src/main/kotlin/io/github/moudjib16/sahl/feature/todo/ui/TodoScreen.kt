package io.github.moudjib16.sahl.feature.todo.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.moudjib16.sahl.core.ui.EmptyState
import io.github.moudjib16.sahl.feature.todo.R

@Composable
internal fun TodoScreen() {
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.todo_title)) }) },
    ) { padding ->
        EmptyState(
            title = stringResource(R.string.todo_empty_title),
            message = stringResource(R.string.todo_empty_message),
            modifier = Modifier.padding(padding),
        )
    }
}
