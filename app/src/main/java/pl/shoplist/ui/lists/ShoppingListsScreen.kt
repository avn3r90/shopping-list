package pl.shoplist.ui.lists

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pl.shoplist.data.local.AppMode
import pl.shoplist.data.repository.QuickAddParser
import pl.shoplist.data.sync.SyncStatus
import pl.shoplist.data.sync.WsConnectionState
import pl.shoplist.domain.model.AuthorFilter
import pl.shoplist.domain.model.AuthorSummary
import pl.shoplist.domain.model.ItemSortMode
import pl.shoplist.domain.model.ShoppingItem
import pl.shoplist.domain.model.ShoppingListSummary
import pl.shoplist.notifications.SoundPlayer
import pl.shoplist.ui.theme.AppTheme
import pl.shoplist.ui.theme.LocalAppTheme
import pl.shoplist.ui.theme.authorNickColor
import pl.shoplist.ui.theme.contrastingOnColor
import pl.shoplist.ui.theme.warningAccentColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ShoppingListsScreen(
    viewModel: ShoppingListsViewModel,
    onOpenSettings: () -> Unit,
    onOpenServerAuth: () -> Unit,
    onOpenRecipes: () -> Unit,
    soundPlayer: SoundPlayer? = null,
    bulkImportMessage: String? = null,
    onConsumeBulkImportMessage: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showMenu by remember { mutableStateOf(false) }
    var showCreateListDialog by remember { mutableStateOf(false) }
    var showRenameListDialog by remember { mutableStateOf(false) }
    var showDeleteListConfirm by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ShoppingItem?>(null) }
    var movingItem by remember { mutableStateOf<ShoppingItem?>(null) }
    var showCheckedSection by rememberSaveable { mutableStateOf(true) }

    var newItemInput by rememberSaveable { mutableStateOf("") }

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
                is ShoppingUiEvent.InviteCreated -> Unit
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
                    Column(modifier = Modifier.clickable(onClick = onOpenSettings)) {
                        Text(
                            text = "Listy zakupów",
                            style = MaterialTheme.typography.titleLarge
                        )
                        StatusSubtitleRow(state = state)
                    }
                },
                actions = {
                    IconButton(onClick = onOpenRecipes) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = "Przepisy"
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
                                text = { Text("Szukaj przepisów") },
                                onClick = {
                                    showMenu = false
                                    onOpenRecipes()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Nowa lista") },
                                onClick = {
                                    showMenu = false
                                    showCreateListDialog = true
                                }
                            )
                            if (state.session.appMode == AppMode.SERVER) {
                                DropdownMenuItem(
                                    text = { Text("Synchronizuj teraz") },
                                    onClick = {
                                        showMenu = false
                                        viewModel.syncNow()
                                    }
                                )
                            }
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
                                if (state.selectedList?.isDefaultList != true) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (state.selectedList?.isPinned == true) {
                                                    "Odepnij listę"
                                                } else {
                                                    "Przypnij listę"
                                                }
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            viewModel.toggleCurrentListPinned()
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
                            }
                            if (state.session.appMode == AppMode.LOCAL_ONLY) {
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Połącz z własnym serwerem") },
                                    onClick = {
                                        showMenu = false
                                        onOpenServerAuth()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Wczytaj przykładowe listy") },
                                    onClick = {
                                        showMenu = false
                                        viewModel.loadSampleLocalData()
                                    }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Ustawienia") },
                                onClick = {
                                    showMenu = false
                                    onOpenSettings()
                                }
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (state.selectedList != null) {
                val parsed = remember(newItemInput) { QuickAddParser.parse(newItemInput) }
                val existingUncheckedNames = remember(state.uncheckedItems) {
                    state.uncheckedItems.mapTo(HashSet()) { it.name }
                }
                val suggestions = remember(
                    newItemInput,
                    state.frequentItemNames,
                    existingUncheckedNames
                ) {
                    QuickAddParser.filterSuggestions(
                        rawInput = newItemInput,
                        frequentNames = state.frequentItemNames,
                        existingUncheckedNames = existingUncheckedNames
                    )
                }
                QuickAddItemBar(
                    input = newItemInput,
                    parsedQuantity = parsed.quantity,
                    suggestions = suggestions,
                    onInputChange = { newItemInput = it },
                    onSuggestionClick = { suggestion ->
                        viewModel.addItem(suggestion, parsed.quantity)
                        soundPlayer?.play()
                        newItemInput = ""
                    },
                    onSuggestionRemove = { suggestion ->
                        viewModel.removeFrequentSuggestion(suggestion)
                    },
                    onSubmit = {
                        if (parsed.name.isNotBlank()) {
                            viewModel.addItem(parsed.name, parsed.quantity)
                            soundPlayer?.play()
                            newItemInput = ""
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

            if (state.selectedList != null &&
                (state.otherAuthors.isNotEmpty() ||
                    state.authorFilter != AuthorFilter.All ||
                    state.itemSortMode != ItemSortMode.DEFAULT)
            ) {
                AuthorFilterAndSortRow(
                    otherAuthors = state.otherAuthors,
                    mineCount = state.mineItemsCount,
                    currentUserId = state.session.userId,
                    activeFilter = state.authorFilter,
                    sortMode = state.itemSortMode,
                    onSelectFilter = viewModel::setAuthorFilter,
                    onToggleSortByAuthor = viewModel::toggleSortByAuthor
                )
            }

            AnimatedVisibility(
                visible = bulkImportMessage != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                LaunchedEffect(bulkImportMessage) {
                    if (bulkImportMessage != null) {
                        delay(2600L)
                        onConsumeBulkImportMessage()
                    }
                }
                bulkImportMessage?.let { msg ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            if (state.lists.isEmpty() && !state.isLoading) {
                EmptyListsPlaceholder(onCreateListClick = { showCreateListDialog = true })
            } else if (state.selectedList != null) {
                val selectedId = state.selectedList?.id
                val unchecked = state.uncheckedItems
                val checked = state.checkedItems
                val allIds = remember(unchecked, checked) {
                    (unchecked.map { it.id } + checked.map { it.id }).toSet()
                }
                var knownIds by remember(selectedId) { mutableStateOf<Set<String>>(emptySet()) }
                var hasInitialized by remember(selectedId) { mutableStateOf(false) }
                var highlightIndices by remember(selectedId) { mutableStateOf<Map<String, Int>>(emptyMap()) }

                LaunchedEffect(selectedId, allIds) {
                    if (!hasInitialized) {
                        knownIds = allIds
                        hasInitialized = true
                    } else {
                        val added = (allIds - knownIds).toList()
                        knownIds = allIds
                        if (added.isNotEmpty()) {
                            highlightIndices = added.mapIndexed { idx, id -> id to idx }.toMap()
                            delay(1200L)
                            highlightIndices = emptyMap()
                        }
                    }
                }

                if (unchecked.isEmpty() && checked.isEmpty()) {
                    if (state.totalItemsCount > 0 && state.authorFilter != AuthorFilter.All) {
                        EmptyFilteredItemsPlaceholder(onResetFilter = viewModel::resetAuthorFilter)
                    } else {
                        EmptyItemsPlaceholder()
                    }
                } else {
                    val listState = rememberLazyListState()
                    var pendingScrollRestore by remember { mutableStateOf<Pair<Int, Int>?>(null) }
                    val otherAuthorIds = remember(state.otherAuthors) {
                        state.otherAuthors.map { it.userId }.sorted()
                    }

                    LaunchedEffect(unchecked.size, checked.size) {
                        val restore = pendingScrollRestore
                        if (restore != null) {
                            pendingScrollRestore = null
                            val totalCount = listState.layoutInfo.totalItemsCount
                            val targetIdx = if (totalCount > 0) restore.first.coerceIn(0, totalCount - 1) else 0
                            listState.scrollToItem(targetIdx, restore.second)
                        }
                    }

                    val isPaperTheme = LocalAppTheme.current == AppTheme.PAPER
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (isPaperTheme) {
                                    Modifier.drawBehind {
                                        val lineSpacing = 32.dp.toPx()
                                        val lineColor = Color(0xFF93C5FD).copy(alpha = 0.30f)
                                        var y = lineSpacing
                                        while (y < size.height) {
                                            drawLine(
                                                color = lineColor,
                                                start = Offset(0f, y),
                                                end = Offset(size.width, y),
                                                strokeWidth = 1.dp.toPx()
                                            )
                                            y += lineSpacing
                                        }
                                        val marginX = 24.dp.toPx()
                                        drawLine(
                                            color = Color(0xFFEF4444).copy(alpha = 0.28f),
                                            start = Offset(marginX, 0f),
                                            end = Offset(marginX, size.height),
                                            strokeWidth = 1.2.dp.toPx()
                                        )
                                    }
                                } else {
                                    Modifier
                                }
                            ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(unchecked, key = { it.id }) { item ->
                            ShoppingItemCard(
                                item = item,
                                isServerMode = state.session.appMode == AppMode.SERVER,
                                currentUserId = state.session.userId,
                                currentUserDisplayName = state.session.displayName,
                                otherAuthorIds = otherAuthorIds,
                                itemFontSizePt = state.session.itemFontSizePt,
                                quantityFontSizePt = state.session.quantityFontSizePt,
                                highlightIndex = highlightIndices[item.id],
                                modifier = Modifier.animateItemPlacement(
                                    spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ),
                                onToggle = {
                                    pendingScrollRestore = listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
                                    viewModel.toggleItemChecked(item.id)
                                    soundPlayer?.play()
                                },
                                onEdit = { editingItem = item },
                                onLongClick = { movingItem = item },
                                onDelete = { viewModel.deleteItem(item) },
                                onAuthorClick = { viewModel.toggleAuthorFilter(item.updatedByUserId) }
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
                                    AnimatedVisibility(
                                        visible = true,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut()
                                    ) {
                                        ShoppingItemCard(
                                            item = item,
                                            isServerMode = state.session.appMode == AppMode.SERVER,
                                            currentUserId = state.session.userId,
                                            currentUserDisplayName = state.session.displayName,
                                            otherAuthorIds = otherAuthorIds,
                                            itemFontSizePt = state.session.itemFontSizePt,
                                            quantityFontSizePt = state.session.quantityFontSizePt,
                                            highlightIndex = highlightIndices[item.id],
                                            modifier = Modifier.animateItemPlacement(
                                                spring(
                                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                                    stiffness = Spring.StiffnessMediumLow
                                                )
                                            ),
                                            onToggle = {
                                                pendingScrollRestore = listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
                                                viewModel.toggleItemChecked(item.id)
                                                soundPlayer?.play()
                                            },
                                            onEdit = { editingItem = item },
                                            onLongClick = { movingItem = item },
                                            onDelete = { viewModel.deleteItem(item) },
                                            onAuthorClick = { viewModel.toggleAuthorFilter(item.updatedByUserId) }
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
            checkboxLabel = "Lista prywatna (tylko dla mnie)",
            checkboxSubtitle = "Widoczna wyłącznie na Twoim koncie",
            onDismiss = { showCreateListDialog = false },
            onConfirm = { name, isPrivate ->
                viewModel.createList(name, isPrivate)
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
            onConfirm = { name, _ ->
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

    movingItem?.let { item ->
        MoveItemDialog(
            item = item,
            otherLists = state.lists.filter { it.id != item.listId },
            onDismiss = { movingItem = null },
            onMoveToList = { targetList ->
                viewModel.moveItemToList(item, targetList)
                movingItem = null
            },
            onCreateAndMove = { listName, isPrivate ->
                viewModel.createListAndMoveItem(item, listName, isPrivate)
                movingItem = null
            }
        )
    }
}

@Composable
private fun StatusSubtitleRow(state: ShoppingListsUiState) {
    val warningColor = warningAccentColor()
    val isLightBg = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val primaryColor = MaterialTheme.colorScheme.primary
    val isLiveWithOthers = state.session.appMode == AppMode.SERVER &&
        state.syncStatus !is SyncStatus.TokenRevoked &&
        !state.session.tokenRevoked &&
        state.syncStatus !is SyncStatus.Syncing &&
        state.pendingMutationsCount == 0 &&
        state.wsState == WsConnectionState.CONNECTED &&
        state.onlineOtherMembers.isNotEmpty()

    val (dotColor, plainText) = when {
        state.session.appMode == AppMode.LOCAL_ONLY ->
            MaterialTheme.colorScheme.primary to "Tryb lokalny • dotknij, aby zmienić"
        state.syncStatus is SyncStatus.TokenRevoked || state.session.tokenRevoked ->
            MaterialTheme.colorScheme.error to "Token wygasł — zaloguj ponownie"
        state.syncStatus is SyncStatus.Syncing ->
            warningColor to "Synchronizowanie..."
        state.pendingMutationsCount > 0 ->
            warningColor to "Do wysłania: ${state.pendingMutationsCount}"
        state.wsState == WsConnectionState.CONNECTED ->
            MaterialTheme.colorScheme.primary to "Na żywo"
        state.wsState == WsConnectionState.CONNECTING ->
            warningColor to "Łączenie na żywo..."
        state.syncStatus is SyncStatus.Error ->
            warningColor to "Offline"
        else ->
            MaterialTheme.colorScheme.primary to "Zsynchronizowano"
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
        if (isLiveWithOthers) {
            val allOtherAuthorIds = remember(state.otherAuthors, state.onlineOtherMembers) {
                (state.otherAuthors.map { it.userId } + state.onlineOtherMembers.map { it.userId })
                    .distinct()
                    .sorted()
            }
            val annotated = buildAnnotatedString {
                append("Na żywo • online: ")
                state.onlineOtherMembers.forEachIndexed { idx, member ->
                    if (idx > 0) append(", ")
                    val nickColor = authorNickColor(
                        authorId = member.userId,
                        currentUserId = state.session.userId,
                        primaryColor = primaryColor,
                        isLightBackground = isLightBg,
                        otherAuthorIds = allOtherAuthorIds
                    )
                    withStyle(SpanStyle(color = nickColor, fontWeight = FontWeight.SemiBold)) {
                        append(member.displayName)
                    }
                }
            }
            Text(
                text = annotated,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            Text(
                text = plainText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ListSelectorRow(
    lists: List<ShoppingListSummary>,
    selectedListId: String?,
    onSelectList: (String) -> Unit,
    onAddListClick: () -> Unit
) {
    val defaultList = lists.firstOrNull { it.isDefaultList }
    val otherLists = lists.filterNot { it.isDefaultList }

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (defaultList != null) {
            item(key = defaultList.id) {
                ListSelectorChip(
                    list = defaultList,
                    selected = defaultList.id == selectedListId,
                    modifier = Modifier.animateItemPlacement(
                        spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ),
                    onClick = { onSelectList(defaultList.id) }
                )
            }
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
                label = {
                    Text(
                        text = "Nowa",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            )
        }
        items(otherLists, key = { it.id }) { list ->
            ListSelectorChip(
                list = list,
                selected = list.id == selectedListId,
                modifier = Modifier.animateItemPlacement(
                    spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
                onClick = { onSelectList(list.id) }
            )
        }
    }
}

@Composable
private fun AuthorFilterAndSortRow(
    otherAuthors: List<AuthorSummary>,
    mineCount: Int,
    currentUserId: String,
    activeFilter: AuthorFilter,
    sortMode: ItemSortMode,
    onSelectFilter: (AuthorFilter) -> Unit,
    onToggleSortByAuthor: () -> Unit
) {
    val otherAuthorIds = remember(otherAuthors) { otherAuthors.map { it.userId }.sorted() }
    val othersTotalCount = remember(otherAuthors) { otherAuthors.sumOf { it.totalCount } }
    val isLightBg = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val primaryColor = MaterialTheme.colorScheme.primary

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "sort_by_author") {
            FilterChip(
                selected = sortMode == ItemSortMode.BY_AUTHOR,
                onClick = onToggleSortByAuthor,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Sort,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        text = "Wg osoby",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            )
        }

        if (otherAuthors.size >= 2) {
            item(key = "filter_others") {
                FilterChip(
                    selected = activeFilter == AuthorFilter.Others,
                    onClick = { onSelectFilter(AuthorFilter.Others) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Group,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "Inni ($othersTotalCount)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                )
            }
        }

        items(otherAuthors, key = { "author_${it.userId}" }) { author ->
            val avatarColor = authorNickColor(
                authorId = author.userId,
                currentUserId = currentUserId,
                primaryColor = primaryColor,
                isLightBackground = isLightBg,
                otherAuthorIds = otherAuthorIds
            )
            val initial = author.displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
            FilterChip(
                selected = activeFilter == AuthorFilter.ByAuthor(author.userId),
                onClick = { onSelectFilter(AuthorFilter.ByAuthor(author.userId)) },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(avatarColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initial,
                            color = contrastingOnColor(avatarColor),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            maxLines = 1
                        )
                    }
                },
                label = {
                    Text(
                        text = "${author.displayName} (${author.totalCount})",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }

        if (mineCount > 0) {
            item(key = "filter_mine") {
                FilterChip(
                    selected = activeFilter == AuthorFilter.Mine,
                    onClick = { onSelectFilter(AuthorFilter.Mine) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "Moje ($mineCount)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun ListSelectorChip(
    list: ShoppingListSummary,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val completed = list.isCompleted && !list.isDefaultList
    val label = if (list.uncheckedCount > 0) {
        "${list.name} (${list.uncheckedCount})"
    } else {
        list.name
    }
    val hasIcons = list.isPinned || list.isPrivate
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = if (hasIcons) {
            {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (list.isPinned) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "Lista przypięta",
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    if (list.isPrivate) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Lista prywatna",
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        } else null,
        modifier = modifier,
        label = {
            Text(
                text = label,
                fontSize = 16.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                textDecoration = if (completed) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            labelColor = if (completed) {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun ShoppingItemCard(
    item: ShoppingItem,
    isServerMode: Boolean,
    currentUserId: String,
    currentUserDisplayName: String,
    otherAuthorIds: List<String>,
    itemFontSizePt: Int,
    quantityFontSizePt: Int,
    highlightIndex: Int?,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit,
    onAuthorClick: () -> Unit
) {
    val currentOnToggle by rememberUpdatedState(onToggle)
    val currentOnDelete by rememberUpdatedState(onDelete)
    val entranceScale = remember { Animatable(if (highlightIndex != null) 0.88f else 1f) }
    val entranceAlpha = remember { Animatable(if (highlightIndex != null) 0f else 1f) }
    val glowAlpha = remember { Animatable(if (highlightIndex != null) 1f else 0f) }
    var isDeleting by remember { mutableStateOf(false) }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { target ->
            when (target) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    if (!isDeleting) {
                        currentOnToggle()
                        true
                    } else {
                        false
                    }
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    if (!isDeleting) {
                        isDeleting = true
                        currentOnDelete()
                        true
                    } else {
                        false
                    }
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    LaunchedEffect(item.id, item.checked) {
        isDeleting = false
        if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
            dismissState.snapTo(SwipeToDismissBoxValue.Settled)
        }
    }

    LaunchedEffect(highlightIndex) {
        if (highlightIndex != null) {
            delay((highlightIndex * 45L).coerceAtMost(450L))
            launch {
                entranceAlpha.animateTo(1f, tween(200))
            }
            launch {
                entranceScale.animateTo(
                    1f,
                    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                )
            }
            glowAlpha.animateTo(0f, tween(900))
        }
    }

    val containerColor by animateColorAsState(
        targetValue = if (item.checked) {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(250),
        label = "itemCardColor"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (item.checked) 0.65f else 1f,
        animationSpec = tween(220),
        label = "itemContentAlpha"
    )
    val checkIconScale by animateFloatAsState(
        targetValue = if (item.checked) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "checkIconScale"
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .graphicsLayer {
                scaleX = entranceScale.value
                scaleY = entranceScale.value
                alpha = entranceAlpha.value
            },
        enableDismissFromStartToEnd = !isDeleting,
        enableDismissFromEndToStart = !isDeleting,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            if (direction != SwipeToDismissBoxValue.Settled) {
                val isDeleteSwipe = direction == SwipeToDismissBoxValue.EndToStart
                val bgColor = when {
                    isDeleteSwipe -> MaterialTheme.colorScheme.errorContainer
                    item.checked -> MaterialTheme.colorScheme.secondaryContainer
                    else -> MaterialTheme.colorScheme.primaryContainer
                }
                val fgColor = when {
                    isDeleteSwipe -> MaterialTheme.colorScheme.onErrorContainer
                    item.checked -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                }
                val alignment = if (isDeleteSwipe) {
                    Alignment.CenterEnd
                } else {
                    Alignment.CenterStart
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(bgColor)
                        .padding(horizontal = 20.dp),
                    contentAlignment = alignment
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                isDeleteSwipe -> Icons.Default.DeleteOutline
                                item.checked -> Icons.Default.RadioButtonUnchecked
                                else -> Icons.Default.CheckCircle
                            },
                            contentDescription = null,
                            tint = fgColor
                        )
                        Text(
                            text = when {
                                isDeleteSwipe -> "Usuń"
                                item.checked -> "Przywróć"
                                else -> "Kupione"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = fgColor
                        )
                    }
                }
            }
        }
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .combinedClickable(
                    enabled = !isDeleting,
                    onClick = onEdit,
                    onLongClick = onLongClick
                ),
            shape = RoundedCornerShape(14.dp),
            border = when {
                glowAlpha.value > 0.02f -> BorderStroke(
                    1.5.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = glowAlpha.value)
                )
                LocalAppTheme.current == AppTheme.PAPER -> BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                )
                else -> null
            },
            colors = CardDefaults.cardColors(containerColor = containerColor)
        ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !isDeleting, onClick = onToggle),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (item.checked) {
                        Icons.Default.CheckCircle
                    } else {
                        Icons.Default.RadioButtonUnchecked
                    },
                    contentDescription = if (item.checked) {
                        "Oznacz jako niekupione"
                    } else {
                        "Oznacz jako kupione"
                    },
                    tint = if (item.checked) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier
                        .size(28.dp)
                        .graphicsLayer {
                            scaleX = checkIconScale
                            scaleY = checkIconScale
                        }
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer { alpha = contentAlpha }
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = itemFontSizePt.sp,
                        lineHeight = (itemFontSizePt + 6).sp,
                        fontWeight = if (item.checked) FontWeight.Normal else FontWeight.SemiBold,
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

                val leftParts = buildList {
                    if (!item.quantity.isNullOrBlank()) add(item.quantity)
                    if (isServerMode && item.pendingSync) add("czeka na sync")
                }

                if (leftParts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = leftParts.joinToString(" • "),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = quantityFontSizePt.sp,
                            lineHeight = (quantityFontSizePt + 5).sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = if (isServerMode && item.pendingSync) {
                            warningAccentColor()
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val authorLabel = when {
                !item.authorName.isNullOrBlank() -> item.authorName.trim()
                item.updatedByUserId == currentUserId && (isServerMode || otherAuthorIds.isNotEmpty()) ->
                    currentUserDisplayName.trim().ifEmpty { "Ja" }
                else -> null
            }
            if (authorLabel != null) {
                Spacer(modifier = Modifier.width(10.dp))
                val isLightBg = MaterialTheme.colorScheme.background.luminance() > 0.5f
                val pillColor = authorNickColor(
                    authorId = item.updatedByUserId,
                    currentUserId = currentUserId,
                    primaryColor = MaterialTheme.colorScheme.primary,
                    isLightBackground = isLightBg,
                    otherAuthorIds = otherAuthorIds
                )
                Surface(
                    modifier = Modifier
                        .widthIn(max = 104.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(enabled = !isDeleting, onClick = onAuthorClick),
                    shape = RoundedCornerShape(999.dp),
                    color = pillColor
                ) {
                    Text(
                        text = authorLabel,
                        color = contrastingOnColor(pillColor),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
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
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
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
    input: String,
    parsedQuantity: String?,
    suggestions: List<String>,
    onInputChange: (String) -> Unit,
    onSuggestionClick: (String) -> Unit,
    onSuggestionRemove: (String) -> Unit,
    onSubmit: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            if (suggestions.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(suggestions, key = { it }) { suggestion ->
                        InputChip(
                            selected = false,
                            onClick = { onSuggestionClick(suggestion) },
                            label = { Text(suggestion) },
                            trailingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .clickable { onSuggestionRemove(suggestion) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Usuń podpowiedź $suggestion",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = onInputChange,
                    placeholder = { Text("Dodaj produkt (np. 2 butle wody)...") },
                    supportingText = if (parsedQuantity != null) {
                        { Text("Ilość: $parsedQuantity") }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                    modifier = Modifier.weight(1f)
                )
                FilledIconButton(
                    onClick = onSubmit,
                    enabled = input.isNotBlank(),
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
private fun EmptyFilteredItemsPlaceholder(onResetFilter: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.FilterList,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Brak produktów dla wybranego filtra",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(onClick = onResetFilter) {
            Text("Pokaż wszystkie")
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
    checkboxLabel: String? = null,
    checkboxSubtitle: String? = null,
    initialChecked: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (String, Boolean) -> Unit
) {
    var value by remember { mutableStateOf(initialValue) }
    var checked by remember { mutableStateOf(initialChecked) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text(label) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (checkboxLabel != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { checked = !checked }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { checked = it }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = checkboxLabel,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (checkboxSubtitle != null) {
                                Text(
                                    text = checkboxSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(value, checked) },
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
private fun MoveItemDialog(
    item: ShoppingItem,
    otherLists: List<ShoppingListSummary>,
    onDismiss: () -> Unit,
    onMoveToList: (ShoppingListSummary) -> Unit,
    onCreateAndMove: (String, Boolean) -> Unit
) {
    var newListName by remember { mutableStateOf("") }
    var isPrivate by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Przenieś produkt") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val itemLabel = if (!item.quantity.isNullOrBlank()) {
                    "„${item.name}” (${item.quantity})"
                } else {
                    "„${item.name}”"
                }
                Text(
                    text = itemLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                if (otherLists.isNotEmpty()) {
                    Text(
                        text = "Wybierz listę docelową:",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        otherLists.forEach { target ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onMoveToList(target) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (target.isPrivate) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Lista prywatna",
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = target.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${target.uncheckedCount}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Brak innych list — utwórz nową poniżej.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                Text(
                    text = "Lub utwórz nową listę i przenieś:",
                    style = MaterialTheme.typography.labelLarge
                )
                OutlinedTextField(
                    value = newListName,
                    onValueChange = { newListName = it },
                    label = { Text("Nazwa nowej listy") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { isPrivate = !isPrivate }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isPrivate,
                        onCheckedChange = { isPrivate = it }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Lista prywatna",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreateAndMove(newListName, isPrivate) },
                enabled = newListName.isNotBlank()
            ) {
                Text("Utwórz i przenieś")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj")
            }
        }
    )
}
