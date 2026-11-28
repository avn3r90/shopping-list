package pl.shoplist.ui.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.shoplist.data.recipes.RecipeDetail
import pl.shoplist.data.recipes.RecipeRepository
import pl.shoplist.data.recipes.RecipeScaler
import pl.shoplist.data.recipes.RecipeSearchResult
import pl.shoplist.data.recipes.RecipeSite
import pl.shoplist.data.repository.ShoppingRepository
import pl.shoplist.domain.model.ShoppingListSummary

data class RecipeIngredientSelection(
    val index: Int,
    val selected: Boolean
)

data class RecipesUiState(
    val searchQuery: String = "",
    val filterSite: RecipeSite? = null,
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
    val isAddingItems: Boolean = false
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

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(searchQuery = value, searchError = null) }
    }

    fun onFilterSiteChange(site: RecipeSite?) {
        _uiState.update { it.copy(filterSite = site) }
        if (_uiState.value.searchQuery.isNotBlank()) {
            search()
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
        val site = _uiState.value.filterSite
        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true, searchError = null) }
            try {
                val results = recipeRepository.searchRecipes(q, site)
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        hasSearched = true,
                        searchResults = results,
                        searchError = if (results.isEmpty()) "Brak wyników dla „$q”" else null
                    )
                }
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
                    targetListId = defaultListId ?: it.targetListId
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
                detailError = null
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

    fun addSelectedToList(availableLists: List<ShoppingListSummary>) {
        val state = _uiState.value
        val recipe = state.activeRecipe ?: return
        val list = availableLists.firstOrNull { it.id == state.targetListId }
            ?: availableLists.firstOrNull()

        val selected = recipe.ingredients.filterIndexed { idx, _ -> idx in state.selectedIndices }
        if (selected.isEmpty()) {
            viewModelScope.launch {
                _events.emit(RecipesEvent.ErrorMessage("Zaznacz przynajmniej jeden składnik"))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isAddingItems = true) }
            try {
                val targetId = list?.id ?: shoppingRepository.createList("Zakupy codzienne")
                val targetName = list?.name ?: "Zakupy codzienne"

                val pairs = selected.map { ing ->
                    val scaledQty = RecipeScaler.formatScaledQuantity(ing, state.scale)
                    ing.name to scaledQty
                }
                val added = shoppingRepository.addItemsBatch(targetId, pairs)
                _uiState.update { it.copy(isAddingItems = false) }
                _events.emit(RecipesEvent.ItemsAdded(added, targetName))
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
