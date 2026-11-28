package pl.shoplist.ui.recipes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import pl.shoplist.data.recipes.RecipeDetail
import pl.shoplist.data.recipes.RecipeIngredient
import pl.shoplist.data.recipes.RecipeScaler
import pl.shoplist.data.recipes.RecipeSearchResult
import pl.shoplist.data.recipes.RecipeSite
import pl.shoplist.domain.model.ShoppingListSummary
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeSearchScreen(
    viewModel: RecipesViewModel,
    defaultListId: String?,
    onBack: () -> Unit,
    onOpenDetail: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDirectLinkDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is RecipesEvent.ErrorMessage) {
                snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć")
                    }
                },
                title = { Text("Szukaj przepisów") },
                actions = {
                    IconButton(onClick = { showDirectLinkDialog = true }) {
                        Icon(Icons.Default.Link, contentDescription = "Wklej link do przepisu")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::onQueryChange,
                    placeholder = { Text("np. zupa dyniowa, pomidorowa...") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { viewModel.search() }),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = viewModel::search,
                    enabled = !state.isSearching,
                    modifier = Modifier.height(54.dp)
                ) {
                    Icon(Icons.Default.Search, contentDescription = "Szukaj")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = state.filterSite == null,
                        onClick = { viewModel.onFilterSiteChange(null) },
                        label = { Text("Oba serwisy") }
                    )
                }
                items(RecipeSite.entries) { site ->
                    val siteColor = siteAccentColor(site)
                    FilterChip(
                        selected = state.filterSite == site,
                        onClick = { viewModel.onFilterSiteChange(site) },
                        label = { Text(site.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = siteColor,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when {
                state.isSearching -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Przeszukuję aniagotuje.pl i jadlonomia.com...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                state.searchError != null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text(
                                text = state.searchError!!,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(onClick = { showDirectLinkDialog = true }) {
                                Text("Lub wklej adres przepisu ręcznie")
                            }
                        }
                    }
                }

                !state.hasSearched -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(52.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Wyszukaj przepis z AniaGotuje lub Jadłonomii",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Najpierw podejrzysz przepis i przygotowanie, a potem wybierzesz składniki na listę zakupów.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            OutlinedButton(onClick = { showDirectLinkDialog = true }) {
                                Icon(Icons.Default.Link, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Wklej link do przepisu")
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.searchResults, key = { it.url }) { result ->
                            RecipeSearchResultCard(
                                result = result,
                                onClick = {
                                    viewModel.openRecipe(
                                        url = result.url,
                                        defaultListId = defaultListId,
                                        openOnIngredientsTab = false
                                    )
                                    onOpenDetail(result.url)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDirectLinkDialog) {
        AlertDialog(
            onDismissRequest = { showDirectLinkDialog = false },
            title = { Text("Wklej link do przepisu") },
            text = {
                OutlinedTextField(
                    value = state.directUrlInput,
                    onValueChange = viewModel::onDirectUrlChange,
                    label = { Text("Adres z aniagotuje.pl lub jadlonomia.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = state.directUrlInput.isNotBlank(),
                    onClick = {
                        val url = state.directUrlInput.trim()
                        showDirectLinkDialog = false
                        viewModel.openRecipe(
                            url = url,
                            defaultListId = defaultListId,
                            openOnIngredientsTab = false
                        )
                        onOpenDetail(url)
                    }
                ) {
                    Text("Otwórz")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDirectLinkDialog = false }) {
                    Text("Anuluj")
                }
            }
        )
    }
}

private fun siteAccentColor(site: RecipeSite): Color = when (site) {
    RecipeSite.ANIA_GOTUJE -> Color(0xFF1B8A4B)
    RecipeSite.JADLONOMIA -> Color(0xFFE06B14)
}

@Composable
private fun RecipeSearchResultCard(
    result: RecipeSearchResult,
    onClick: () -> Unit
) {
    val siteColor = siteAccentColor(result.site)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, siteColor.copy(alpha = 0.65f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!result.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = result.imageUrl,
                    contentDescription = result.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(112.dp)
                        .clip(RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .clip(RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = siteColor,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = siteColor,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = result.site.displayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = result.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeDetailScreen(
    viewModel: RecipesViewModel,
    availableLists: List<ShoppingListSummary>,
    onBack: () -> Unit,
    onAddedAndDone: (count: Int, listName: String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showCustomScaleDialog by remember { mutableStateOf(false) }
    var addedOverlayText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is RecipesEvent.ItemsAdded -> {
                    addedOverlayText = "Dodano ${event.count} składników!"
                    delay(550L)
                    addedOverlayText = null
                    onAddedAndDone(event.count, event.listName)
                }
                is RecipesEvent.ErrorMessage -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = state.activeRecipe?.title ?: "Podgląd przepisu",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        state.activeRecipe?.let { rec ->
                            val servingsLabel = rec.servings?.let {
                                " • bazowo ${RecipeScaler.formatPolishNumber(it)} porcji"
                            }.orEmpty()
                            Text(
                                text = "${rec.site.displayName}$servingsLabel",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = siteAccentColor(rec.site)
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            val recipe = state.activeRecipe
            if (recipe != null && state.activeTabIndex == 1) {
                AddRecipeBottomBar(
                    selectedCount = state.selectedIndices.size,
                    availableLists = availableLists,
                    selectedListId = state.targetListId ?: availableLists.firstOrNull()?.id,
                    isAdding = state.isAddingItems,
                    onSelectList = viewModel::selectTargetList,
                    onAddClick = { viewModel.addSelectedToList(availableLists) }
                )
            } else if (recipe != null && state.activeTabIndex == 0) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Button(
                            onClick = { viewModel.setTabIndex(1) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.AddShoppingCart, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Przejdź do składników (${recipe.ingredients.size})")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedVisibility(
                visible = addedOverlayText != null,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(vertical = 14.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = addedOverlayText.orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            when {
                state.isLoadingDetail -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Pobieranie przepisu...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                state.detailError != null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text(
                                text = state.detailError!!,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(onClick = onBack) {
                                Text("Wróć")
                            }
                        }
                    }
                }

                state.activeRecipe != null -> {
                    val recipe = state.activeRecipe!!
                    TabRow(selectedTabIndex = state.activeTabIndex) {
                        Tab(
                            selected = state.activeTabIndex == 0,
                            onClick = { viewModel.setTabIndex(0) },
                            text = { Text("Podgląd przepisu") }
                        )
                        Tab(
                            selected = state.activeTabIndex == 1,
                            onClick = { viewModel.setTabIndex(1) },
                            text = { Text("Składniki (${recipe.ingredients.size})") }
                        )
                    }

                    if (state.activeTabIndex == 0) {
                        RecipePreviewTab(recipe = recipe)
                    } else {
                        RecipeIngredientsTab(
                            recipe = recipe,
                            scale = state.scale,
                            customScaleText = state.customScaleText,
                            selectedIndices = state.selectedIndices,
                            onSelectPreset = viewModel::setScalePreset,
                            onOpenCustomScale = { showCustomScaleDialog = true },
                            onToggleIngredient = viewModel::toggleIngredient,
                            onSelectAll = viewModel::selectAllIngredients,
                            onSelectRequiredOnly = viewModel::selectOnlyRequiredIngredients
                        )
                    }
                }
            }
        }
    }

    if (showCustomScaleDialog) {
        CustomScaleDialog(
            initialValue = state.customScaleText.ifEmpty {
                RecipeScaler.formatPolishNumber(state.scale)
            },
            onDismiss = { showCustomScaleDialog = false },
            onConfirm = { input ->
                viewModel.applyCustomScale(input)
                showCustomScaleDialog = false
            }
        )
    }
}

@Composable
private fun RecipePreviewTab(recipe: RecipeDetail) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!recipe.description.isNullOrBlank()) {
            item(key = "desc") {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Text(
                        text = recipe.description,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        item(key = "ing_preview_header") {
            Text(
                text = "Składniki (${recipe.ingredients.size})",
                style = MaterialTheme.typography.titleMedium
            )
        }

        itemsIndexed(recipe.ingredients, key = { idx, _ -> "prev_ing_$idx" }) { _, ing ->
            val line = RecipeScaler.formatIngredientPreviewLine(ing, 1.0)
            val optSuffix = if (ing.optional) " (opcjonalnie)" else ""
            Text(
                text = "• $line$optSuffix",
                style = MaterialTheme.typography.bodyMedium,
                color = if (ing.optional) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }

        item(key = "steps_header") {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Przygotowanie",
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (recipe.steps.isEmpty()) {
            item(key = "no_steps") {
                Text(
                    text = "Brak wyodrębnionych kroków przygotowania na stronie — możesz przejść bezpośrednio do składników.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            itemsIndexed(recipe.steps, key = { idx, _ -> "step_$idx" }) { idx, step ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecipeIngredientsTab(
    recipe: RecipeDetail,
    scale: Double,
    customScaleText: String,
    selectedIndices: Set<Int>,
    onSelectPreset: (Double) -> Unit,
    onOpenCustomScale: () -> Unit,
    onToggleIngredient: (Int) -> Unit,
    onSelectAll: () -> Unit,
    onSelectRequiredOnly: () -> Unit
) {
    val presets = listOf(0.5, 1.0, 1.5, 2.0)
    val isCustomSelected = presets.none { abs(it - scale) < 1e-4 } || customScaleText.isNotEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "scale_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val portionHint = recipe.servings?.let { base ->
                    val scaledServings = RecipeScaler.formatPolishNumber(base * scale)
                    "Porcje: $scaledServings (bazowo ${RecipeScaler.formatPolishNumber(base)})"
                } ?: "Mnożnik porcji"
                Text(
                    text = portionHint,
                    style = MaterialTheme.typography.titleSmall
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets) { preset ->
                        val selected = !isCustomSelected && abs(preset - scale) < 1e-4
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectPreset(preset) },
                            label = { Text("${RecipeScaler.formatPolishNumber(preset)}×") }
                        )
                    }
                    item(key = "custom_scale") {
                        FilterChip(
                            selected = isCustomSelected,
                            onClick = onOpenCustomScale,
                            label = {
                                Text(
                                    if (isCustomSelected) {
                                        "Własna (${RecipeScaler.formatPolishNumber(scale)}×)"
                                    } else {
                                        "Własna"
                                    }
                                )
                            }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onSelectAll) {
                        Text("Zaznacz wszystkie")
                    }
                    TextButton(onClick = onSelectRequiredOnly) {
                        Text("Pomiń opcjonalne")
                    }
                }
                HorizontalDivider()
            }
        }

        itemsIndexed(recipe.ingredients, key = { idx, _ -> "ing_$idx" }) { idx, ing ->
            val checked = idx in selectedIndices
            IngredientSelectCard(
                ingredient = ing,
                scale = scale,
                checked = checked,
                onClick = { onToggleIngredient(idx) }
            )
        }
    }
}

@Composable
private fun IngredientSelectCard(
    ingredient: RecipeIngredient,
    scale: Double,
    checked: Boolean,
    onClick: () -> Unit
) {
    val scaledQty = RecipeScaler.formatScaledQuantity(ingredient, scale)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (checked) {
                MaterialTheme.colorScheme.surfaceVariant
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (checked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                contentDescription = null,
                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ingredient.name,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (checked) FontWeight.Medium else FontWeight.Normal
                    ),
                    color = if (checked) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                val meta = buildList {
                    if (!scaledQty.isNullOrBlank()) add(scaledQty)
                    if (ingredient.qty != null && !ingredient.note.isNullOrBlank()) add(ingredient.note)
                    if (!ingredient.group.isNullOrBlank()) add(ingredient.group)
                    if (ingredient.optional) add("opcjonalnie")
                }
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta.joinToString(" • "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AddRecipeBottomBar(
    selectedCount: Int,
    availableLists: List<ShoppingListSummary>,
    selectedListId: String?,
    isAdding: Boolean,
    onSelectList: (String) -> Unit,
    onAddClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (availableLists.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(availableLists, key = { it.id }) { list ->
                        FilterChip(
                            selected = list.id == selectedListId,
                            onClick = { onSelectList(list.id) },
                            label = { Text(list.name) }
                        )
                    }
                }
            }
            Button(
                onClick = onAddClick,
                enabled = selectedCount > 0 && !isAdding,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (isAdding) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Dodaj do listy ($selectedCount)")
            }
        }
    }
}

@Composable
private fun CustomScaleDialog(
    initialValue: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Własny mnożnik porcji") },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text("Mnożnik (np. 1,5 lub 3)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value) }, enabled = value.isNotBlank()) {
                Text("Zastosuj")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj")
            }
        }
    )
}
