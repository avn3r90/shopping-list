package pl.shoplist.data.repository

import pl.shoplist.domain.model.ShoppingItem
import java.util.Locale

object StoreRouteSorter {
    private val whitespaceRe = Regex("""\s+""")
    private val edgePunctRe = Regex("""^[.,;:!?()\[\]\s]+|[.,;:!?()\[\]\s]+$""")

    fun normalizeKey(rawName: String): String {
        val cleaned = edgePunctRe.replace(rawName.trim(), "")
        return whitespaceRe.replace(cleaned, " ").lowercase(Locale("pl"))
    }

    /**
     * Computes updated EMA rank score in [0.0, 1.0] for an item checked off during a trip.
     * Returns null when there is only 1 active item on the list and no prior samples
     * (so single-item lists don't skew route positions).
     */
    fun nextRankScore(
        existingScore: Double?,
        existingSamples: Int,
        checkedBeforeCount: Int,
        totalActiveCount: Int
    ): Pair<Double, Int>? {
        if (totalActiveCount <= 1) {
            return if (existingScore != null) {
                existingScore to (existingSamples + 1)
            } else {
                null
            }
        }
        val denom = (totalActiveCount - 1).coerceAtLeast(1).toDouble()
        val observation = (checkedBeforeCount.coerceIn(0, totalActiveCount - 1)) / denom
        if (existingScore == null || existingSamples <= 0) {
            return observation to 1
        }
        val updated = (0.6 * existingScore) + (0.4 * observation)
        return updated to (existingSamples + 1)
    }

    /**
     * Sorts unchecked items with known route scores first (ascending from 0.0 -> 1.0),
     * followed by unknown unchecked items (preserving original order),
     * and checked items last (preserving original order).
     */
    fun sortItems(
        items: List<ShoppingItem>,
        routeScores: Map<String, Double>,
        enabled: Boolean
    ): List<ShoppingItem> {
        if (!enabled || items.size <= 1 || routeScores.isEmpty()) return items

        val unchecked = items.filter { !it.checked }
        val checked = items.filter { it.checked }

        val knownUnchecked = mutableListOf<Pair<Double, ShoppingItem>>()
        val unknownUnchecked = mutableListOf<ShoppingItem>()

        for (item in unchecked) {
            val score = routeScores[normalizeKey(item.name)]
            if (score != null) {
                knownUnchecked.add(score to item)
            } else {
                unknownUnchecked.add(item)
            }
        }

        val sortedKnown = knownUnchecked
            .sortedBy { it.first }
            .map { it.second }

        return sortedKnown + unknownUnchecked + checked
    }
}
