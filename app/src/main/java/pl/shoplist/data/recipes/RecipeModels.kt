package pl.shoplist.data.recipes

enum class RecipeSite(val domain: String, val displayName: String) {
    ANIA_GOTUJE("aniagotuje.pl", "AniaGotuje.pl"),
    JADLONOMIA("jadlonomia.com", "Jadłonomia"),
    KWESTIA_SMAKU("kwestiasmaku.com", "Kwestia Smaku"),
    ROZKOSZNY("rozkoszny.pl", "Rozkoszny")
}

data class RecipeSearchResult(
    val title: String,
    val url: String,
    val site: RecipeSite,
    val imageUrl: String? = null
)

data class RecipeIngredient(
    val qty: Double?,
    val unit: String?,
    val name: String,
    val note: String?,
    val optional: Boolean,
    val group: String?
)

data class RecipeDetail(
    val sourceUrl: String,
    val site: RecipeSite,
    val title: String,
    val servings: Double?,
    val description: String?,
    val imageUrl: String? = null,
    val ingredients: List<RecipeIngredient>,
    val steps: List<String>
)
