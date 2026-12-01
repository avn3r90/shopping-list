package pl.shoplist.data.recipes

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import pl.shoplist.data.local.AppMode
import pl.shoplist.data.local.SessionPreferences
import pl.shoplist.data.remote.ApiClientFactory
import pl.shoplist.data.remote.dto.RecipeImportRequest
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

class RecipeRepository(
    private val sessionPreferences: SessionPreferences,
    private val apiClientFactory: ApiClientFactory
) {
    private val publicHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun searchRecipes(
        query: String,
        filterSite: RecipeSite? = null
    ): List<RecipeSearchResult> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        require(clean.isNotEmpty()) { "Wpisz nazwę przepisu lub składnika" }
        val encoded = URLEncoder.encode(clean, StandardCharsets.UTF_8.name())

        coroutineScope {
            val aniaDeferred = async<List<RecipeSearchResult>> {
                if (filterSite == null || filterSite == RecipeSite.ANIA_GOTUJE) {
                    runCatching {
                        val html = fetchPublicText("https://aniagotuje.pl/szukaj?s=$encoded")
                        RecipeHtmlParser.parseAniaGotujeSearch(html)
                    }.getOrDefault(emptyList())
                } else {
                    emptyList()
                }
            }

            val jadDeferred = async<List<RecipeSearchResult>> {
                if (filterSite == null || filterSite == RecipeSite.JADLONOMIA) {
                    runCatching {
                        val json = fetchPublicText(
                            "https://jadlonomia.com/wp-json/wp/v2/posts?search=$encoded&per_page=10&_embed=wp:featuredmedia&_fields=id,link,title,_links,_embedded"
                        )
                        RecipeHtmlParser.parseJadlonomiaWpJsonSearch(json)
                    }.getOrDefault(emptyList())
                } else {
                    emptyList()
                }
            }

            val aniaResults = aniaDeferred.await()
            val jadResults = jadDeferred.await()

            // Interleave results so both blogs appear cleanly at the top
            val combined = mutableListOf<RecipeSearchResult>()
            val maxLen = maxOf(aniaResults.size, jadResults.size)
            for (i in 0 until maxLen) {
                if (i < aniaResults.size) combined.add(aniaResults[i])
                if (i < jadResults.size) combined.add(jadResults[i])
            }
            combined
        }
    }

    suspend fun loadRecipeDetail(rawUrl: String): RecipeDetail = withContext(Dispatchers.IO) {
        val (validatedUrl, site) = RecipeUrlValidator.validate(rawUrl)
            ?: throw IllegalArgumentException(
                "Obsługiwane są tylko przepisy z aniagotuje.pl oraz jadlonomia.com"
            )

        val localHtml = runCatching { fetchPublicText(validatedUrl) }.getOrNull()
        val localParsed = localHtml?.let { RecipeHtmlParser.parseRecipePage(it, validatedUrl, site) }

        val session = sessionPreferences.state.value
        if (session.appMode == AppMode.SERVER && !session.deviceToken.isNullOrBlank() && !session.tokenRevoked) {
            val serverImported = runCatching {
                val api = apiClientFactory.serviceFor(session.serverUrl)
                apiClientFactory.unwrap(api.importRecipe(RecipeImportRequest(validatedUrl)))
            }.getOrNull()

            if (serverImported != null) {
                return@withContext RecipeDetail(
                    sourceUrl = serverImported.sourceUrl,
                    site = site,
                    title = serverImported.title,
                    servings = serverImported.servings,
                    description = localParsed?.description,
                    ingredients = serverImported.ingredients.map { dto ->
                        RecipeIngredient(
                            qty = dto.qty,
                            unit = dto.unit,
                            name = dto.name,
                            note = dto.note,
                            optional = dto.optional,
                            group = dto.group
                        )
                    },
                    steps = localParsed?.steps.orEmpty()
                )
            }
        }

        localParsed ?: throw IllegalStateException(
            "Nie udało się wczytać przepisu z podanego adresu. Sprawdź połączenie z internetem."
        )
    }

    private fun fetchPublicText(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36")
            .header("Accept", "text/html,application/json;q=0.9,*/*;q=0.8")
            .build()
        publicHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("HTTP ${resp.code} podczas pobierania $url")
            }
            return resp.body?.string().orEmpty()
        }
    }
}
