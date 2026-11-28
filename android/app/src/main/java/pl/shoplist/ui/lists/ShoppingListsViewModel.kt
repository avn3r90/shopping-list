package pl.shoplist.ui.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.shoplist.data.local.SessionConfig
import pl.shoplist.data.local.SessionPreferences
import pl.shoplist.data.repository.ShoppingRepository
import pl.shoplist.domain.model.ShoppingItem
import pl.shoplist.domain.model.ShoppingListSummary

data class ShoppingListsUiState(
    val lists: List<ShoppingListSummary> = emptyList(),
    val selectedListId: String? = null,
    val uncheckedItems: List<ShoppingItem> = emptyList(),
    val checkedItems: List<ShoppingItem> = emptyList(),
    val pendingMutationsCount: Int = 0,
    val session: SessionConfig = SessionConfig(),
    val isLoading: Boolean = true
) {
    val selectedList: ShoppingListSummary?
        get() = lists.firstOrNull { it.id == selectedListId } ?: lists.firstOrNull()
}

sealed interface ShoppingUiEvent {
    data class ItemDeleted(val itemId: String, val itemName: String) : ShoppingUiEvent
    data class Message(val text: String) : ShoppingUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class ShoppingListsViewModel(
    private val repository: ShoppingRepository,
    private val sessionPreferences: SessionPreferences
) : ViewModel() {

    private val selectedListIdFlow = MutableStateFlow(sessionPreferences.state.value.activeListId)
    private val _events = MutableSharedFlow<ShoppingUiEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val listsFlow = repository.observeLists()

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

    val uiState: StateFlow<ShoppingListsUiState> = combine(
        listsFlow,
        resolvedSelectedIdFlow,
        itemsForSelectedFlow,
        repository.observePendingMutationCount(),
        sessionPreferences.state
    ) { lists, selectedId, items, pendingCount, session ->
        ShoppingListsUiState(
            lists = lists,
            selectedListId = selectedId,
            uncheckedItems = items.filter { !it.checked },
            checkedItems = items.filter { it.checked },
            pendingMutationsCount = pendingCount,
            session = session,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ShoppingListsUiState()
    )

    fun selectList(listId: String) {
        selectedListIdFlow.value = listId
        sessionPreferences.setActiveListId(listId)
    }

    fun createList(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val id = repository.createList(clean)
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

    fun deleteCurrentList() {
        val list = uiState.value.selectedList ?: return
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

    fun updateServerUrl(url: String) {
        if (url.isBlank()) return
        sessionPreferences.updateServerUrl(url)
        viewModelScope.launch {
            _events.emit(ShoppingUiEvent.Message("Zapisano adres serwera"))
        }
    }

    fun resetMockData() {
        viewModelScope.launch {
            repository.resetMockData()
            _events.emit(ShoppingUiEvent.Message("Przywrócono przykładowe dane w Room"))
        }
    }

    class Factory(
        private val repository: ShoppingRepository,
        private val sessionPreferences: SessionPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ShoppingListsViewModel(repository, sessionPreferences) as T
        }
    }
}
