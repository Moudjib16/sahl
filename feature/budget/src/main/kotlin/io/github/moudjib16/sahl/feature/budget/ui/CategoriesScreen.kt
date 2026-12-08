package io.github.moudjib16.sahl.feature.budget.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.SwatchColors
import io.github.moudjib16.sahl.core.ui.SwatchPicker
import io.github.moudjib16.sahl.feature.budget.R
import io.github.moudjib16.sahl.feature.budget.data.Category
import io.github.moudjib16.sahl.feature.budget.data.TransactionType

@Composable
internal fun CategoriesScreen(onBack: () -> Unit, viewModel: CategoriesViewModel = hiltViewModel()) {
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    CategoriesContent(categories = categories, onBack = onBack, onSave = viewModel::save)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CategoriesContent(categories: List<Category>?, onBack: () -> Unit, onSave: (Category) -> Unit) {
    // An id rather than the category, so the open dialog survives rotation; 0 means a new category.
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(SahlIcons.ArrowBack, contentDescription = stringResource(R.string.budget_back))
                    }
                },
                title = { Text(stringResource(R.string.budget_categories)) },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { editingId = 0L }) {
                Icon(SahlIcons.Add, contentDescription = stringResource(R.string.budget_new_category))
            }
        },
    ) { padding ->
        if (categories == null) return@Scaffold
        val active = categories.filter { !it.archived }
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = padding) {
            section(R.string.budget_expenses, active.filter { it.type == TransactionType.EXPENSE }) { editingId = it }
            section(R.string.budget_income, active.filter { it.type == TransactionType.INCOME }) { editingId = it }
            section(R.string.budget_archived, categories.filter { it.archived }, dimmed = true) { editingId = it }
        }

        val editing = categories.firstOrNull { it.id == editingId }
        if (editingId == 0L || editing != null) {
            val lastOfItsType = editing != null && active.count { it.type == editing.type } == 1
            CategoryDialog(
                initial = editing,
                canArchive = editing != null && (editing.archived || !lastOfItsType),
                onDismiss = { editingId = null },
                onSave = { onSave(it); editingId = null },
            )
        }
    }
}

private fun LazyListScope.section(@StringRes title: Int, categories: List<Category>, dimmed: Boolean = false, onOpen: (Long) -> Unit) {
    if (categories.isEmpty()) return
    item(key = "header-$title") {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .animateItem()
                .padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
        )
    }
    items(categories, key = { it.id }) { category ->
        ListItem(
            modifier = Modifier
                .animateItem()
                .clickable { onOpen(category.id) }
                .then(if (dimmed) Modifier.alpha(0.6f) else Modifier),
            leadingContent = { CategoryBadge(category.icon, Color(category.color)) },
            headlineContent = { Text(category.name) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryDialog(initial: Category?, canArchive: Boolean, onDismiss: () -> Unit, onSave: (Category) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    var type by rememberSaveable { mutableStateOf(initial?.type ?: TransactionType.EXPENSE) }
    var icon by rememberSaveable { mutableStateOf(initial?.icon ?: "other") }
    var color by rememberSaveable { mutableIntStateOf(initial?.color ?: SwatchColors.first()) }
    val save = { archived: Boolean ->
        val base = initial ?: Category(name = "", type = type, icon = icon, color = color)
        onSave(base.copy(name = name, type = type, icon = icon, color = color, archived = archived))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.budget_new_category else R.string.budget_edit_category)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.budget_category_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
                // Past transactions carry their category's direction, so it is fixed once created.
                if (initial == null) {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf(TransactionType.EXPENSE to R.string.budget_expense, TransactionType.INCOME to R.string.budget_income)
                            .forEachIndexed { index, (option, label) ->
                                SegmentedButton(
                                    selected = type == option,
                                    onClick = { type = option },
                                    shape = SegmentedButtonDefaults.itemShape(index, 2),
                                    label = { Text(stringResource(label)) },
                                )
                            }
                    }
                }
                IconPicker(selected = icon, color = Color(color), onSelect = { icon = it })
                SwatchPicker(selected = color, onSelect = { color = it })
                if (canArchive && initial != null) {
                    TextButton(onClick = { save(!initial.archived) }, contentPadding = PaddingValues(0.dp)) {
                        Text(stringResource(if (initial.archived) R.string.budget_unarchive else R.string.budget_archive))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { save(initial?.archived ?: false) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.budget_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.budget_cancel)) } },
    )
}

/** The category icons as tiles; the chosen one is shown on the category's color. */
@Composable
private fun IconPicker(selected: String, color: Color, onSelect: (String) -> Unit) {
    FlowRow {
        CategoryIcons.forEach { (key, vector) ->
            val description = stringResource(CategoryIconNames.getValue(key))
            val isSelected = key == selected
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(key) })
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    CategoryBadge(key, color)
                } else {
                    Icon(vector, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private val CategoryIconNames = mapOf(
    "food" to R.string.budget_icon_food,
    "transport" to R.string.budget_icon_transport,
    "bills" to R.string.budget_icon_bills,
    "home" to R.string.budget_icon_home,
    "health" to R.string.budget_icon_health,
    "shopping" to R.string.budget_icon_shopping,
    "education" to R.string.budget_icon_education,
    "leisure" to R.string.budget_icon_leisure,
    "salary" to R.string.budget_icon_salary,
    "gift" to R.string.budget_icon_gift,
    "coffee" to R.string.budget_icon_coffee,
    "travel" to R.string.budget_icon_travel,
    "pets" to R.string.budget_icon_pets,
    "savings" to R.string.budget_icon_savings,
    "phone" to R.string.budget_icon_phone,
    "other" to R.string.budget_icon_other,
)

@Preview
@Composable
private fun CategoriesContentPreview() {
    SahlTheme {
        CategoriesContent(
            categories = listOf(
                Category(id = 1, name = "Food", type = TransactionType.EXPENSE, icon = "food", color = SwatchColors[1]),
                Category(id = 2, name = "Transport", type = TransactionType.EXPENSE, icon = "transport", color = SwatchColors[6]),
                Category(id = 3, name = "Salary", type = TransactionType.INCOME, icon = "salary", color = SwatchColors[0]),
                Category(id = 4, name = "Old hobby", type = TransactionType.EXPENSE, icon = "leisure", color = SwatchColors[5], archived = true),
            ),
            onBack = {},
            onSave = {},
        )
    }
}
