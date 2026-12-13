package pl.shoplist.data.recipes

import com.google.gson.JsonElement
import com.google.gson.JsonParser
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import java.net.URI
import java.util.Locale
import kotlin.math.round

object RecipeUrlValidator {
    private val allowedDomains = mapOf(
        "aniagotuje.pl" to RecipeSite.ANIA_GOTUJE,
        "www.aniagotuje.pl" to RecipeSite.ANIA_GOTUJE,
        "jadlonomia.com" to RecipeSite.JADLONOMIA,
        "www.jadlonomia.com" to RecipeSite.JADLONOMIA,
        "kwestiasmaku.com" to RecipeSite.KWESTIA_SMAKU,
        "www.kwestiasmaku.com" to RecipeSite.KWESTIA_SMAKU,
        "rozkoszny.pl" to RecipeSite.ROZKOSZNY,
        "www.rozkoszny.pl" to RecipeSite.ROZKOSZNY
    )

    private val urlRegex = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)

    fun extractFirstRecipeUrl(rawText: String): String? {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return null
        val match = urlRegex.find(trimmed)?.value ?: trimmed
        return match.trimEnd('.', ',', ';', ')', ']')
    }

    fun validate(rawUrl: String): Pair<String, RecipeSite>? {
        val extracted = extractFirstRecipeUrl(rawUrl) ?: return null
        val uri = runCatching { URI(extracted) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "http" && scheme != "https") return null
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null
        val site = allowedDomains[host] ?: return null
        return uri.toString() to site
    }
}

object RecipeHtmlParser {

    private val unicodeFractions = mapOf(
        '½' to 0.5,
        '⅓' to 1.0 / 3.0,
        '⅔' to 2.0 / 3.0,
        '¼' to 0.25,
        '¾' to 0.75,
        '⅕' to 0.2,
        '⅖' to 0.4,
        '⅗' to 0.6,
        '⅘' to 0.8,
        '⅙' to 1.0 / 6.0,
        '⅚' to 5.0 / 6.0,
        '⅛' to 0.125,
        '⅜' to 0.375,
        '⅝' to 0.625,
        '⅞' to 0.875
    )

    private val knownUnits = setOf(
        "g", "kg", "dag", "dkg", "mg",
        "ml", "l", "litr", "litra", "litry", "litrów",
        "łyżka", "łyżki", "łyżek",
        "łyżeczka", "łyżeczki", "łyżeczek",
        "szklanka", "szklanki", "szklanek", "szkl", "szkl.",
        "szt", "szt.", "sztuka", "sztuki", "sztuk",
        "op", "op.", "opakowanie", "opakowania", "opakowań",
        "puszka", "puszki", "puszek",
        "słoik", "słoiki", "słoików",
        "ząbek", "ząbki", "ząbków",
        "pęczek", "pęczki", "pęczków",
        "garść", "garście", "garści",
        "plaster", "plastry", "plastrów", "plasterek", "plasterki", "plasterków",
        "kawałek", "kawałki", "kawałków",
        "listek", "listki", "listków", "liść", "liście", "liści",
        "kropla", "krople", "kropli",
        "szczypta", "szczypty", "szczypt",
        "kostka", "kostki", "kostek",
        "tabliczka", "tabliczki", "tabliczek",
        "główka", "główki", "główek",
        "gałązka", "gałązki", "gałązek",
        "laska", "laski", "lasek",
        "porcja", "porcje", "porcji",
        "kromka", "kromki", "kromek"
    )

    private val servingsHeadingRe = Regex("""składniki(?:\s+na\s+(?:ok\.\s*)?(\d+(?:[.,]\d+)?))?""", RegexOption.IGNORE_CASE)
    private val numberExtractRe = Regex("""\d+(?:[.,]\d+)?""")
    private val optionalMarkerRe = Regex("""(?:\(\s*opcjonalnie\s*\)|[,;\-–—]?\s*\bopcjonalnie\b[:\s]*)""", RegexOption.IGNORE_CASE)
    private val parenNoteRe = Regex("""\s*\(([^)]+)\)\s*""")
    private val trailingNoteRe = Regex("""\s*,\s*(do smaku|do podania|do posypania|do dekoracji|do smażenia|według uznania|wg uznania)\s*$""", RegexOption.IGNORE_CASE)
    private val approxPrefixRe = Regex("""^(?:ok\.?|około|mniej więcej)\s+""", RegexOption.IGNORE_CASE)
    private val rangePrefixRe = Regex("""^(\d+(?:[.,]\d+)?(?:\s*[½⅓⅔¼¾⅕⅖⅗⅘⅙⅚⅛⅜⅝⅞])?|\d+\s+\d+/\d+|\d+/\d+|[½⅓⅔¼¾⅕⅖⅗⅘⅙⅚⅛⅜⅝⅞])\s*(?:[-–—]|do)\s*(\d+(?:[.,]\d+)?(?:\s*[½⅓⅔¼¾⅕⅖⅗⅘⅙⅚⅛⅜⅝⅞])?|\d+\s+\d+/\d+|\d+/\d+|[½⅓⅔¼¾⅕⅖⅗⅘⅙⅚⅛⅜⅝⅞])(?:\s+|$)(.*)$""")
    private val mixedUnicodeRe = Regex("""^(\d+)\s*([½⅓⅔¼¾⅕⅖⅗⅘⅙⅚⅛⅜⅝⅞])(?:\s+|$)(.*)$""")
    private val pureUnicodeRe = Regex("""^([½⅓⅔¼¾⅕⅖⅗⅘⅙⅚⅛⅜⅝⅞])(?:\s+|$)(.*)$""")
    private val mixedAsciiFracRe = Regex("""^(\d+)\s+(\d+)/(\d+)(?:\s+|$)(.*)$""")
    private val pureAsciiFracRe = Regex("""^(\d+)/(\d+)(?:\s+|$)(.*)$""")
    private val decimalPrefixRe = Regex("""^(\d+(?:[.,]\d+)?)(?:\s+|$)(.*)$""")

    fun parseAniaGotujeSearch(html: String): List<RecipeSearchResult> {
        val doc = Jsoup.parse(html, "https://aniagotuje.pl")
        val seen = LinkedHashSet<String>()
        val results = mutableListOf<RecipeSearchResult>()

        // Prefer structured article cards so each recipe keeps its thumbnail
        for (article in doc.select("article.res-col, article")) {
            val linkEl = article.selectFirst("a[href^='/przepis/'], a[href^='https://aniagotuje.pl/przepis/']")
                ?: continue
            val absUrl = linkEl.absUrl("href").substringBefore('#').trim()
            if (absUrl.isEmpty() || !absUrl.contains("/przepis/")) continue

            val titleEl = article.selectFirst("h2, h3") ?: linkEl
            val text = cleanText(titleEl.text())
            if (text.length < 3) continue

            val imgEl = article.selectFirst("img")
            val imageUrl = extractAniaImageUrl(imgEl)
            if (seen.add(absUrl)) {
                results.add(
                    RecipeSearchResult(
                        title = text,
                        url = absUrl,
                        site = RecipeSite.ANIA_GOTUJE,
                        imageUrl = imageUrl
                    )
                )
            }
            if (results.size >= 15) break
        }

        if (results.isEmpty()) {
            for (a in doc.select("a[href^='/przepis/'], a[href^='https://aniagotuje.pl/przepis/']")) {
                val absUrl = a.absUrl("href").substringBefore('#').trim()
                if (absUrl.isEmpty() || !absUrl.contains("/przepis/")) continue
                val text = cleanText(a.text())
                if (text.length < 3) continue
                if (seen.add(absUrl)) {
                    results.add(
                        RecipeSearchResult(
                            title = text,
                            url = absUrl,
                            site = RecipeSite.ANIA_GOTUJE,
                            imageUrl = extractAniaImageUrl(a.selectFirst("img"))
                        )
                    )
                }
                if (results.size >= 15) break
            }
        }
        return results
    }

    private fun extractAniaImageUrl(img: Element?): String? {
        if (img == null) return null
        val srcset = img.attr("srcset").trim()
        if (srcset.isNotEmpty()) {
            val preferred = srcset.split(",")
                .mapNotNull { entry ->
                    val parts = entry.trim().split(Regex("\\s+"))
                    val url = parts.firstOrNull()?.takeIf { it.startsWith("http") } ?: return@mapNotNull null
                    val width = parts.getOrNull(1)?.removeSuffix("w")?.toIntOrNull() ?: 0
                    url to width
                }
                .sortedBy { it.second }
                .firstOrNull { it.second >= 320 }
                ?.first
            if (!preferred.isNullOrBlank()) return preferred
        }
        return img.absUrl("data-src").takeIf { it.startsWith("http") }
            ?: img.absUrl("src").takeIf { it.startsWith("http") }
    }

    fun parseJadlonomiaWpJsonSearch(json: String): List<RecipeSearchResult> =
        parseWpJsonSearch(json, RecipeSite.JADLONOMIA, requiredPathSegment = "/przepisy/")

    fun parseRozkosznyWpJsonSearch(json: String): List<RecipeSearchResult> =
        parseWpJsonSearch(json, RecipeSite.ROZKOSZNY, requiredPathSegment = null)

    private fun parseWpJsonSearch(
        json: String,
        site: RecipeSite,
        requiredPathSegment: String?
    ): List<RecipeSearchResult> {
        val arr = runCatching { JsonParser.parseString(json).asJsonArray }.getOrNull() ?: return emptyList()
        val seen = LinkedHashSet<String>()
        val results = mutableListOf<RecipeSearchResult>()

        for (el in arr) {
            val obj = el.asJsonObject
            val link = obj.get("link")?.asString?.trim() ?: continue
            if (requiredPathSegment != null && !link.contains(requiredPathSegment)) continue
            val rawTitle = obj.getAsJsonObject("title")?.get("rendered")?.asString ?: continue
            val title = cleanText(Parser.unescapeEntities(rawTitle, false))
            if (title.isEmpty()) continue

            val imageUrl = runCatching {
                val mediaArr = obj.getAsJsonObject("_embedded")
                    ?.getAsJsonArray("wp:featuredmedia")
                val media = mediaArr?.firstOrNull()?.asJsonObject
                val sizes = media?.getAsJsonObject("media_details")?.getAsJsonObject("sizes")
                sizes?.getAsJsonObject("medium_large")?.get("source_url")?.asString
                    ?: sizes?.getAsJsonObject("medium")?.get("source_url")?.asString
                    ?: media?.get("source_url")?.asString
            }.getOrNull()?.takeIf { it.startsWith("http") }

            if (seen.add(link)) {
                results.add(
                    RecipeSearchResult(
                        title = title,
                        url = link,
                        site = site,
                        imageUrl = imageUrl
                    )
                )
            }
        }
        return results
    }

    fun parseKwestiaSmakuSearch(html: String): List<RecipeSearchResult> {
        val doc = Jsoup.parse(html, "https://www.kwestiasmaku.com")
        val seen = LinkedHashSet<String>()
        val results = mutableListOf<RecipeSearchResult>()

        for (row in doc.select(".views-row")) {
            val linkEl = row.selectFirst("a[href^='/przepis/'], a[href^='https://www.kwestiasmaku.com/przepis/']")
                ?: continue
            val absUrl = linkEl.absUrl("href").substringBefore('#').trim()
            if (absUrl.isEmpty() || !absUrl.contains("/przepis/")) continue

            val titleEl = row.selectFirst(".field-name-title h2 a, h2 a, h2") ?: linkEl
            val text = cleanText(titleEl.text())
            if (text.length < 3) continue

            val imgEl = row.selectFirst("img")
            val imageUrl = imgEl?.absUrl("data-src")?.takeIf { it.startsWith("http") }
                ?: imgEl?.absUrl("src")?.takeIf { it.startsWith("http") }

            if (seen.add(absUrl)) {
                results.add(
                    RecipeSearchResult(
                        title = text,
                        url = absUrl,
                        site = RecipeSite.KWESTIA_SMAKU,
                        imageUrl = imageUrl
                    )
                )
            }
            if (results.size >= 15) break
        }
        return results
    }

    fun parseRecipePage(html: String, sourceUrl: String, site: RecipeSite): RecipeDetail? {
        val doc = Jsoup.parse(html, sourceUrl)
        when (site) {
            RecipeSite.ANIA_GOTUJE -> parseAniaGotujeRecipeHtml(doc, sourceUrl, site)?.let { return it }
            RecipeSite.JADLONOMIA -> parseJadlonomiaRecipeHtml(doc, sourceUrl, site)?.let { return it }
            else -> Unit
        }
        val jsonLd = parseJsonLd(doc, sourceUrl, site)
        if (jsonLd != null) return jsonLd

        return when (site) {
            RecipeSite.JADLONOMIA -> parseJadlonomiaRecipeHtml(doc, sourceUrl, site)
            RecipeSite.KWESTIA_SMAKU -> parseKwestiaSmakuRecipeHtml(doc, sourceUrl, site)
            RecipeSite.ROZKOSZNY -> parseRozkosznyRecipeHtml(doc, sourceUrl, site)
            RecipeSite.ANIA_GOTUJE -> parseGenericHtmlBlocks(doc, sourceUrl, site)
        } ?: parseGenericHtmlBlocks(doc, sourceUrl, site)
    }

    private fun parseJsonLd(doc: Document, sourceUrl: String, site: RecipeSite): RecipeDetail? {
        for (script in doc.select("script[type='application/ld+json']")) {
            val raw = script.data().trim()
            if (raw.isEmpty()) continue
            val root = runCatching { JsonParser.parseString(raw) }.getOrNull() ?: continue
            val recipeObj = findRecipeObject(root) ?: continue

            val rawIngredients = extractStringList(recipeObj["recipeIngredient"])
                .ifEmpty { extractStringList(recipeObj["ingredients"]) }
            if (rawIngredients.isEmpty()) continue

            val title = cleanText(extractString(recipeObj["name"])).ifEmpty {
                cleanText(doc.selectFirst("h1")?.text().orEmpty())
            }
            if (title.isEmpty()) continue

            val servings = parseServingsElement(recipeObj["recipeYield"]) ?: extractServingsFromHtml(doc)
            val description = cleanText(extractString(recipeObj["description"])).takeIf { it.isNotEmpty() }
            val steps = extractJsonLdSteps(recipeObj["recipeInstructions"]).ifEmpty { extractHtmlSteps(doc) }
            val ingredients = normalizeIngredientLines(rawIngredients)
            if (ingredients.isEmpty()) continue

            return RecipeDetail(
                sourceUrl = sourceUrl,
                site = site,
                title = title,
                servings = servings,
                description = description,
                ingredients = ingredients,
                steps = steps
            )
        }
        return null
    }

    private fun findRecipeObject(el: JsonElement?): Map<String, JsonElement>? {
        if (el == null || el.isJsonNull) return null
        if (el.isJsonObject) {
            val obj = el.asJsonObject
            if (hasRecipeType(obj["@type"])) {
                return obj.entrySet().associate { it.key to it.value }
            }
            if (obj.has("@graph")) {
                findRecipeObject(obj["@graph"])?.let { return it }
            }
        } else if (el.isJsonArray) {
            for (child in el.asJsonArray) {
                findRecipeObject(child)?.let { return it }
            }
        }
        return null
    }

    private fun hasRecipeType(el: JsonElement?): Boolean {
        if (el == null || el.isJsonNull) return false
        if (el.isJsonPrimitive && el.asJsonPrimitive.isString) {
            val s = el.asString.lowercase(Locale.ROOT)
            return s == "recipe" || s.endsWith("/recipe")
        }
        if (el.isJsonArray) {
            return el.asJsonArray.any { hasRecipeType(it) }
        }
        return false
    }

    private fun extractString(el: JsonElement?): String {
        if (el == null || el.isJsonNull) return ""
        if (el.isJsonPrimitive) return el.asString
        if (el.isJsonArray) {
            for (item in el.asJsonArray) {
                val s = extractString(item)
                if (s.isNotBlank()) return s
            }
        }
        return ""
    }

    private fun extractStringList(el: JsonElement?): List<String> {
        if (el == null || !el.isJsonArray) return emptyList()
        return el.asJsonArray.mapNotNull { item ->
            if (item.isJsonPrimitive) cleanText(item.asString).takeIf { it.isNotEmpty() } else null
        }
    }

    private fun extractJsonLdSteps(el: JsonElement?): List<String> {
        if (el == null || el.isJsonNull) return emptyList()
        if (el.isJsonPrimitive) {
            val s = cleanText(el.asString)
            return if (s.isNotEmpty()) listOf(s) else emptyList()
        }
        if (el.isJsonArray) {
            val out = mutableListOf<String>()
            for (item in el.asJsonArray) {
                if (item.isJsonPrimitive) {
                    val s = cleanText(item.asString)
                    if (s.isNotEmpty()) out.add(s)
                } else if (item.isJsonObject) {
                    val obj = item.asJsonObject
                    if (obj.has("itemListElement")) {
                        out.addAll(extractJsonLdSteps(obj["itemListElement"]))
                    } else {
                        val txt = cleanText(extractString(obj["text"]).ifEmpty { extractString(obj["name"]) })
                        if (txt.isNotEmpty()) out.add(txt)
                    }
                }
            }
            return out
        }
        return emptyList()
    }

    private fun parseJadlonomiaRecipeHtml(doc: Document, sourceUrl: String, site: RecipeSite): RecipeDetail? {
        val title = cleanText(doc.selectFirst("h1")?.text().orEmpty())
        if (title.isEmpty()) return null
        val card = doc.selectFirst("#RecipeCard") ?: return null

        val rawLines = mutableListOf<String>()
        var servings: Double? = null
        var inIngredients = false
        var inSteps = false
        var seenExplicitIngredientsHeading = false
        val steps = mutableListOf<String>()

        for (child in card.children()) {
            val tag = child.tagName().lowercase(Locale.ROOT)
            val txt = cleanText(child.text())
            val lower = txt.lowercase(Locale("pl"))
            if (child.hasClass("subtitle") && lower.contains("składniki")) {
                if (!seenExplicitIngredientsHeading) {
                    rawLines.clear()
                    seenExplicitIngredientsHeading = true
                }
                inIngredients = true
                inSteps = false
                servingsHeadingRe.find(txt)?.groupValues?.getOrNull(1)?.let { num ->
                    if (num.isNotEmpty()) servings = parseServingsText(num)
                }
                continue
            }
            val isStepsHeading = (child.hasClass("subtitle") || tag in listOf("h2", "h3", "h4", "h5") || (tag == "p" && txt.length <= 60)) &&
                !lower.contains("czas przygotowania") &&
                (lower.contains("przygotowanie") || lower.contains("wykonanie") || lower.contains("sposób przygotowania") || lower.contains("instrukcj"))
            if (isStepsHeading) {
                inIngredients = false
                inSteps = true
                continue
            }
            if (inSteps) {
                if (child.id().equals("TryOther", ignoreCase = true)) {
                    inSteps = false
                } else {
                    steps.addAll(extractStepsFromElement(child))
                }
                continue
            }
            if (tag == "ul" && (lower.contains("czas przygotowania") || child.hasClass("list-unstyled"))) {
                if (!seenExplicitIngredientsHeading) {
                    inIngredients = true
                }
                continue
            }
            if (tag == "hr") {
                if (!seenExplicitIngredientsHeading) {
                    inIngredients = true
                }
                continue
            }
            if (inIngredients) {
                rawLines.addAll(extractIngredientLinesFromElement(child))
            }
        }

        val ingredients = normalizeIngredientLines(rawLines)
        if (ingredients.isEmpty()) return null

        return RecipeDetail(
            sourceUrl = sourceUrl,
            site = site,
            title = title,
            servings = servings ?: extractServingsFromHtml(doc),
            description = cleanText(doc.selectFirst("meta[name='description']")?.attr("content").orEmpty()).takeIf { it.isNotEmpty() },
            ingredients = ingredients,
            steps = steps.ifEmpty { extractHtmlSteps(doc) }
        )
    }

    private fun parseKwestiaSmakuRecipeHtml(doc: Document, sourceUrl: String, site: RecipeSite): RecipeDetail? {
        val title = cleanText(doc.selectFirst("h1")?.text().orEmpty())
            .ifEmpty { cleanText(doc.title()) }
        if (title.isEmpty()) return null

        val container = doc.selectFirst(".field-name-field-skladniki") ?: return null
        val contentRoot = container.selectFirst(".field-item") ?: container
        val rawLines = mutableListOf<String>()

        for (child in contentRoot.children()) {
            val txt = cleanText(child.text())
            if (txt.isEmpty()) continue
            if (child.hasClass("wyroznione") || child.tagName().lowercase(Locale.ROOT) in listOf("h2", "h3", "h4", "h5")) {
                rawLines.add(ensureColon(txt))
            } else {
                rawLines.addAll(extractIngredientLinesFromElement(child))
            }
        }
        if (rawLines.isEmpty()) {
            rawLines.addAll(extractIngredientLinesFromElement(contentRoot))
        }

        val ingredients = normalizeIngredientLines(rawLines)
        if (ingredients.isEmpty()) return null

        val servings = doc.selectFirst(".field-name-field-ilosc-porcji")
            ?.let { parseServingsText(cleanText(it.text())) }
            ?: extractServingsFromHtml(doc)

        val steps = doc.select(".field-name-field-przygotowanie li, .field-name-field-przygotowanie p")
            .mapNotNull { cleanText(it.text()).takeIf { s -> s.isNotEmpty() } }
            .ifEmpty { extractHtmlSteps(doc) }

        val imageUrl = doc.selectFirst(".field-name-field-zdjecie img")
            ?.let { img ->
                img.absUrl("data-src").takeIf { it.startsWith("http") }
                    ?: img.absUrl("src").takeIf { it.startsWith("http") }
            }
            ?: doc.selectFirst("meta[property='og:image']")?.attr("content")?.takeIf { it.startsWith("http") }

        return RecipeDetail(
            sourceUrl = sourceUrl,
            site = site,
            title = title,
            servings = servings,
            description = cleanText(doc.selectFirst("meta[name='description']")?.attr("content").orEmpty()).takeIf { it.isNotEmpty() },
            imageUrl = imageUrl,
            ingredients = ingredients,
            steps = steps
        )
    }

    private fun parseRozkosznyRecipeHtml(doc: Document, sourceUrl: String, site: RecipeSite): RecipeDetail? {
        val title = cleanText(doc.selectFirst("h1")?.text().orEmpty())
            .ifEmpty { cleanText(doc.title()) }
        if (title.isEmpty()) return null

        val bgBlocks = doc.select("p.has-background")
        if (bgBlocks.isEmpty()) return null

        val rawLines = mutableListOf<String>()
        var servings: Double? = null
        val numberedStepRe = Regex("""^\d+\.\s+""")
        val panDimensionRe = Regex("""\b(?:cm|mm|średnic|tortownic|form[ay]|blach|keksówk)""", RegexOption.IGNORE_CASE)
        val nonIngredientHeadingRe = Regex("""^(?:rady/porady|rady|porady|wskazówki|uwagi)\b""", RegexOption.IGNORE_CASE)

        for (block in bgBlocks) {
            if (block.hasClass("has-drop-cap")) continue
            val rawHtml = block.html()
            if (!rawHtml.contains("<br", ignoreCase = true)) continue

            val emText = cleanText(block.selectFirst("em")?.text().orEmpty())
            if (servings == null && emText.isNotEmpty() && !panDimensionRe.containsMatchIn(emText)) {
                servings = parseServingsText(emText)
            }

            val rawBlockLines = rawHtml
                .split(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE))
                .mapNotNull { part ->
                    val cleaned = cleanText(Jsoup.parseBodyFragment(part).text())
                    cleaned.takeIf { it.isNotEmpty() }
                }
            if (rawBlockLines.isEmpty()) continue

            val firstRaw = rawBlockLines.first()
            if (nonIngredientHeadingRe.containsMatchIn(firstRaw) || numberedStepRe.containsMatchIn(firstRaw)) {
                continue
            }

            val blockLines = rawBlockLines.filterNot { line ->
                line.equals(title, ignoreCase = true) ||
                    (emText.isNotEmpty() && line.equals(emText, ignoreCase = true))
            }

            if (blockLines.isEmpty()) continue
            blockLines.forEachIndexed { idx, line ->
                val isGroupHeader = idx == 0 &&
                    blockLines.size >= 2 &&
                    line.length <= 45 &&
                    !line.any { it.isDigit() } &&
                    !unicodeFractions.keys.any { it in line }
                rawLines.add(if (isGroupHeader) ensureColon(line) else line)
            }
        }

        val ingredients = normalizeIngredientLines(rawLines)
        if (ingredients.isEmpty()) return null

        val steps = doc.select("p")
            .filterNot { it.hasClass("has-background") }
            .mapNotNull { cleanText(it.text()).takeIf { s -> numberedStepRe.containsMatchIn(s) } }
            .ifEmpty { extractHtmlSteps(doc) }

        val imageUrl = doc.selectFirst("meta[property='og:image']")
            ?.attr("content")
            ?.takeIf { it.startsWith("http") }

        return RecipeDetail(
            sourceUrl = sourceUrl,
            site = site,
            title = title,
            servings = servings ?: extractServingsFromHtml(doc),
            description = cleanText(doc.selectFirst("meta[name='description']")?.attr("content").orEmpty()).takeIf { it.isNotEmpty() },
            imageUrl = imageUrl,
            ingredients = ingredients,
            steps = steps
        )
    }

    private fun parseAniaGotujeRecipeHtml(doc: Document, sourceUrl: String, site: RecipeSite): RecipeDetail? {
        val title = cleanText(doc.selectFirst("h1")?.text().orEmpty())
            .ifEmpty { cleanText(doc.title()) }
        if (title.isEmpty()) return null

        val rawLines = mutableListOf<String>()
        val groups = doc.select(".post-ingredients-group")
        if (groups.isNotEmpty()) {
            for (group in groups) {
                val headerEl = group.selectFirst(
                    ".post-ingredients-group-header strong, .ing-header strong, .post-ingredients-group-header, .ing-header"
                )
                val headerText = cleanText(headerEl?.text().orEmpty())
                if (headerText.isNotEmpty()) {
                    rawLines.add(ensureColon(headerText))
                }
                for (li in group.select("ul.recipe-ing-list > li")) {
                    val ingEl = li.selectFirst("[itemprop='recipeIngredient']")
                    val line = if (ingEl != null) {
                        cleanText(ingEl.text())
                    } else {
                        val clone = li.clone()
                        clone.select("a.ingredient-see-link").remove()
                        cleanText(clone.text())
                    }
                    if (line.isNotEmpty()) rawLines.add(line)
                }
            }
        } else {
            for (ul in doc.select("ul.recipe-ing-list")) {
                for (li in ul.select("> li")) {
                    val ingEl = li.selectFirst("[itemprop='recipeIngredient']")
                    val line = if (ingEl != null) {
                        cleanText(ingEl.text())
                    } else {
                        val clone = li.clone()
                        clone.select("a.ingredient-see-link").remove()
                        cleanText(clone.text())
                    }
                    if (line.isNotEmpty()) rawLines.add(line)
                }
            }
        }

        val ingredients = normalizeIngredientLines(rawLines)
        if (ingredients.isEmpty()) return null

        val jsonLdMeta = parseJsonLd(doc, sourceUrl, site)
        val imageUrl = doc.selectFirst("meta[property='og:image']")
            ?.attr("content")
            ?.takeIf { it.startsWith("http") }

        return RecipeDetail(
            sourceUrl = sourceUrl,
            site = site,
            title = title,
            servings = jsonLdMeta?.servings ?: extractServingsFromHtml(doc),
            description = jsonLdMeta?.description
                ?: cleanText(doc.selectFirst("meta[name='description']")?.attr("content").orEmpty()).takeIf { it.isNotEmpty() },
            imageUrl = imageUrl,
            ingredients = ingredients,
            steps = jsonLdMeta?.steps?.takeIf { it.isNotEmpty() } ?: extractHtmlSteps(doc)
        )
    }

    private fun parseGenericHtmlBlocks(doc: Document, sourceUrl: String, site: RecipeSite): RecipeDetail? {
        val title = cleanText(doc.selectFirst("h1")?.text().orEmpty())
            .ifEmpty { cleanText(doc.title()) }
        if (title.isEmpty()) return null

        var servings: Double? = null
        val rawLines = mutableListOf<String>()

        val containerSelectors = listOf(
            ".recipe-ing-list",
            ".ingredients",
            ".recipe-ingredients",
            ".wprm-recipe-ingredients-container",
            "[itemprop='recipeIngredient']"
        )
        for (sel in containerSelectors) {
            val matched = doc.select(sel)
            if (matched.isEmpty()) continue
            if (sel == "[itemprop='recipeIngredient']") {
                matched.forEach { el ->
                    val t = cleanText(el.text())
                    if (t.isNotEmpty()) rawLines.add(t)
                }
            } else {
                matched.forEach { el ->
                    rawLines.addAll(extractIngredientLinesFromElement(el))
                }
            }
            if (rawLines.isNotEmpty()) break
        }

        if (rawLines.isEmpty()) {
            for (h in doc.select("h2, h3, h4, p, strong, div.subtitle")) {
                val txt = cleanText(h.text())
                if (txt.length > 100 || !txt.lowercase(Locale("pl")).contains("składniki")) continue
                servingsHeadingRe.find(txt)?.groupValues?.getOrNull(1)?.let { num ->
                    if (num.isNotEmpty()) servings = parseServingsText(num)
                }
                var sib = h.nextElementSibling()
                while (sib != null) {
                    val sibTxt = cleanText(sib.text())
                    val lower = sibTxt.lowercase(Locale("pl"))
                    if ((sib.tagName() in listOf("h2", "h3") || sib.hasClass("subtitle")) &&
                        (lower.contains("przygotowanie") || lower.contains("wykonanie") || lower.contains("sposób"))
                    ) {
                        break
                    }
                    rawLines.addAll(extractIngredientLinesFromElement(sib))
                    sib = sib.nextElementSibling()
                }
                if (rawLines.isNotEmpty()) break
            }
        }

        val ingredients = normalizeIngredientLines(rawLines)
        if (ingredients.isEmpty()) return null

        return RecipeDetail(
            sourceUrl = sourceUrl,
            site = site,
            title = title,
            servings = servings ?: extractServingsFromHtml(doc),
            description = cleanText(doc.selectFirst("meta[name='description']")?.attr("content").orEmpty()).takeIf { it.isNotEmpty() },
            ingredients = ingredients,
            steps = extractHtmlSteps(doc)
        )
    }

    private fun extractIngredientLinesFromElement(el: Element): List<String> {
        val lines = mutableListOf<String>()
        val tag = el.tagName().lowercase(Locale.ROOT)
        when (tag) {
            "ul", "ol" -> {
                el.select("li").forEach { li ->
                    val t = cleanText(li.text())
                    if (t.isNotEmpty()) lines.add(t)
                }
            }
            "h2", "h3", "h4", "h5" -> {
                val t = cleanText(el.text())
                if (t.isNotEmpty() && !t.lowercase(Locale("pl")).startsWith("składniki na")) {
                    lines.add(ensureColon(t))
                }
            }
            "p" -> {
                val htmlFrag = el.html()
                val txt = cleanText(el.text())
                if (txt.endsWith(":")) {
                    lines.add(txt)
                } else {
                    htmlFrag.split(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE)).forEach { part ->
                        val cleaned = cleanText(Jsoup.parseBodyFragment(part).text())
                        if (cleaned.isNotEmpty()) lines.add(cleaned)
                    }
                }
            }
            else -> {
                val lis = el.select("li")
                if (lis.isNotEmpty()) {
                    lis.forEach { li ->
                        val t = cleanText(li.text())
                        if (t.isNotEmpty()) lines.add(t)
                    }
                } else {
                    el.children().forEach { child ->
                        lines.addAll(extractIngredientLinesFromElement(child))
                    }
                }
            }
        }
        return lines
    }

    private fun extractHtmlSteps(doc: Document): List<String> {
        val steps = mutableListOf<String>()
        for (sel in listOf(".recipe-steps li", ".steps li", "[itemprop='recipeInstructions'] li", ".wprm-recipe-instruction-text")) {
            doc.select(sel).forEach { el ->
                val t = cleanText(el.text())
                if (t.isNotEmpty()) steps.add(t)
            }
            if (steps.isNotEmpty()) return steps
        }

        for (h in doc.select("h2, h3, h4, div.subtitle")) {
            val lower = cleanText(h.text()).lowercase(Locale("pl"))
            if (lower.contains("przygotowanie") || lower.contains("wykonanie")) {
                var sib = h.nextElementSibling()
                var count = 0
                while (sib != null && count < 10) {
                    val extracted = extractStepsFromElement(sib)
                    if (extracted.isNotEmpty()) {
                        steps.addAll(extracted)
                        break
                    }
                    sib = sib.nextElementSibling()
                    count++
                }
                if (steps.isNotEmpty()) break
            }
        }
        return steps
    }

    private fun extractStepsFromElement(el: Element): List<String> {
        val lis = el.select("li")
        if (lis.isNotEmpty()) {
            return lis.mapNotNull { cleanText(it.text()).takeIf { s -> s.isNotEmpty() } }
        }
        if (el.tagName().equals("p", ignoreCase = true)) {
            val t = cleanText(el.text())
            return if (t.isNotEmpty()) listOf(t) else emptyList()
        }
        return el.select("p").mapNotNull { cleanText(it.text()).takeIf { s -> s.isNotEmpty() } }
    }

    private fun parseServingsElement(el: JsonElement?): Double? {
        if (el == null || el.isJsonNull) return null
        if (el.isJsonPrimitive) {
            val p = el.asJsonPrimitive
            if (p.isNumber) return p.asDouble.takeIf { it > 0.0 }?.let { round3(it) }
            if (p.isString) return parseServingsText(p.asString)
        }
        if (el.isJsonArray) {
            for (item in el.asJsonArray) {
                parseServingsElement(item)?.let { return it }
            }
        }
        return null
    }

    private fun parseServingsText(s: String): Double? {
        val m = numberExtractRe.find(s)?.value ?: return null
        val v = m.replace(',', '.').toDoubleOrNull() ?: return null
        return if (v > 0.0) round3(v) else null
    }

    private fun extractServingsFromHtml(doc: Document): Double? {
        for (el in doc.select("h2, h3, h4, p, div, span")) {
            val txt = cleanText(el.text())
            if (txt.length > 120) continue
            val m = servingsHeadingRe.find(txt)
            val num = m?.groupValues?.getOrNull(1)
            if (!num.isNullOrEmpty()) {
                return parseServingsText(num)
            }
        }
        return null
    }

    fun normalizeIngredientLines(lines: List<String>): List<RecipeIngredient> {
        val out = mutableListOf<RecipeIngredient>()
        var currentGroup: String? = null
        for (raw in lines) {
            val (ing, nextGroup, isHeader) = parseIngredientLine(raw, currentGroup)
            if (isHeader) {
                currentGroup = nextGroup
                continue
            }
            if (ing != null && ing.name.isNotEmpty()) {
                out.add(ing)
            }
        }
        return out
    }

    fun parseIngredientLine(
        raw: String,
        currentGroup: String?
    ): Triple<RecipeIngredient?, String?, Boolean> {
        var line = cleanText(raw).trimStart('-', '•', '*', ' ', '\t').trim()
        if (line.isEmpty()) return Triple(null, currentGroup, true)

        if (line.endsWith(":") && line.length <= 60) {
            val grp = normalizeGroupName(line.removeSuffix(":"))
            if (grp.isNotEmpty()) {
                return Triple(null, grp, true)
            }
        }

        // Catch inline prefix like "do podania: świeża kolendra"
        val lowerLine = line.lowercase(Locale("pl"))
        if (lowerLine.startsWith("do podania:")) {
            val remainder = line.substringAfter(":").trim()
            if (remainder.isNotEmpty()) {
                val (parsed, _, _) = parseIngredientLine(remainder, "Do podania")
                if (parsed != null) {
                    return Triple(parsed.copy(optional = true, group = "Do podania"), "Do podania", false)
                }
            }
        }

        var optional = currentGroup?.equals("do podania", ignoreCase = true) == true
        if (optionalMarkerRe.containsMatchIn(line)) {
            optional = true
            line = cleanText(optionalMarkerRe.replace(line, " "))
        }

        line = approxPrefixRe.replace(line, "").trim()

        var qty: Double? = null
        var rangeNote: String? = null
        var rest = line

        val rangeMatch = rangePrefixRe.find(line)
        if (rangeMatch != null) {
            val low = parseQuantityToken(rangeMatch.groupValues[1])
            val high = parseQuantityToken(rangeMatch.groupValues[2])
            if (low != null && high != null) {
                qty = round3(low)
                rangeNote = "${formatNum(low)}–${formatNum(high)}"
                rest = rangeMatch.groupValues[3].trim()
            }
        }

        if (qty == null) {
            val leading = parseLeadingQuantity(line)
            if (leading != null) {
                qty = round3(leading.first)
                rest = leading.second
            }
        }

        var unit: String? = null
        if (qty != null && rest.isNotEmpty()) {
            val fields = rest.split(Regex("\\s+"))
            if (fields.size > 1) {
                val cand = fields[0].trimEnd(',')
                if (cand.lowercase(Locale("pl")) in knownUnits) {
                    unit = cand
                    rest = rest.removePrefix(fields[0]).trim()
                }
            }
        }

        val notes = mutableListOf<String>()
        if (rangeNote != null) {
            notes.add(if (unit != null) "$rangeNote $unit" else rangeNote)
        }

        val parenMatches = parenNoteRe.findAll(rest).toList()
        if (parenMatches.isNotEmpty()) {
            for (m in parenMatches) {
                val n = cleanText(m.groupValues[1])
                if (n.isNotEmpty()) notes.add(n)
            }
            rest = parenNoteRe.replace(rest, " ")
        }

        val trailingMatch = trailingNoteRe.find(rest)
        if (trailingMatch != null) {
            notes.add(cleanText(trailingMatch.groupValues[1]).lowercase(Locale("pl")))
            rest = trailingNoteRe.replace(rest, "")
        } else if (qty == null) {
            val lowerRest = rest.lowercase(Locale("pl"))
            for (phrase in listOf(" do smaku", " do podania", " do posypania", " według uznania", " wg uznania")) {
                if (lowerRest.endsWith(phrase)) {
                    notes.add(phrase.trim())
                    rest = rest.dropLast(phrase.length).trim()
                    break
                }
            }
        }

        var name = rest.trim().trim(',', '-', '–', '—', ';', ':')
        name = cleanText(name)
        if (name.isEmpty() && notes.isNotEmpty()) {
            name = notes.removeAt(0)
        }

        val noteStr = notes.takeIf { it.isNotEmpty() }?.joinToString(", ")

        return Triple(
            RecipeIngredient(
                qty = qty,
                unit = unit,
                name = name,
                note = noteStr,
                optional = optional,
                group = currentGroup
            ),
            currentGroup,
            false
        )
    }

    private fun parseLeadingQuantity(s: String): Pair<Double, String>? {
        mixedUnicodeRe.find(s)?.let { m ->
            val whole = m.groupValues[1].toDoubleOrNull()
            val frac = unicodeFractions[m.groupValues[2].firstOrNull()]
            if (whole != null && frac != null) return (whole + frac) to m.groupValues[3].trim()
        }
        pureUnicodeRe.find(s)?.let { m ->
            val frac = unicodeFractions[m.groupValues[1].firstOrNull()]
            if (frac != null) return frac to m.groupValues[2].trim()
        }
        mixedAsciiFracRe.find(s)?.let { m ->
            val w = m.groupValues[1].toDoubleOrNull()
            val num = m.groupValues[2].toDoubleOrNull()
            val den = m.groupValues[3].toDoubleOrNull()
            if (w != null && num != null && den != null && den != 0.0) {
                return (w + num / den) to m.groupValues[4].trim()
            }
        }
        pureAsciiFracRe.find(s)?.let { m ->
            val num = m.groupValues[1].toDoubleOrNull()
            val den = m.groupValues[2].toDoubleOrNull()
            if (num != null && den != null && den != 0.0) {
                return (num / den) to m.groupValues[3].trim()
            }
        }
        decimalPrefixRe.find(s)?.let { m ->
            val v = m.groupValues[1].replace(',', '.').toDoubleOrNull()
            if (v != null) return v to m.groupValues[2].trim()
        }
        return null
    }

    private fun parseQuantityToken(tok: String): Double? {
        val leading = parseLeadingQuantity(tok.trim()) ?: return null
        return if (leading.second.isEmpty()) leading.first else null
    }

    private fun normalizeGroupName(s: String): String {
        val cleaned = cleanText(s)
        if (cleaned.isEmpty()) return ""
        return cleaned.lowercase(Locale("pl")).replaceFirstChar { it.titlecase(Locale("pl")) }
    }

    private fun ensureColon(s: String): String =
        if (s.endsWith(":")) s else "$s:"

    private fun round3(v: Double): Double = round(v * 1000.0) / 1000.0

    private fun formatNum(v: Double): String {
        val r = round3(v)
        val asLong = r.toLong()
        return if (r == asLong.toDouble()) asLong.toString() else r.toString()
    }

    private fun cleanText(s: String): String =
        Parser.unescapeEntities(s, false)
            .replace('\u00a0', ' ')
            .trim()
            .replace(Regex("\\s+"), " ")
}
