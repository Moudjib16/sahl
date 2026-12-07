package io.github.moudjib16.sahl.feature.budget.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.moudjib16.sahl.core.ui.EmptyState
import io.github.moudjib16.sahl.feature.budget.R

@Composable
internal fun BudgetScreen() {
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.budget_title)) }) },
    ) { padding ->
        EmptyState(
            title = stringResource(R.string.budget_empty_title),
            message = stringResource(R.string.budget_empty_message),
            modifier = Modifier.padding(padding),
        )
    }
}
