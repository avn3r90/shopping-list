package pl.shoplist.ui.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.shoplist.data.recipes.MergeAnalysis
import pl.shoplist.data.recipes.PendingRecipeIngredient
import pl.shoplist.data.recipes.RecipeDetail
import pl.shoplist.data.recipes.RecipeMergeConflict
import pl.shoplist.data.recipes.RecipeMergePlanner
import pl.shoplist.data.recipes.RecipeRepository
import pl.shoplist.data.recipes.RecipeScaler
import pl.shoplist.data.recipes.RecipeSearchResult
import pl.shoplist.data.recipes.RecipeSite
import pl.shoplist.data.repository.ShoppingRepository
import pl.shoplist.domain.model.DEFAULT_SHOPPING_LIST_NAME
import pl.shoplist.domain.model.ShoppingListSummary

data class RecipeTargetChoice(
    val existingListId: String?,
    val existingListName: String?,
    val createNewList: Boolean,
    val newListName: String,
    val newListPrivate: Boolean
)

data class PendingMergeDialogState(
    val targetListId: String?,
    val targetListName: String,
    val createNewList: Boolean,
    val newListPrivate: Boolean,
    val analysis: MergeAnalysis,
    val conflicts: List<RecipeMergeConflict>
)

data class RecipesUiState(
    val searchQuery: String = "",
    val filterSite: RecipeSite? = null,
    val enabledRecipeSites: Set<RecipeSite> = RecipeSite.entries.toSet(),
    val isSearching: Boolean = false,
    val searchError: String? = null,
    val hasSearched: Boolean = false,
    val searchResults: List<RecipeSearchResult> = emptyList(),
    val directUrlInput: String = "",

    val isLoadingDetail: Boolean = false,
    val detailError: String? = null,
    val activeRecipe: RecipeDetail? = null,
    val activeTabIndex: Int = 0, // 0 = Podgląd, 1 = Składniki
    val scale: Double = 1.0,
    val customScaleText: String = "",
    val selectedIndices: Set<Int> = emptySet(),
    val targetListId: String? = null,
    val isAddingItems: Boolean = false,
    val showTargetListDialog: Boolean = false,
    val pendingMergeState: PendingMergeDialogState? = null
)

sealed interface RecipesEvent {
    data class ItemsAdded(val count: Int, val listName: String) : RecipesEvent
    data class ErrorMessage(val message: String) : RecipesEvent
}

class RecipesViewModel(
    private val recipeRepository: RecipeRepository,
    private val shoppingRepository: ShoppingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecipesUiState())
    val uiState: StateFlow<RecipesUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<RecipesEvent>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            recipeRepository.observeEnabledRecipeSites().collect { enabled ->
                _uiState.update { state ->
                    val nextFilter = if (state.filterSite != null && state.filterSite !in enabled) {
                        null
                    } else {
                        state.filterSite
                    }
                    state.copy(
                        enabledRecipeSites = enabled,
                        filterSite = nextFilter
                    )
                }
            }
        }
    }

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(searchQuery = value, searchError = null) }
        val trimmed = value.trim()
        searchJob?.cancel()
        if (trimmed.isEmpty()) {
            val activeSite = _uiState.value.filterSite
            if (activeSite != null) {
                launchLatestBySite(activeSite)
            } else {
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        hasSearched = false,
                        searchResults = emptyList(),
                        searchError = null
                    )
                }
            }
            return
        }
        if (trimmed.length >= MIN_LIVE_SEARCH_CHARS) {
            launchSearch(query = trimmed, debounceMillis = LIVE_SEARCH_DEBOUNCE_MS)
        }
    }

    fun onFilterSiteChange(site: RecipeSite?) {
        _uiState.update { it.copy(filterSite = site) }
        val trimmed = _uiState.value.searchQuery.trim()
        searchJob?.cancel()
        if (trimmed.isNotEmpty()) {
            launchSearch(query = trimmed, debounceMillis = 0L)
        } else if (site != null) {
            launchLatestBySite(site)
        } else {
            _uiState.update {
                it.copy(
                    isSearching = false,
                    hasSearched = false,
                    searchResults = emptyList(),
                    searchError = null
                )
            }
        }
    }

    fun onDirectUrlChange(value: String) {
        _uiState.update { it.copy(directUrlInput = value, searchError = null) }
    }

    fun search() {
        val q = _uiState.value.searchQuery.trim()
        if (q.isEmpty()) {
            _uiState.update { it.copy(searchError = "Wpisz nazwę potrawy lub składnika") }
            return
        }
        searchJob?.cancel()
        launchSearch(query = q, debounceMillis = 0L)
    }

    private fun launchLatestBySite(site: RecipeSite) {
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true, searchError = null) }
            try {
                val results = recipeRepository.fetchLatestRecipes(site)
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        hasSearched = true,
                        searchResults = results,
                        searchError = if (results.isEmpty()) "Brak najnowszych przepisów dla ${site.displayName}" else null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        hasSearched = true,
                        searchError = e.localizedMessage ?: "Błąd pobierania najnowszych przepisów"
                    )
                }
            }
        }
    }

    private fun launchSearch(query: String, debounceMillis: Long) {
        val site = _uiState.value.filterSite
        searchJob = viewModelScope.launch {
            if (debounceMillis > 0L) {
                delay(debounceMillis)
            }
            _uiState.update { it.copy(isSearching = true, searchError = null) }
            try {
                val results = recipeRepository.searchRecipes(query, site)
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        hasSearched = true,
                        searchResults = results,
                        searchError = if (results.isEmpty()) "Brak wyników dla „$query”" else null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        hasSearched = true,
                        searchError = e.localizedMessage ?: "Błąd wyszukiwania przepisów"
                    )
                }
            }
        }
    }

    private companion object {
        const val MIN_LIVE_SEARCH_CHARS = 2
        const val LIVE_SEARCH_DEBOUNCE_MS = 350L
    }

    fun openRecipe(
        url: String,
        defaultListId: String?,
        openOnIngredientsTab: Boolean = false
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingDetail = true,
                    detailError = null,
                    activeRecipe = null,
                    activeTabIndex = if (openOnIngredientsTab) 1 else 0,
                    scale = 1.0,
                    customScaleText = "",
                    targetListId = defaultListId ?: it.targetListId,
                    showTargetListDialog = false,
                    pendingMergeState = null
                )
            }
            try {
                val detail = recipeRepository.loadRecipeDetail(url)
                val initialSelected = detail.ingredients.indices
                    .filter { idx -> !detail.ingredients[idx].optional }
                    .toSet()
                _uiState.update {
                    it.copy(
                        isLoadingDetail = false,
                        activeRecipe = detail,
                        selectedIndices = initialSelected,
                        targetListId = defaultListId ?: it.targetListId
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingDetail = false,
                        detailError = e.localizedMessage ?: "Nie udało się pobrać przepisu"
                    )
                }
            }
        }
    }

    fun closeRecipeDetail() {
        _uiState.update {
            it.copy(
                activeRecipe = null,
                isLoadingDetail = false,
                detailError = null,
                showTargetListDialog = false,
                pendingMergeState = null
            )
        }
    }

    fun setTabIndex(index: Int) {
        _uiState.update { it.copy(activeTabIndex = index) }
    }

    fun setScalePreset(scale: Double) {
        _uiState.update { it.copy(scale = scale, customScaleText = "") }
    }

    fun applyCustomScale(rawInput: String) {
        val parsed = rawInput.trim().replace(',', '.').toDoubleOrNull()
        if (parsed == null || parsed < 0.1 || parsed > 50.0) {
            viewModelScope.launch {
                _events.emit(RecipesEvent.ErrorMessage("Podaj poprawny mnożnik od 0,1 do 50"))
            }
            return
        }
        _uiState.update { it.copy(scale = parsed, customScaleText = rawInput.trim()) }
    }

    fun toggleIngredient(index: Int) {
        _uiState.update { state ->
            val next = if (index in state.selectedIndices) {
                state.selectedIndices - index
            } else {
                state.selectedIndices + index
            }
            state.copy(selectedIndices = next)
        }
    }

    fun selectAllIngredients() {
        val count = _uiState.value.activeRecipe?.ingredients?.size ?: return
        _uiState.update { it.copy(selectedIndices = (0 until count).toSet()) }
    }

    fun selectOnlyRequiredIngredients() {
        val ings = _uiState.value.activeRecipe?.ingredients ?: return
        val required = ings.indices.filter { !ings[it].optional }.toSet()
        _uiState.update { it.copy(selectedIndices = required) }
    }

    fun selectTargetList(listId: String) {
        _uiState.update { it.copy(targetListId = listId) }
    }

    fun requestAddSelected(availableLists: List<ShoppingListSummary>) {
        val state = _uiState.value
        val recipe = state.activeRecipe ?: return
        val hasSelected = recipe.ingredients.indices.any { it in state.selectedIndices }
        if (!hasSelected) {
            viewModelScope.launch {
                _events.emit(RecipesEvent.ErrorMessage("Zaznacz przynajmniej jeden składnik"))
            }
            return
        }

        if (availableLists.isEmpty()) {
            val defaultName = recipe.title.trim().take(80).ifEmpty { DEFAULT_SHOPPING_LIST_NAME }
            confirmTargetListChoice(
                RecipeTargetChoice(
                    existingListId = null,
                    existingListName = null,
                    createNewList = true,
                    newListName = defaultName,
                    newListPrivate = false
                )
            )
            return
        }

        _uiState.update { it.copy(showTargetListDialog = true) }
    }

    fun dismissTargetListDialog() {
        _uiState.update { it.copy(showTargetListDialog = false) }
    }

    fun confirmTargetListChoice(choice: RecipeTargetChoice) {
        val state = _uiState.value
        val recipe = state.activeRecipe ?: return
        val incoming = recipe.ingredients.mapIndexedNotNull { idx, ing ->
            if (idx !in state.selectedIndices) {
                null
            } else {
                PendingRecipeIngredient(
                    index = idx,
                    name = ing.name,
                    quantity = RecipeScaler.formatScaledQuantity(ing, state.scale)
                )
            }
        }
        if (incoming.isEmpty()) return

        _uiState.update { it.copy(showTargetListDialog = false) }

        viewModelScope.launch {
            _uiState.update { it.copy(isAddingItems = true) }
            try {
                val targetName = if (choice.createNewList) {
                    choice.newListName.trim().take(80).ifEmpty { DEFAULT_SHOPPING_LIST_NAME }
                } else {
                    choice.existingListName ?: DEFAULT_SHOPPING_LIST_NAME
                }

                val existingItems = if (!choice.createNewList && choice.existingListId != null) {
                    shoppingRepository.getUncheckedItems(choice.existingListId)
                } else {
                    emptyList()
                }

                val analysis = RecipeMergePlanner.analyze(existingItems, incoming)
                if (analysis.conflicts.isNotEmpty()) {
                    _uiState.update {
                        it.copy(
                            isAddingItems = false,
                            pendingMergeState = PendingMergeDialogState(
                                targetListId = if (choice.createNewList) null else choice.existingListId,
                                targetListName = targetName,
                                createNewList = choice.createNewList,
                                newListPrivate = choice.newListPrivate,
                                analysis = analysis,
                                conflicts = analysis.conflicts
                            )
                        )
                    }
                    return@launch
                }

                val listId = if (choice.createNewList || choice.existingListId == null) {
                    shoppingRepository.createList(targetName, isPrivate = choice.newListPrivate)
                } else {
                    choice.existingListId
                }
                val added = shoppingRepository.addItemsBatch(
                    listId,
                    analysis.nonConflicting.map { it.name to it.quantity }
                )
                _uiState.update { it.copy(isAddingItems = false, targetListId = listId) }
                _events.emit(RecipesEvent.ItemsAdded(added, targetName))
            } catch (e: Exception) {
                _uiState.update { it.copy(isAddingItems = false) }
                _events.emit(
                    RecipesEvent.ErrorMessage(e.localizedMessage ?: "Nie udało się dodać składników")
                )
            }
        }
    }

    fun dismissMergeDialog() {
        _uiState.update { it.copy(pendingMergeState = null) }
    }

    fun updateMergeConflictDecision(conflictId: String, merge: Boolean? = null, mergedQuantity: String? = null) {
        _uiState.update { state ->
            val current = state.pendingMergeState ?: return@update state
            val updated = current.conflicts.map { conflict ->
                if (conflict.conflictId != conflictId) {
                    conflict
                } else {
                    conflict.copy(
                        merge = merge ?: conflict.merge,
                        mergedQuantity = mergedQuantity ?: conflict.mergedQuantity
                    )
                }
            }
            state.copy(pendingMergeState = current.copy(conflicts = updated))
        }
    }

    fun confirmMergeAndAdd() {
        val pending = _uiState.value.pendingMergeState ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isAddingItems = true, pendingMergeState = null) }
            try {
                val listId = if (pending.createNewList || pending.targetListId == null) {
                    shoppingRepository.createList(
                        name = pending.targetListName,
                        isPrivate = pending.newListPrivate
                    )
                } else {
                    pending.targetListId
                }

                val resolved = RecipeMergePlanner.resolve(pending.analysis, pending.conflicts)
                for ((itemId, itemName, qty) in resolved.updatesExisting) {
                    shoppingRepository.updateItem(itemId, itemName, qty)
                }
                val inserted = if (resolved.itemsToInsert.isNotEmpty()) {
                    shoppingRepository.addItemsBatch(listId, resolved.itemsToInsert)
                } else {
                    0
                }
                val mergedCount = pending.conflicts.count { it.merge }
                val totalAffected = inserted + mergedCount

                _uiState.update { it.copy(isAddingItems = false, targetListId = listId) }
                _events.emit(RecipesEvent.ItemsAdded(totalAffected, pending.targetListName))
            } catch (e: Exception) {
                _uiState.update { it.copy(isAddingItems = false) }
                _events.emit(
                    RecipesEvent.ErrorMessage(e.localizedMessage ?: "Nie udało się dodać składników")
                )
            }
        }
    }

    class Factory(
        private val recipeRepository: RecipeRepository,
        private val shoppingRepository: ShoppingRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RecipesViewModel(recipeRepository, shoppingRepository) as T
        }
    }
}
