package pl.shoplist.data.recipes

import java.text.Normalizer
import kotlin.math.abs

/**
 * Matches recipe ingredient names against existing shopping list items (Polish inflection-aware)
 * and suggests combined quantities when merging overlapping ingredients.
 */
object IngredientMatcher {

    private val DIACRITICS_MAP = mapOf(
        'ą' to 'a', 'ć' to 'c', 'ę' to 'e', 'ł' to 'l', 'ń' to 'n',
        'ó' to 'o', 'ś' to 's', 'ź' to 'z', 'ż' to 'z'
    )

    private val STOP_WORDS = setOf(
        "puszka", "puszki", "puszek", "puszce",
        "sloik", "sloiki", "sloikow", "sloiku",
        "opakowanie", "opakowania", "opakowan", "op",
        "karton", "kartonik", "butelka", "butelki",
        "kostka", "kostki", "kostek",
        "peczek", "peczki", "peczkow",
        "glowka", "glowki", "glowek",
        "zabek", "zabki", "zabkow",
        "szczypta", "szczypty", "szklanka", "szklanki", "szklanek",
        "lyzka", "lyzki", "lyzek", "lyzeczka", "lyzeczki", "lyzeczek",
        "plaster", "plastry", "plastrow", "plasterek", "plasterki",
        "garsc", "garsci", "kawal", "kawalek", "kawalki",
        "kg", "g", "dag", "dkg", "ml", "l", "szt", "ok",
        "duza", "duzy", "duze", "maly", "mala", "male", "sredni", "srednia", "srednie",
        "swieza", "swiezy", "swieze", "swiezych",
        "suszona", "suszony", "suszone", "suszonych",
        "mrozona", "mrozony", "mrozone", "mrozonych",
        "konserwowa", "konserwowy", "konserwowe",
        "w", "we", "z", "ze", "do", "na", "i", "lub", "albo", "od", "bez"
    )

    // Ordered longest-first so suffix stripping matches greedily once.
    private val POLISH_SUFFIXES = listOf(
        "iami", "owie", "owej", "iego", "ego", "emu", "ych", "ymi", "imi",
        "ach", "ami", "owi", "owa", "owe", "owy",
        "ow", "om", "em", "ie", "iu", "ia",
        "y", "i", "a", "e", "u", "o"
    )

    private val QTY_UNIT_REGEX = Regex("""^\s*(\d+(?:[.,]\d+)?)\s*(.*)$""")

    /**
     * Returns true when two ingredient names likely refer to the same product
     * (e.g. "Puszka fasoli" and "Fasola", "Czosnek" and "Ząbek czosnku").
     */
    fun isMatch(first: String, second: String): Boolean {
        val normA = normalizeRaw(first)
        val normB = normalizeRaw(second)
        if (normA.isEmpty() || normB.isEmpty()) return false
        if (normA == normB) return true

        val stemsA = extractStems(normA)
        val stemsB = extractStems(normB)
        if (stemsA.isEmpty() || stemsB.isEmpty()) return false

        return isSubsetMatching(stemsA, stemsB) || isSubsetMatching(stemsB, stemsA)
    }

    private fun isSubsetMatching(smaller: List<String>, larger: List<String>): Boolean {
        if (smaller.size > larger.size) return false
        return smaller.all { s -> larger.any { l -> stemsEqualOrClose(s, l) } }
    }

    private fun stemsEqualOrClose(a: String, b: String): Boolean {
        if (a == b) return true
        val minLen = minOf(a.length, b.length)
        if (minLen < 4) return false
        if (a.startsWith(b) || b.startsWith(a)) {
            return abs(a.length - b.length) <= 2
        }
        return levenshtein(a, b) == 1 && minLen >= 5
    }

    fun normalizeRaw(input: String): String {
        val lower = input.lowercase().trim()
        val mapped = buildString(lower.length) {
            for (ch in lower) {
                val repl = DIACRITICS_MAP[ch]
                if (repl != null) {
                    append(repl)
                } else {
                    append(ch)
                }
            }
        }
        val ascii = Normalizer.normalize(mapped, Normalizer.Form.NFD)
            .replace(Regex("""\p{Mn}+"""), "")
        return ascii
            .replace(Regex("""[^\p{Alnum}\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    fun extractStems(normalized: String): List<String> {
        val tokens = normalized.split(' ')
            .filter { it.isNotBlank() && !it.all(Char::isDigit) && it !in STOP_WORDS }
        val rawTokens = if (tokens.isNotEmpty()) tokens else normalized.split(' ').filter { it.isNotBlank() }
        return rawTokens.map(::stemPolish).distinct()
    }

    private fun stemPolish(token: String): String {
        if (token.length < 4) return token
        for (suffix in POLISH_SUFFIXES) {
            if (token.length - suffix.length >= 3 && token.endsWith(suffix)) {
                val cut = token.dropLast(suffix.length)
                // Handle fleeting 'e' in words like czosnek -> czosnk
                return if (cut.length >= 5 && cut[cut.length - 2] == 'e') {
                    val last = cut.last()
                    if (last == 'k' || last == 'l' || last == 'r' || last == 'c') {
                        cut.dropLast(2) + last
                    } else {
                        cut
                    }
                } else {
                    cut
                }
            }
        }
        return token
    }

    /**
     * Suggests a combined quantity string when merging an existing item quantity with an incoming one.
     * Sums numeric values automatically when units match; otherwise joins both parts cleanly.
     */
    fun suggestMergedQuantity(existingQty: String?, incomingQty: String?): String {
        val first = existingQty?.trim()?.takeIf { it.isNotEmpty() }
        val second = incomingQty?.trim()?.takeIf { it.isNotEmpty() }
        if (first == null && second == null) return ""
        if (first == null) return second!!
        if (second == null) return first

        val parsedA = parseQtyAndUnit(first)
        val parsedB = parseQtyAndUnit(second)
        if (parsedA != null && parsedB != null) {
            val (valA, unitA) = parsedA
            val (valB, unitB) = parsedB
            val normUnitA = normalizeRaw(unitA)
            val normUnitB = normalizeRaw(unitB)
            if (normUnitA == normUnitB) {
                val sumStr = RecipeScaler.formatPolishNumber(valA + valB)
                val displayUnit = unitA.ifEmpty { unitB }
                return if (displayUnit.isEmpty()) sumStr else "$sumStr $displayUnit"
            }
        }
        return if (first.equals(second, ignoreCase = true)) {
            first
        } else {
            "$first + $second"
        }
    }

    private fun parseQtyAndUnit(raw: String): Pair<Double, String>? {
        val match = QTY_UNIT_REGEX.matchEntire(raw) ?: return null
        val num = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val unit = match.groupValues[2].trim()
        return num to unit
    }

    private fun levenshtein(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + cost)
                prev = temp
            }
        }
        return dp[b.length]
    }
}
