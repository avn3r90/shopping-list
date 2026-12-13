package pl.shoplist.ui.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import pl.shoplist.data.local.AppMode
import pl.shoplist.data.local.SessionConfig
import pl.shoplist.data.local.SessionPreferences
import pl.shoplist.data.remote.ApiException
import pl.shoplist.data.remote.AuthRepository
import pl.shoplist.data.remote.dto.CreateInviteResponse
import pl.shoplist.data.repository.ShoppingRepository
import pl.shoplist.data.sync.SyncEngine
import pl.shoplist.data.sync.SyncResult
import pl.shoplist.data.sync.SyncScheduler
import pl.shoplist.data.sync.SyncStatus
import pl.shoplist.data.sync.WebSocketSyncManager
import pl.shoplist.data.sync.WsConnectionState
import pl.shoplist.domain.model.ShoppingItem
import pl.shoplist.domain.model.ShoppingListSummary
import pl.shoplist.domain.model.sortedCompletedLast
import pl.shoplist.notifications.FcmTokenManager
import pl.shoplist.notifications.NotificationHelper
import pl.shoplist.notifications.NotificationMode
import pl.shoplist.notifications.NotificationSound

data class ShoppingListsUiState(
    val lists: List<ShoppingListSummary> = emptyList(),
    val selectedListId: String? = null,
    val uncheckedItems: List<ShoppingItem> = emptyList(),
    val checkedItems: List<ShoppingItem> = emptyList(),
    val pendingMutationsCount: Int = 0,
    val session: SessionConfig = SessionConfig(),
    val syncStatus: SyncStatus = SyncStatus.Idle,
    val wsState: WsConnectionState = WsConnectionState.DISCONNECTED,
    val lastSyncedVersion: Long = 0L,
    val lastSyncAt: String? = null,
    val frequentItemNames: List<String> = emptyList(),
    val isLoading: Boolean = true
) {
    val selectedList: ShoppingListSummary?
        get() = lists.firstOrNull { it.id == selectedListId } ?: lists.firstOrNull()
}

sealed interface ShoppingUiEvent {
    data class ItemDeleted(val itemId: String, val itemName: String) : ShoppingUiEvent
    data class Message(val text: String) : ShoppingUiEvent
    data class InviteCreated(val invite: CreateInviteResponse) : ShoppingUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class ShoppingListsViewModel(
    private val repository: ShoppingRepository,
    private val sessionPreferences: SessionPreferences,
    private val authRepository: AuthRepository,
    private val syncEngine: SyncEngine,
    private val syncScheduler: SyncScheduler,
    private val webSocketSyncManager: WebSocketSyncManager,
    private val fcmTokenManager: FcmTokenManager,
    private val notificationHelper: NotificationHelper
) : ViewModel() {

    private val selectedListIdFlow = MutableStateFlow(sessionPreferences.state.value.activeListId)
    private val _events = MutableSharedFlow<ShoppingUiEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val listsFlow = repository.observeLists().map { it.sortedCompletedLast() }

    init {
        viewModelScope.launch {
            while (isActive) {
                if (sessionPreferences.state.value.appMode == AppMode.LOCAL_ONLY) {
                    repository.cleanupExpiredLocalLists()
                }
                delay(LOCAL_CLEANUP_INTERVAL_MS)
            }
        }
    }

    private val resolvedSelectedIdFlow = combine(listsFlow, selectedListIdFlow) { lists, selectedId ->
        when {
            lists.isEmpty() -> null
            selectedId != null && lists.any { it.id == selectedId } -> selectedId
            else -> lists.first().id
        }
    }

    private val itemsForSelectedFlow = resolvedSelectedIdFlow.flatMapLatest { listId ->
        if (listId == null) flowOf(emptyList()) else repository.observeItems(listId)
    }

    private val syncMetaFlow = combine(
        syncEngine.status,
        webSocketSyncManager.connectionState,
        syncEngine.observeSyncState()
    ) { status, wsState, syncEntity ->
        Triple(status, wsState, syncEntity)
    }

    val uiState: StateFlow<ShoppingListsUiState> = combine(
        listsFlow,
        resolvedSelectedIdFlow,
        itemsForSelectedFlow,
        repository.observePendingMutationCount(),
        sessionPreferences.state,
        syncMetaFlow,
        repository.observeFrequentItemNames()
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val lists = values[0] as List<ShoppingListSummary>
        val selectedId = values[1] as String?
        @Suppress("UNCHECKED_CAST")
        val items = values[2] as List<ShoppingItem>
        val pendingCount = values[3] as Int
        val session = values[4] as SessionConfig
        @Suppress("UNCHECKED_CAST")
        val syncMeta = values[5] as Triple<SyncStatus, WsConnectionState, pl.shoplist.data.local.entity.SyncStateEntity?>
        @Suppress("UNCHECKED_CAST")
        val frequentNames = values[6] as List<String>

        ShoppingListsUiState(
            lists = lists,
            selectedListId = selectedId,
            uncheckedItems = items.filter { !it.checked },
            checkedItems = items.filter { it.checked },
            pendingMutationsCount = pendingCount,
            session = session,
            syncStatus = syncMeta.first,
            wsState = syncMeta.second,
            lastSyncedVersion = syncMeta.third?.lastSyncedVersion ?: 0L,
            lastSyncAt = syncMeta.third?.lastSyncAt,
            frequentItemNames = frequentNames,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ShoppingListsUiState()
    )

    fun chooseLocalOnlyMode() {
        viewModelScope.launch {
            sessionPreferences.selectLocalOnlyMode()
            repository.cleanupExpiredLocalLists()
            syncEngine.refreshStatusForMode()
            webSocketSyncManager.onSessionChanged()
        }
    }

    fun setAppTheme(theme: pl.shoplist.ui.theme.AppTheme) {
        sessionPreferences.setAppTheme(theme)
    }

    fun setFontSizePt(fontSizePt: Int) {
        sessionPreferences.setFontSizePt(fontSizePt)
    }

    fun setItemFontSizePt(fontSizePt: Int) {
        sessionPreferences.setItemFontSizePt(fontSizePt)
    }

    fun setQuantityFontSizePt(fontSizePt: Int) {
        sessionPreferences.setQuantityFontSizePt(fontSizePt)
    }

    fun setSmartStoreSortEnabled(enabled: Boolean) {
        sessionPreferences.setSmartStoreSortEnabled(enabled)
    }

    fun clearLearnedRouteOrder() {
        viewModelScope.launch {
            repository.clearLearnedRouteOrder()
        }
    }

    fun setRecipeSiteEnabled(site: pl.shoplist.data.recipes.RecipeSite, enabled: Boolean) {
        sessionPreferences.setRecipeSiteEnabled(site, enabled)
    }

    fun setCustomThemeColors(colors: pl.shoplist.ui.theme.CustomThemeColors) {
        sessionPreferences.setCustomThemeColors(colors, selectCustomTheme = true)
    }

    fun setNotificationMode(mode: NotificationMode) {
        sessionPreferences.setNotificationMode(mode)
    }

    fun setNotificationSound(sound: NotificationSound) {
        sessionPreferences.setNotificationSound(sound)
    }

    fun reopenOnboardingWizard() {
        viewModelScope.launch {
            webSocketSyncManager.disconnect()
            syncScheduler.cancelPeriodicBackgroundSync()
            sessionPreferences.resetModeToUnselected()
            syncEngine.refreshStatusForMode()
        }
    }

    fun switchToLocalOnlyMode() {
        viewModelScope.launch {
            webSocketSyncManager.disconnect()
            syncScheduler.cancelPeriodicBackgroundSync()
            fcmTokenManager.unregisterFromServer()
            sessionPreferences.clearAuthAndSelectMode(AppMode.LOCAL_ONLY)
            repository.cleanupExpiredLocalLists()
            syncEngine.refreshStatusForMode()
            _events.emit(ShoppingUiEvent.Message("Przełączono na tryb lokalny (bez serwera)"))
        }
    }

    fun isFirebaseConfigured(): Boolean = fcmTokenManager.isFirebaseConfigured()

    fun hasNotificationPermission(): Boolean = notificationHelper.hasNotificationPermission()

    fun sendTestNotification() {
        viewModelScope.launch {
            val sent = notificationHelper.sendTestNotification()
            val msg = if (sent) {
                "Wysłano testowe powiadomienie"
            } else {
                "Nadaj najpierw uprawnienie do powiadomień"
            }
            _events.emit(ShoppingUiEvent.Message(msg))
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            when (val res = syncEngine.syncNow()) {
                is SyncResult.Success -> {
                    _events.emit(ShoppingUiEvent.Message("Zsynchronizowano (v${res.version})"))
                }
                is SyncResult.RetryableFailure -> {
                    syncScheduler.enqueueWorkManagerSync()
                    _events.emit(ShoppingUiEvent.Message(res.message))
                }
                is SyncResult.PermanentFailure -> {
                    _events.emit(ShoppingUiEvent.Message(res.message))
                }
            }
        }
    }

    fun createInvite() {
        viewModelScope.launch {
            try {
                val res = authRepository.createInvite()
                _events.emit(ShoppingUiEvent.InviteCreated(res))
            } catch (e: ApiException) {
                _events.emit(ShoppingUiEvent.Message("Nie udało się utworzyć zaproszenia: ${e.message}"))
            } catch (e: Exception) {
                _events.emit(ShoppingUiEvent.Message("Błąd sieci: ${e.localizedMessage ?: "nieznany"}"))
            }
        }
    }

    fun selectList(listId: String) {
        selectedListIdFlow.value = listId
        sessionPreferences.setActiveListId(listId)
    }

    fun createList(name: String, isPrivate: Boolean = false) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val id = repository.createList(clean, isPrivate)
            selectList(id)
        }
    }

    fun renameCurrentList(newName: String) {
        val listId = uiState.value.selectedList?.id ?: return
        val clean = newName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.renameList(listId, clean)
        }
    }

    fun toggleCurrentListPinned() {
        val list = uiState.value.selectedList ?: return
        if (list.isDefaultList) return
        viewModelScope.launch {
            val pinned = repository.toggleListPinned(list.id)
            val msg = if (pinned) {
                "Przypięto listę „${list.name}” (nie zniknie automatycznie)"
            } else {
                "Odpięto listę „${list.name}”"
            }
            _events.emit(ShoppingUiEvent.Message(msg))
        }
    }

    fun deleteCurrentList() {
        val list = uiState.value.selectedList ?: return
        if (list.isDefaultList) return
        viewModelScope.launch {
            repository.deleteList(list.id)
            _events.emit(ShoppingUiEvent.Message("Usunięto listę „${list.name}”"))
        }
    }

    fun addItem(name: String, quantity: String?) {
        val listId = uiState.value.selectedList?.id ?: return
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            repository.addItem(listId, cleanName, quantity)
        }
    }

    fun updateItem(itemId: String, name: String, quantity: String?) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            repository.updateItem(itemId, cleanName, quantity)
        }
    }

    fun toggleItemChecked(itemId: String) {
        viewModelScope.launch {
            repository.toggleItemChecked(itemId)
        }
    }

    fun deleteItem(item: ShoppingItem) {
        viewModelScope.launch {
            repository.deleteItem(item.id)
            _events.emit(ShoppingUiEvent.ItemDeleted(item.id, item.name))
        }
    }

    fun moveItemToList(item: ShoppingItem, targetList: ShoppingListSummary) {
        if (item.listId == targetList.id) return
        viewModelScope.launch {
            repository.moveItemToList(item.id, targetList.id)
            _events.emit(ShoppingUiEvent.Message("Przeniesiono „${item.name}” na listę „${targetList.name}”"))
        }
    }

    fun createListAndMoveItem(item: ShoppingItem, listName: String, isPrivate: Boolean = false) {
        val clean = listName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val newListId = repository.createList(clean, isPrivate)
            repository.moveItemToList(item.id, newListId)
            _events.emit(ShoppingUiEvent.Message("Utworzono listę „$clean” i przeniesiono „${item.name}”"))
        }
    }

    fun restoreItem(itemId: String) {
        viewModelScope.launch {
            repository.restoreItem(itemId)
        }
    }

    fun clearCheckedItems() {
        val listId = uiState.value.selectedList?.id ?: return
        viewModelScope.launch {
            val count = repository.clearCheckedItems(listId)
            if (count > 0) {
                _events.emit(ShoppingUiEvent.Message("Usunięto kupione pozycje ($count)"))
            }
        }
    }

    fun removeFrequentSuggestion(name: String) {
        viewModelScope.launch {
            repository.removeFrequentItemSuggestion(name)
        }
    }

    fun loadSampleLocalData() {
        viewModelScope.launch {
            repository.resetMockData()
            _events.emit(ShoppingUiEvent.Message("Wczytano przykładowe listy do Room"))
        }
    }

    class Factory(
        private val repository: ShoppingRepository,
        private val sessionPreferences: SessionPreferences,
        private val authRepository: AuthRepository,
        private val syncEngine: SyncEngine,
        private val syncScheduler: SyncScheduler,
        private val webSocketSyncManager: WebSocketSyncManager,
        private val fcmTokenManager: FcmTokenManager,
        private val notificationHelper: NotificationHelper
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ShoppingListsViewModel(
                repository = repository,
                sessionPreferences = sessionPreferences,
                authRepository = authRepository,
                syncEngine = syncEngine,
                syncScheduler = syncScheduler,
                webSocketSyncManager = webSocketSyncManager,
                fcmTokenManager = fcmTokenManager,
                notificationHelper = notificationHelper
            ) as T
        }
    }

    companion object {
        private const val LOCAL_CLEANUP_INTERVAL_MS = 5 * 60_000L
    }
}
