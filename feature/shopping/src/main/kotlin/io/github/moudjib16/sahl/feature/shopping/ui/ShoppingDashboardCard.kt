package io.github.moudjib16.sahl.feature.shopping.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.moudjib16.sahl.core.ui.SummaryCard
import io.github.moudjib16.sahl.feature.shopping.R
import io.github.moudjib16.sahl.feature.shopping.data.ShoppingItem
import io.github.moudjib16.sahl.feature.shopping.data.ShoppingRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

private const val CardNames = 3

@HiltViewModel
class ShoppingDashboardViewModel @Inject constructor(repository: ShoppingRepository) : ViewModel() {
    val itemsLeft: StateFlow<List<ShoppingItem>?> =
        repository.itemsLeft.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
internal fun ShoppingDashboardCard(onOpen: () -> Unit, viewModel: ShoppingDashboardViewModel = hiltViewModel()) {
    val itemsLeft by viewModel.itemsLeft.collectAsStateWithLifecycle()
    SummaryCard(title = stringResource(R.string.shopping_title), onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        val items = itemsLeft ?: return@SummaryCard
        if (items.isEmpty()) {
            Text(stringResource(R.string.shopping_empty_title), style = MaterialTheme.typography.headlineSmall)
            return@SummaryCard
        }
        Text(pluralStringResource(R.plurals.shopping_to_buy, items.size, items.size), style = MaterialTheme.typography.headlineSmall)
        val names = items.take(CardNames).joinToString(", ") { it.name }
        Text(
            text = if (items.size > CardNames) stringResource(R.string.shopping_names_and_more, names, items.size - CardNames) else names,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
