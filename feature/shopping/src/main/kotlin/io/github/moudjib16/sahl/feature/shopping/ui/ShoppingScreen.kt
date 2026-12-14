package io.github.moudjib16.sahl.feature.shopping.ui

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.core.ui.BackToHomeButton
import io.github.moudjib16.sahl.core.ui.ConfirmDialog
import io.github.moudjib16.sahl.core.ui.EmptyState
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.StarCheckbox
import io.github.moudjib16.sahl.core.ui.SwipeDismissThresholdHaptics
import io.github.moudjib16.sahl.core.ui.animateChevron
import io.github.moudjib16.sahl.core.ui.rememberSahlHaptics
import io.github.moudjib16.sahl.core.ui.segmentTick
import io.github.moudjib16.sahl.feature.shopping.R
import io.github.moudjib16.sahl.feature.shopping.data.ShoppingItem
import io.github.moudjib16.sahl.feature.shopping.data.ShoppingList
import io.github.moudjib16.sahl.feature.shopping.data.shareText
import java.time.Instant
import kotlinx.coroutines.launch

@Composable
internal fun ShoppingScreen(onNavigate: (Any) -> Unit, viewModel: ShoppingViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val undoLabel = stringResource(R.string.shopping_undo)
    val logExpenseLabel = stringResource(R.string.shopping_log_expense)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val (message, actionLabel) = when (event) {
                is ShoppingEvent.Checked -> context.getString(R.string.shopping_item_checked, event.item.name) to logExpenseLabel
                is ShoppingEvent.Deleted -> context.getString(R.string.shopping_item_deleted) to undoLabel
                is ShoppingEvent.Cleared -> context.resources.getQuantityString(R.plurals.shopping_items_cleared, event.items.size, event.items.size) to undoLabel
            }
            snackbarHostState.currentSnackbarData?.dismiss()
            launch {
                if (snackbarHostState.showSnackbar(message, actionLabel, withDismissAction = true, duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                    when (event) {
                        is ShoppingEvent.Checked -> onNavigate(event.budgetRoute)
                        is ShoppingEvent.Deleted, is ShoppingEvent.Cleared -> viewModel.undo(event)
                    }
                }
            }
        }
    }

    ShoppingContent(
        uiState = uiState,
        newName = viewModel.newName,
        newQuantity = viewModel.newQuantity,
        snackbarHostState = snackbarHostState,
        onNewNameChange = viewModel::updateNewName,
        onNewQuantityChange = viewModel::updateNewQuantity,
        onAdd = viewModel::addItem,
        onToggle = viewModel::toggle,
        onUpdateItem = viewModel::updateItem,
        onDelete = viewModel::delete,
        onClearChecked = viewModel::clearChecked,
        onSelectList = viewModel::selectList,
        onAddList = viewModel::addList,
        onRenameList = viewModel::renameList,
        onDeleteList = viewModel::deleteList,
    )
}

/** Which dialog is open; saved as an enum so it survives rotation. */
private enum class ListDialog { NEW, RENAME, DELETE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShoppingContent(
    uiState: ShoppingUiState,
    newName: String,
    newQuantity: String,
    snackbarHostState: SnackbarHostState,
    onNewNameChange: (String) -> Unit,
    onNewQuantityChange: (String) -> Unit,
    onAdd: () -> Unit,
    onToggle: (ShoppingItem) -> Unit,
    onUpdateItem: (ShoppingItem, name: String, quantity: String) -> Unit,
    onDelete: (ShoppingItem) -> Unit,
    onClearChecked: () -> Unit,
    onSelectList: (ShoppingList) -> Unit,
    onAddList: (String) -> Unit,
    onRenameList: (ShoppingList, String) -> Unit,
    onDeleteList: (ShoppingList) -> Unit,
) {
    var listDialog by rememberSaveable { mutableStateOf<ListDialog?>(null) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showCart by rememberSaveable { mutableStateOf(false) }
    val list = uiState.list

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { BackToHomeButton() },
                title = {
                    if (list != null) ListPicker(uiState.lists, list, onSelectList, onNewList = { listDialog = ListDialog.NEW })
                },
                actions = {
                    if (list != null) {
                        val context = LocalContext.current
                        ListMenu(
                            onShare = if (uiState.toBuy.isEmpty()) {
                                null
                            } else {
                                {
                                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText(list.name, uiState.toBuy))
                                    context.startActivity(Intent.createChooser(send, null))
                                }
                            },
                            canDelete = uiState.lists.size > 1,
                            onRename = { listDialog = ListDialog.RENAME },
                            onDelete = { listDialog = ListDialog.DELETE },
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        if (list == null) return@Scaffold
        Column(
            Modifier
                .padding(padding)
                .imePadding(),
        ) {
            QuickAdd(newName, newQuantity, onNewNameChange, onNewQuantityChange, onAdd)
            LazyColumn(Modifier.fillMaxSize()) {
                if (uiState.toBuy.isEmpty() && uiState.inCart.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            title = stringResource(R.string.shopping_empty_title),
                            message = stringResource(R.string.shopping_empty_message),
                        )
                    }
                }
                itemRows(uiState.toBuy, onToggle, onEdit = { editingId = it.id }, onDelete)
                if (uiState.inCart.isNotEmpty()) {
                    item(key = "cart") {
                        CartHeader(
                            count = uiState.inCart.size,
                            expanded = showCart,
                            onToggle = { showCart = !showCart },
                            onClear = onClearChecked,
                            modifier = Modifier.animateItem(),
                        )
                    }
                    if (showCart) itemRows(uiState.inCart, onToggle, onEdit = { editingId = it.id }, onDelete)
                }
            }
        }

        when (listDialog) {
            ListDialog.NEW -> NameDialog(
                title = stringResource(R.string.shopping_new_list),
                initial = "",
                onDismiss = { listDialog = null },
                onSave = { onAddList(it); listDialog = null },
            )
            ListDialog.RENAME -> NameDialog(
                title = stringResource(R.string.shopping_rename_list),
                initial = list.name,
                onDismiss = { listDialog = null },
                onSave = { onRenameList(list, it); listDialog = null },
            )
            ListDialog.DELETE -> ConfirmDialog(
                title = stringResource(R.string.shopping_delete_list_title, list.name),
                text = stringResource(R.string.shopping_delete_list_message),
                confirmLabel = stringResource(R.string.shopping_delete),
                onConfirm = { onDeleteList(list); listDialog = null },
                onDismiss = { listDialog = null },
            )
            null -> Unit
        }

        (uiState.toBuy + uiState.inCart).firstOrNull { it.id == editingId }?.let { item ->
            ItemDialog(
                item = item,
                onDismiss = { editingId = null },
                onSave = { name, quantity -> onUpdateItem(item, name, quantity); editingId = null },
            )
        }
    }
}

/** The name and quantity fields; the keyboard's done key adds the item and keeps the keyboard up for the next. */
@Composable
private fun QuickAdd(
    name: String,
    quantity: String,
    onNameChange: (String) -> Unit,
    onQuantityChange: (String) -> Unit,
    onAdd: () -> Unit,
) {
    val nameFocus = remember { FocusRequester() }
    // Giving onDone replaces the default action of hiding the keyboard, which is what keeps it open.
    val add = KeyboardActions(onDone = { onAdd(); nameFocus.requestFocus() })
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            placeholder = { Text(stringResource(R.string.shopping_add_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = add,
            modifier = Modifier
                .weight(1f)
                .focusRequester(nameFocus),
        )
        OutlinedTextField(
            value = quantity,
            onValueChange = onQuantityChange,
            placeholder = { Text(stringResource(R.string.shopping_quantity_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = add,
            modifier = Modifier.width(88.dp),
        )
        IconButton(onClick = { onAdd(); nameFocus.requestFocus() }, enabled = name.isNotBlank()) {
            Icon(SahlIcons.Add, contentDescription = stringResource(R.string.shopping_add))
        }
    }
}

private fun LazyListScope.itemRows(
    items: List<ShoppingItem>,
    onToggle: (ShoppingItem) -> Unit,
    onEdit: (ShoppingItem) -> Unit,
    onDelete: (ShoppingItem) -> Unit,
) {
    items(items, key = { it.id }) { item ->
        SwipeableItemRow(
            item = item,
            onToggle = { onToggle(item) },
            onEdit = { onEdit(item) },
            onDelete = { onDelete(item) },
            modifier = Modifier.animateItem(),
        )
    }
}

@Composable
private fun SwipeableItemRow(
    item: ShoppingItem,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = rememberSwipeToDismissBoxState()
    SwipeDismissThresholdHaptics(state)
    val scope = rememberCoroutineScope()
    val deleteLabel = stringResource(R.string.shopping_delete)
    val editLabel = stringResource(R.string.shopping_edit_item)
    SwipeToDismissBox(
        state = state,
        modifier = modifier.semantics {
            // Swipes and long presses are invisible to TalkBack, so they are offered as custom actions too.
            customActions = listOf(
                CustomAccessibilityAction(deleteLabel) { onDelete(); true },
                CustomAccessibilityAction(editLabel) { onEdit(); true },
            )
        },
        backgroundContent = { DeleteBackground(state.dismissDirection) },
        onDismiss = { direction ->
            if (direction != SwipeToDismissBoxValue.Settled) {
                onDelete()
                // The swipe state is saved under the item's key; undo brings the same key back, and a saved
                // "dismissed" state would delete the item again at once.
                scope.launch { state.snapTo(SwipeToDismissBoxValue.Settled) }
            }
        },
    ) {
        ItemRow(item, onToggle, onEdit)
    }
}

@Composable
private fun DeleteBackground(direction: SwipeToDismissBoxValue) {
    val alignment = when (direction) {
        SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
        SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
        SwipeToDismissBoxValue.Settled -> return
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(horizontal = 24.dp),
        contentAlignment = alignment,
    ) {
        Icon(SahlIcons.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ItemRow(item: ShoppingItem, onToggle: () -> Unit, onEdit: () -> Unit) {
    val haptics = rememberSahlHaptics()
    val colors = MaterialTheme.colorScheme
    val editLabel = stringResource(R.string.shopping_edit_item)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            // The whole row ticks the item, so it works one-handed without aiming for the box.
            .combinedClickable(
                role = Role.Checkbox,
                onLongClickLabel = editLabel,
                onLongClick = onEdit,
                onClick = {
                    haptics.segmentTick()
                    onToggle()
                },
            )
            .padding(start = 8.dp, end = 20.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StarCheckbox(checked = item.isChecked, onCheckedChange = null)
        Text(
            text = item.name,
            style = MaterialTheme.typography.bodyLarge,
            color = if (item.isChecked) colors.onSurfaceVariant else colors.onSurface,
            textDecoration = if (item.isChecked) TextDecoration.LineThrough else null,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp),
        )
        item.quantity?.let { quantity ->
            Text(
                text = quantity,
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }
}

@Composable
private fun CartHeader(count: Int, expanded: Boolean, onToggle: () -> Unit, onClear: () -> Unit, modifier: Modifier = Modifier) {
    val rotation by animateChevron(expanded)
    val state = stringResource(if (expanded) R.string.shopping_hide_cart else R.string.shopping_show_cart)
    Column(modifier) {
        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(role = Role.Button, onClick = onToggle)
                    .semantics { stateDescription = state }
                    .padding(start = 20.dp, top = 16.dp, bottom = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.shopping_in_cart, count),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                Icon(SahlIcons.ExpandMore, contentDescription = null, modifier = Modifier.rotate(rotation))
            }
            TextButton(onClick = onClear, modifier = Modifier.padding(end = 8.dp)) {
                Text(stringResource(R.string.shopping_clear))
            }
        }
    }
}

@Composable
private fun ListPicker(lists: List<ShoppingList>, current: ShoppingList, onSelect: (ShoppingList) -> Unit, onNewList: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) {
            Text(current.name, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Icon(SahlIcons.ExpandMore, contentDescription = stringResource(R.string.shopping_choose_list), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            lists.forEach { list ->
                DropdownMenuItem(text = { Text(list.name) }, onClick = { onSelect(list); expanded = false })
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.shopping_new_list)) },
                leadingIcon = { Icon(SahlIcons.Add, contentDescription = null) },
                onClick = { onNewList(); expanded = false },
            )
        }
    }
}

@Composable
private fun ListMenu(onShare: (() -> Unit)?, canDelete: Boolean, onRename: () -> Unit, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(SahlIcons.MoreVert, contentDescription = stringResource(R.string.shopping_more))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (onShare != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.shopping_share_list)) },
                    leadingIcon = { Icon(SahlIcons.Share, contentDescription = null) },
                    onClick = { onShare(); expanded = false },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.shopping_rename_list)) },
                leadingIcon = { Icon(SahlIcons.Edit, contentDescription = null) },
                onClick = { onRename(); expanded = false },
            )
            if (canDelete) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.shopping_delete_list)) },
                    leadingIcon = { Icon(SahlIcons.Delete, contentDescription = null) },
                    onClick = { onDelete(); expanded = false },
                )
            }
        }
    }
}

@Composable
private fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.shopping_list_name)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.shopping_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.shopping_cancel)) } },
    )
}

@Composable
private fun ItemDialog(item: ShoppingItem, onDismiss: () -> Unit, onSave: (name: String, quantity: String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(item.name) }
    var quantity by rememberSaveable { mutableStateOf(item.quantity.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.shopping_edit_item)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.shopping_item_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text(stringResource(R.string.shopping_quantity)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, quantity) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.shopping_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.shopping_cancel)) } },
    )
}

@Preview
@Composable
private fun ShoppingContentPreview() {
    val now = Instant.parse("2026-12-09T10:00:00Z")
    val groceries = ShoppingList(id = 1, name = "Groceries", position = 0)
    fun item(id: Long, name: String, quantity: String? = null, checked: Boolean = false) =
        ShoppingItem(id = id, listId = 1, name = name, quantity = quantity, isChecked = checked, position = id.toInt(), createdAt = now)
    SahlTheme {
        ShoppingContent(
            uiState = ShoppingUiState(
                lists = listOf(groceries),
                list = groceries,
                toBuy = listOf(item(4, "Semolina", "1 kg"), item(3, "Chickpeas"), item(2, "Milk", "2 L")),
                inCart = listOf(item(1, "Bread", checked = true)),
            ),
            newName = "",
            newQuantity = "",
            snackbarHostState = remember { SnackbarHostState() },
            onNewNameChange = {},
            onNewQuantityChange = {},
            onAdd = {},
            onToggle = {},
            onUpdateItem = { _, _, _ -> },
            onDelete = {},
            onClearChecked = {},
            onSelectList = {},
            onAddList = {},
            onRenameList = { _, _ -> },
            onDeleteList = {},
        )
    }
}
