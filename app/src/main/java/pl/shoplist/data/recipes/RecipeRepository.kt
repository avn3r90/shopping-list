package pl.shoplist.data.recipes

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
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

    fun observeEnabledRecipeSites(): Flow<Set<RecipeSite>> =
        sessionPreferences.state.map { it.enabledRecipeSites }

    suspend fun searchRecipes(
        query: String,
        filterSite: RecipeSite? = null
    ): List<RecipeSearchResult> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        require(clean.isNotEmpty()) { "Wpisz nazwę przepisu lub składnika" }
        val encoded = URLEncoder.encode(clean, StandardCharsets.UTF_8.name())
        val enabledSites = sessionPreferences.state.value.enabledRecipeSites

        coroutineScope {
            val aniaDeferred = async<List<RecipeSearchResult>> {
                if ((filterSite == null && RecipeSite.ANIA_GOTUJE in enabledSites) ||
                    filterSite == RecipeSite.ANIA_GOTUJE
                ) {
                    runCatching {
                        val html = fetchPublicText("https://aniagotuje.pl/szukaj?s=$encoded")
                        RecipeHtmlParser.parseAniaGotujeSearch(html)
                    }.getOrDefault(emptyList())
                } else {
                    emptyList()
                }
            }

            val jadDeferred = async<List<RecipeSearchResult>> {
                if ((filterSite == null && RecipeSite.JADLONOMIA in enabledSites) ||
                    filterSite == RecipeSite.JADLONOMIA
                ) {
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

            val kwestiaDeferred = async<List<RecipeSearchResult>> {
                if ((filterSite == null && RecipeSite.KWESTIA_SMAKU in enabledSites) ||
                    filterSite == RecipeSite.KWESTIA_SMAKU
                ) {
                    runCatching {
                        val html = fetchPublicText(
                            "https://www.kwestiasmaku.com/szukaj?search_api_views_fulltext=$encoded"
                        )
                        RecipeHtmlParser.parseKwestiaSmakuSearch(html)
                    }.getOrDefault(emptyList())
                } else {
                    emptyList()
                }
            }

            val rozkosznyDeferred = async<List<RecipeSearchResult>> {
                if ((filterSite == null && RecipeSite.ROZKOSZNY in enabledSites) ||
                    filterSite == RecipeSite.ROZKOSZNY
                ) {
                    runCatching {
                        val json = fetchPublicText(
                            "https://www.rozkoszny.pl/wp-json/wp/v2/posts?search=$encoded&categories=41,128,28,70,79,181,1388&per_page=10&_embed=wp:featuredmedia&_fields=id,link,title,_links,_embedded"
                        )
                        RecipeHtmlParser.parseRozkosznyWpJsonSearch(json)
                    }.getOrDefault(emptyList())
                } else {
                    emptyList()
                }
            }

            val buckets = listOf(
                aniaDeferred.await(),
                jadDeferred.await(),
                kwestiaDeferred.await(),
                rozkosznyDeferred.await()
            )

            // Interleave results so all blogs appear cleanly at the top
            val combined = mutableListOf<RecipeSearchResult>()
            val maxLen = buckets.maxOfOrNull { it.size } ?: 0
            for (i in 0 until maxLen) {
                for (bucket in buckets) {
                    if (i < bucket.size) combined.add(bucket[i])
                }
            }
            combined
        }
    }

    suspend fun fetchLatestRecipes(site: RecipeSite): List<RecipeSearchResult> = withContext(Dispatchers.IO) {
        when (site) {
            RecipeSite.ANIA_GOTUJE -> {
                val html = fetchPublicText("https://aniagotuje.pl/")
                RecipeHtmlParser.parseAniaGotujeSearch(html)
            }
            RecipeSite.JADLONOMIA -> {
                val json = fetchPublicText(
                    "https://jadlonomia.com/wp-json/wp/v2/posts?per_page=15&_embed=wp:featuredmedia&_fields=id,link,title,_links,_embedded"
                )
                RecipeHtmlParser.parseJadlonomiaWpJsonSearch(json)
            }
            RecipeSite.KWESTIA_SMAKU -> {
                val html = fetchPublicText("https://www.kwestiasmaku.com/przepisy")
                RecipeHtmlParser.parseKwestiaSmakuSearch(html)
            }
            RecipeSite.ROZKOSZNY -> {
                val json = fetchPublicText(
                    "https://www.rozkoszny.pl/wp-json/wp/v2/posts?categories=41,128,28,70,79,181,1388&per_page=15&_embed=wp:featuredmedia&_fields=id,link,title,_links,_embedded"
                )
                RecipeHtmlParser.parseRozkosznyWpJsonSearch(json)
            }
        }
    }

    suspend fun loadRecipeDetail(rawUrl: String): RecipeDetail = withContext(Dispatchers.IO) {
        val (validatedUrl, site) = RecipeUrlValidator.validate(rawUrl)
            ?: throw IllegalArgumentException(
                "Obsługiwane są tylko przepisy z aniagotuje.pl, jadlonomia.com, kwestiasmaku.com oraz rozkoszny.pl"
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
