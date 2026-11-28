package pl.shoplist.ui.lists

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pl.shoplist.data.local.AppMode
import pl.shoplist.data.remote.dto.CreateInviteResponse
import pl.shoplist.data.sync.SyncStatus
import pl.shoplist.data.sync.WsConnectionState
import pl.shoplist.domain.model.ShoppingItem
import pl.shoplist.domain.model.ShoppingListSummary
import pl.shoplist.ui.theme.AppTheme
import pl.shoplist.ui.theme.warningAccentColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingListsScreen(
    viewModel: ShoppingListsViewModel,
    onOpenServerAuth: () -> Unit,
    onRequestNotificationPermission: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current

    var showMenu by remember { mutableStateOf(false) }
    var showCreateListDialog by remember { mutableStateOf(false) }
    var showRenameListDialog by remember { mutableStateOf(false) }
    var showDeleteListConfirm by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var createdInviteDialog by remember { mutableStateOf<CreateInviteResponse?>(null) }
    var editingItem by remember { mutableStateOf<ShoppingItem?>(null) }
    var showCheckedSection by rememberSaveable { mutableStateOf(true) }

    var newItemName by rememberSaveable { mutableStateOf("") }
    var newItemQty by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ShoppingUiEvent.ItemDeleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Usunięto: ${event.itemName}",
                        actionLabel = "Cofnij",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreItem(event.itemId)
                    }
                }
                is ShoppingUiEvent.Message -> {
                    snackbarHostState.showSnackbar(event.text)
                }
                is ShoppingUiEvent.InviteCreated -> {
                    createdInviteDialog = event.invite
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    Column {
                        Text(
                            text = "Listy zakupów",
                            style = MaterialTheme.typography.titleLarge
                        )
                        StatusSubtitleRow(state = state)
                    }
                },
                actions = {
                    if (state.session.appMode == AppMode.SERVER) {
                        IconButton(onClick = viewModel::syncNow) {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = "Synchronizuj teraz"
                            )
                        }
                    }
                    IconButton(onClick = { showSettingsDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Ustawienia i tryb pracy"
                        )
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Więcej opcji"
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Nowa lista") },
                                onClick = {
                                    showMenu = false
                                    showCreateListDialog = true
                                }
                            )
                            if (state.selectedList != null) {
                                DropdownMenuItem(
                                    text = { Text("Zmień nazwę listy") },
                                    onClick = {
                                        showMenu = false
                                        showRenameListDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Wyczyść kupione") },
                                    onClick = {
                                        showMenu = false
                                        viewModel.clearCheckedItems()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Usuń tę listę") },
                                    onClick = {
                                        showMenu = false
                                        showDeleteListConfirm = true
                                    }
                                )
                            }
                            if (state.session.appMode == AppMode.LOCAL_ONLY) {
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Wczytaj przykładowe listy") },
                                    onClick = {
                                        showMenu = false
                                        viewModel.loadSampleLocalData()
                                    }
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (state.selectedList != null) {
                QuickAddItemBar(
                    name = newItemName,
                    quantity = newItemQty,
                    onNameChange = { newItemName = it },
                    onQuantityChange = { newItemQty = it },
                    onSubmit = {
                        if (newItemName.isNotBlank()) {
                            viewModel.addItem(newItemName, newItemQty)
                            newItemName = ""
                            newItemQty = ""
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.session.appMode == AppMode.SERVER &&
                (state.session.tokenRevoked || state.syncStatus is SyncStatus.TokenRevoked)
            ) {
                TokenRevokedBanner(onReconnect = onOpenServerAuth)
            }

            ListSelectorRow(
                lists = state.lists,
                selectedListId = state.selectedList?.id,
                onSelectList = viewModel::selectList,
                onAddListClick = { showCreateListDialog = true }
            )

            if (state.lists.isEmpty() && !state.isLoading) {
                EmptyListsPlaceholder(onCreateListClick = { showCreateListDialog = true })
            } else if (state.selectedList != null) {
                val unchecked = state.uncheckedItems
                val checked = state.checkedItems

                if (unchecked.isEmpty() && checked.isEmpty()) {
                    EmptyItemsPlaceholder()
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(unchecked, key = { it.id }) { item ->
                            ShoppingItemCard(
                                item = item,
                                isServerMode = state.session.appMode == AppMode.SERVER,
                                onToggle = { viewModel.toggleItemChecked(item.id) },
                                onEdit = { editingItem = item },
                                onDelete = { viewModel.deleteItem(item) }
                            )
                        }

                        if (checked.isNotEmpty()) {
                            item(key = "checked_header") {
                                CheckedSectionHeader(
                                    count = checked.size,
                                    expanded = showCheckedSection,
                                    onToggleExpand = { showCheckedSection = !showCheckedSection },
                                    onClearAll = viewModel::clearCheckedItems
                                )
                            }
                            if (showCheckedSection) {
                                items(checked, key = { it.id }) { item ->
                                    AnimatedVisibility(visible = true) {
                                        ShoppingItemCard(
                                            item = item,
                                            isServerMode = state.session.appMode == AppMode.SERVER,
                                            onToggle = { viewModel.toggleItemChecked(item.id) },
                                            onEdit = { editingItem = item },
                                            onDelete = { viewModel.deleteItem(item) }
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "bottom_spacer") {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }

    if (showCreateListDialog) {
        TextInputDialog(
            title = "Nowa lista zakupów",
            label = "Nazwa listy",
            initialValue = "",
            confirmLabel = "Utwórz",
            onDismiss = { showCreateListDialog = false },
            onConfirm = { name ->
                viewModel.createList(name)
                showCreateListDialog = false
            }
        )
    }

    if (showRenameListDialog && state.selectedList != null) {
        TextInputDialog(
            title = "Zmień nazwę listy",
            label = "Nazwa listy",
            initialValue = state.selectedList?.name.orEmpty(),
            confirmLabel = "Zapisz",
            onDismiss = { showRenameListDialog = false },
            onConfirm = { name ->
                viewModel.renameCurrentList(name)
                showRenameListDialog = false
            }
        )
    }

    if (showDeleteListConfirm && state.selectedList != null) {
        AlertDialog(
            onDismissRequest = { showDeleteListConfirm = false },
            title = { Text("Usunąć listę?") },
            text = {
                Text("Lista „${state.selectedList?.name}” zostanie oznaczona jako usunięta.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteListConfirm = false
                        viewModel.deleteCurrentList()
                    }
                ) {
                    Text("Usuń", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteListConfirm = false }) {
                    Text("Anuluj")
                }
            }
        )
    }

    editingItem?.let { item ->
        EditItemDialog(
            item = item,
            onDismiss = { editingItem = null },
            onSave = { name, qty ->
                viewModel.updateItem(item.id, name, qty)
                editingItem = null
            }
        )
    }

    if (showSettingsDialog) {
        ModeAndSettingsDialog(
            state = state,
            hasNotificationPermission = viewModel.hasNotificationPermission(),
            isFirebaseConfigured = viewModel.isFirebaseConfigured(),
            onDismiss = { showSettingsDialog = false },
            onSelectTheme = viewModel::setAppTheme,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onTestNotification = {
                showSettingsDialog = false
                viewModel.sendTestNotification()
            },
            onSyncNow = {
                showSettingsDialog = false
                viewModel.syncNow()
            },
            onCreateInvite = {
                showSettingsDialog = false
                viewModel.createInvite()
            },
            onConnectServer = {
                showSettingsDialog = false
                onOpenServerAuth()
            },
            onSwitchToLocal = {
                showSettingsDialog = false
                viewModel.switchToLocalOnlyMode()
            }
        )
    }

    createdInviteDialog?.let { invite ->
        AlertDialog(
            onDismissRequest = { createdInviteDialog = null },
            title = { Text("Zaproszenie utworzone") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Przekaż token lub link zaproszenia kolejnemu domownikowi (jednorazowe użycie, ważne 24h):",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = invite.inviteToken,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(invite.inviteToken)) }
                        ) {
                            Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Token")
                        }
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(invite.inviteUri)) }
                        ) {
                            Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Link URI")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { createdInviteDialog = null }) {
                    Text("Gotowe")
                }
            }
        )
    }
}

@Composable
private fun StatusSubtitleRow(state: ShoppingListsUiState) {
    val warningColor = warningAccentColor()
    val (dotColor, text) = when {
        state.session.appMode == AppMode.LOCAL_ONLY ->
            MaterialTheme.colorScheme.primary to "Tryb lokalny (bez serwera)"
        state.syncStatus is SyncStatus.TokenRevoked || state.session.tokenRevoked ->
            MaterialTheme.colorScheme.error to "Token wygasł — zaloguj ponownie"
        state.syncStatus is SyncStatus.Syncing ->
            warningColor to "Synchronizowanie..."
        state.pendingMutationsCount > 0 ->
            warningColor to "Do wysłania: ${state.pendingMutationsCount}"
        state.wsState == WsConnectionState.CONNECTED ->
            MaterialTheme.colorScheme.primary to "Na żywo • v${state.lastSyncedVersion}"
        state.wsState == WsConnectionState.CONNECTING ->
            warningColor to "Łączenie na żywo..."
        state.syncStatus is SyncStatus.Error ->
            warningColor to "Offline • v${state.lastSyncedVersion}"
        else ->
            MaterialTheme.colorScheme.primary to "Zsynchronizowano • v${state.lastSyncedVersion}"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TokenRevokedBanner(onReconnect: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Token urządzenia został unieważniony.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onReconnect) {
                Text("Połącz")
            }
        }
    }
}

@Composable
private fun ListSelectorRow(
    lists: List<ShoppingListSummary>,
    selectedListId: String?,
    onSelectList: (String) -> Unit,
    onAddListClick: () -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(lists, key = { it.id }) { list ->
            val selected = list.id == selectedListId
            val label = if (list.uncheckedCount > 0) {
                "${list.name} (${list.uncheckedCount})"
            } else {
                list.name
            }
            FilterChip(
                selected = selected,
                onClick = { onSelectList(list.id) },
                label = {
                    Text(
                        text = label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
        item(key = "add_list_chip") {
            FilterChip(
                selected = false,
                onClick = onAddListClick,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                label = { Text("Nowa") }
            )
        }
    }
}

@Composable
private fun ShoppingItemCard(
    item: ShoppingItem,
    isServerMode: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val containerColor = if (item.checked) {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (item.checked) {
                    Icons.Default.CheckCircle
                } else {
                    Icons.Default.RadioButtonUnchecked
                },
                contentDescription = if (item.checked) "Kupione" else "Do kupienia",
                tint = if (item.checked) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (item.checked) FontWeight.Normal else FontWeight.Medium,
                        textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (item.checked) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                val metaParts = buildList {
                    if (!item.quantity.isNullOrBlank()) add(item.quantity)
                    if (isServerMode && !item.authorName.isNullOrBlank()) add(item.authorName)
                    if (isServerMode && item.pendingSync) add("czeka na sync")
                }
                if (metaParts.isNotEmpty()) {
                    Text(
                        text = metaParts.joinToString(" • "),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isServerMode && item.pendingSync) {
                            warningAccentColor()
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edytuj produkt",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Usuń produkt",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CheckedSectionHeader(
    count: Int,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onClearAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onToggleExpand)
                .padding(vertical = 6.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Kupione ($count)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = onClearAll) {
            Icon(
                imageVector = Icons.Default.CleaningServices,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Wyczyść")
        }
    }
}

@Composable
private fun QuickAddItemBar(
    name: String,
    quantity: String,
    onNameChange: (String) -> Unit,
    onQuantityChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                placeholder = { Text("Dodaj produkt...") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.weight(1.7f)
            )
            OutlinedTextField(
                value = quantity,
                onValueChange = onQuantityChange,
                placeholder = { Text("Ilość") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                modifier = Modifier.weight(1f)
            )
            FilledIconButton(
                onClick = onSubmit,
                enabled = name.isNotBlank(),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Dodaj do listy"
                )
            }
        }
    }
}

@Composable
private fun EmptyListsPlaceholder(onCreateListClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.ShoppingCart,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Brak list zakupów",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Utwórz pierwszą listę, aby zapisywać produkty offline.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(onClick = onCreateListClick) {
            Text("Utwórz listę")
        }
    }
}

@Composable
private fun EmptyItemsPlaceholder() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.ShoppingCart,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Lista jest pusta",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Wpisz nazwę produktu na dole ekranu, aby dodać go do listy.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TextInputDialog(
    title: String,
    label: String,
    initialValue: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(value) },
                enabled = value.isNotBlank()
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj")
            }
        }
    )
}

@Composable
private fun EditItemDialog(
    item: ShoppingItem,
    onDismiss: () -> Unit,
    onSave: (String, String?) -> Unit
) {
    var name by remember { mutableStateOf(item.name) }
    var quantity by remember { mutableStateOf(item.quantity.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edytuj produkt") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nazwa produktu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text("Ilość (opcjonalnie)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, quantity.takeIf { it.isNotBlank() }) },
                enabled = name.isNotBlank()
            ) {
                Text("Zapisz")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj")
            }
        }
    )
}

@Composable
private fun ModeAndSettingsDialog(
    state: ShoppingListsUiState,
    hasNotificationPermission: Boolean,
    isFirebaseConfigured: Boolean,
    onDismiss: () -> Unit,
    onSelectTheme: (AppTheme) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onTestNotification: () -> Unit,
    onSyncNow: () -> Unit,
    onCreateInvite: () -> Unit,
    onConnectServer: () -> Unit,
    onSwitchToLocal: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ustawienia i wygląd") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Motyw kolorystyczny",
                    style = MaterialTheme.typography.titleSmall
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AppTheme.entries) { theme ->
                        FilterChip(
                            selected = theme == state.session.appTheme,
                            onClick = { onSelectTheme(theme) },
                            label = { Text(theme.label) }
                        )
                    }
                }
                HorizontalDivider()
                Text(
                    text = "Powiadomienia i FCM",
                    style = MaterialTheme.typography.titleSmall
                )
                val permLabel = if (hasNotificationPermission) "zgoda nadana" else "brak zgody"
                val fcmLabel = when {
                    state.session.appMode != AppMode.SERVER -> "aktywne w trybie serwera"
                    !isFirebaseConfigured -> "brak google-services.json (działa WebSocket)"
                    state.session.fcmTokenSynced -> "token FCM zarejestrowany"
                    else -> "oczekuje na rejestrację tokenu"
                }
                Text(
                    text = "Uprawnienia: $permLabel\nPush FCM: $fcmLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!hasNotificationPermission) {
                    OutlinedButton(
                        onClick = onRequestNotificationPermission,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Włącz uprawnienia powiadomień")
                    }
                }
                OutlinedButton(
                    onClick = onTestNotification,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Wyślij testowe powiadomienie")
                }
                HorizontalDivider()
                if (state.session.appMode == AppMode.LOCAL_ONLY) {
                    Text(
                        text = "Aktywny tryb: Lokalny (bez serwera)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Wszystkie listy i produkty zapisywane są wyłącznie lokalnie w bazie Room.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onConnectServer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Połącz z własnym serwerem")
                    }
                } else {
                    Text(
                        text = "Aktywny tryb: Własny serwer",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Serwer: ${state.session.serverUrl}\nUżytkownik: ${state.session.displayName} (${state.session.role})\nWersja sync: v${state.lastSyncedVersion}\nWebSocket: ${
                            when (state.wsState) {
                                WsConnectionState.CONNECTED -> "połączono"
                                WsConnectionState.CONNECTING -> "łączenie..."
                                WsConnectionState.DISCONNECTED -> "rozłączono"
                            }
                        }",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.syncStatus is SyncStatus.Error) {
                        Text(
                            text = "Ostatni błąd: ${state.syncStatus.message}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Button(
                        onClick = onSyncNow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Synchronizuj teraz")
                    }
                    OutlinedButton(
                        onClick = onCreateInvite,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Utwórz zaproszenie dla domownika")
                    }
                    TextButton(
                        onClick = onSwitchToLocal,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Przełącz na tryb lokalny (bez serwera)")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Zamknij")
            }
        }
    )
}
