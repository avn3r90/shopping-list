package pl.shoplist.data.repository

import java.util.Locale

data class ParsedQuickAdd(
    val name: String,
    val quantity: String?
)

object QuickAddParser {
    private val knownUnits = setOf(
        "g", "kg", "dag", "dkg", "mg",
        "ml", "l", "litr", "litra", "litry", "litrów",
        "szt", "szt.", "sztuka", "sztuki", "sztuk",
        "op", "op.", "opak", "opak.", "opakowanie", "opakowania", "opakowań",
        "paczka", "paczki", "paczek",
        "but", "but.", "butelka", "butelki", "butelek", "butla", "butle", "butli",
        "puszka", "puszki", "puszek",
        "słoik", "słoiki", "słoików",
        "kostka", "kostki", "kostek",
        "karton", "kartony", "kartonów",
        "zgrzewka", "zgrzewki", "zgrzewek",
        "pęczek", "pęczki", "pęczków",
        "bochenek", "bochenki", "bochenków",
        "plaster", "plastry", "plastrów",
        "garść", "garści",
        "tabliczka", "tabliczki", "tabliczek",
        "rolka", "rolki", "rolek",
        "główka", "główki", "główek",
        "ząbek", "ząbki", "ząbków",
        "łyżka", "łyżki", "łyżek",
        "łyżeczka", "łyżeczki", "łyżeczek",
        "szklanka", "szklanki", "szklanek"
    )

    private val whitespaceRe = Regex("""\s+""")
    private val prefixNumWithAttachedUnitRe = Regex("""^(\d+(?:[.,]\d+)?)\s*([a-zA-ZąćęłńóśźżĄĆĘŁŃÓŚŹŻ.]+)\s+(.+)$""")
    private val prefixMultiplierRe = Regex("""^(\d+(?:[.,]\d+)?\s*[x×])\s+(.+)$""", RegexOption.IGNORE_CASE)
    private val prefixPlainNumRe = Regex("""^(\d+(?:[.,]\d+)?)\s+(.+)$""")
    private val suffixNumUnitRe = Regex("""^(.+?)\s+(\d+(?:[.,]\d+)?(?:\s*[a-zA-ZąćęłńóśźżĄĆĘŁŃÓŚŹŻ.]+)?)$""")

    fun parse(rawInput: String): ParsedQuickAdd {
        val cleaned = whitespaceRe.replace(rawInput.trim(), " ")
        if (cleaned.isEmpty()) return ParsedQuickAdd(name = "", quantity = null)

        // 1. "2x mleko" / "2 x mleko"
        prefixMultiplierRe.find(cleaned)?.let { match ->
            val qty = match.groupValues[1].replace(" ", "")
            val name = match.groupValues[2].trim()
            if (name.isNotEmpty()) return ParsedQuickAdd(name = name, quantity = qty)
        }

        // 2. "2 butle wody" / "500g mąki" / "1,5 kg jabłek"
        prefixNumWithAttachedUnitRe.find(cleaned)?.let { match ->
            val num = match.groupValues[1]
            val maybeUnit = match.groupValues[2]
            val rest = match.groupValues[3].trim()
            if (rest.isNotEmpty() && isKnownUnit(maybeUnit)) {
                val attached = cleaned.startsWith("$num$maybeUnit")
                val qty = if (attached && maybeUnit.length <= 3) "$num$maybeUnit" else "$num $maybeUnit"
                return ParsedQuickAdd(name = rest, quantity = qty)
            }
        }

        // 3. "3 bułki" / "2 mleka"
        prefixPlainNumRe.find(cleaned)?.let { match ->
            val num = match.groupValues[1]
            val name = match.groupValues[2].trim()
            if (name.isNotEmpty()) {
                return ParsedQuickAdd(name = name, quantity = num)
            }
        }

        // 4. "mleko 2 l" / "woda 2 butle" / "mąka 500g" (only when unit is recognized; ignores "Mleko 2%")
        suffixNumUnitRe.find(cleaned)?.let { match ->
            val name = match.groupValues[1].trim()
            val tail = match.groupValues[2].trim()
            val tailUnitMatch = Regex("""^(\d+(?:[.,]\d+)?)\s*([a-zA-ZąćęłńóśźżĄĆĘŁŃÓŚŹŻ.]+)$""").find(tail)
            if (name.isNotEmpty() && tailUnitMatch != null && isKnownUnit(tailUnitMatch.groupValues[2])) {
                return ParsedQuickAdd(name = name, quantity = tail)
            }
        }

        return ParsedQuickAdd(name = cleaned, quantity = null)
    }

    fun filterSuggestions(
        rawInput: String,
        frequentNames: List<String>,
        existingUncheckedNames: Set<String>,
        limit: Int = 8
    ): List<String> {
        if (frequentNames.isEmpty()) return emptyList()
        val existingKeys = existingUncheckedNames.mapTo(HashSet()) { StoreRouteSorter.normalizeKey(it) }
        val candidates = frequentNames.filter { candidate ->
            val key = StoreRouteSorter.normalizeKey(candidate)
            key.isNotEmpty() && key !in existingKeys
        }
        if (candidates.isEmpty()) return emptyList()

        val parsedQuery = parse(rawInput).name
        val normalizedQuery = StoreRouteSorter.normalizeKey(parsedQuery)
        if (normalizedQuery.isEmpty()) {
            return candidates.take(limit)
        }

        val prefixMatches = mutableListOf<String>()
        val substringMatches = mutableListOf<String>()
        for (candidate in candidates) {
            val key = StoreRouteSorter.normalizeKey(candidate)
            when {
                key == normalizedQuery -> continue
                key.startsWith(normalizedQuery) -> prefixMatches.add(candidate)
                key.contains(normalizedQuery) -> substringMatches.add(candidate)
            }
        }
        return (prefixMatches + substringMatches).take(limit)
    }

    private fun isKnownUnit(raw: String): Boolean {
        val lower = raw.lowercase(Locale("pl"))
        return lower in knownUnits || lower.trimEnd('.') in knownUnits
    }
}
