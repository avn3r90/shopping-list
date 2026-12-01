package pl.shoplist.data.recipes

import pl.shoplist.domain.model.ShoppingItem

data class PendingRecipeIngredient(
    val index: Int,
    val name: String,
    val quantity: String?
)

data class RecipeMergeConflict(
    val conflictId: String,
    val existingItemId: String?,
    val anchorIncomingIndex: Int?,
    val existingName: String,
    val existingQuantity: String?,
    val incomingIndex: Int,
    val incomingName: String,
    val incomingQuantity: String?,
    val merge: Boolean = true,
    val mergedQuantity: String
)

data class MergeAnalysis(
    val conflicts: List<RecipeMergeConflict>,
    val nonConflicting: List<PendingRecipeIngredient>
)

data class ResolvedMergeBatch(
    val updatesExisting: List<Triple<String, String, String?>>,
    val itemsToInsert: List<Pair<String, String?>>
)

object RecipeMergePlanner {

    fun analyze(
        existingUncheckedItems: List<ShoppingItem>,
        incoming: List<PendingRecipeIngredient>
    ): MergeAnalysis {
        val conflicts = mutableListOf<RecipeMergeConflict>()
        val nonConflicting = mutableListOf<PendingRecipeIngredient>()

        // Track cumulative quantity hints if multiple incoming items hit the same existing item
        val existingLatestQty = existingUncheckedItems.associate { it.id to it.quantity }.toMutableMap()
        val anchorLatestQty = mutableMapOf<Int, String?>()

        for (item in incoming) {
            val matchedExisting = existingUncheckedItems.firstOrNull {
                IngredientMatcher.isMatch(it.name, item.name)
            }
            if (matchedExisting != null) {
                val baseQty = existingLatestQty[matchedExisting.id]
                val suggested = IngredientMatcher.suggestMergedQuantity(baseQty, item.quantity)
                existingLatestQty[matchedExisting.id] = suggested.ifBlank { null }
                conflicts.add(
                    RecipeMergeConflict(
                        conflictId = "ex_${matchedExisting.id}_${item.index}",
                        existingItemId = matchedExisting.id,
                        anchorIncomingIndex = null,
                        existingName = matchedExisting.name,
                        existingQuantity = baseQty,
                        incomingIndex = item.index,
                        incomingName = item.name,
                        incomingQuantity = item.quantity,
                        merge = true,
                        mergedQuantity = suggested
                    )
                )
                continue
            }

            val matchedAnchor = nonConflicting.firstOrNull {
                IngredientMatcher.isMatch(it.name, item.name)
            }
            if (matchedAnchor != null) {
                val baseQty = anchorLatestQty[matchedAnchor.index] ?: matchedAnchor.quantity
                val suggested = IngredientMatcher.suggestMergedQuantity(baseQty, item.quantity)
                anchorLatestQty[matchedAnchor.index] = suggested.ifBlank { null }
                conflicts.add(
                    RecipeMergeConflict(
                        conflictId = "in_${matchedAnchor.index}_${item.index}",
                        existingItemId = null,
                        anchorIncomingIndex = matchedAnchor.index,
                        existingName = matchedAnchor.name,
                        existingQuantity = baseQty,
                        incomingIndex = item.index,
                        incomingName = item.name,
                        incomingQuantity = item.quantity,
                        merge = true,
                        mergedQuantity = suggested
                    )
                )
                continue
            }

            nonConflicting.add(item)
            anchorLatestQty[item.index] = item.quantity
        }

        return MergeAnalysis(conflicts = conflicts, nonConflicting = nonConflicting)
    }

    fun resolve(
        analysis: MergeAnalysis,
        decisions: List<RecipeMergeConflict>
    ): ResolvedMergeBatch {
        val updatesById = linkedMapOf<String, Pair<String, String?>>()
        val anchorUpdatedQty = mutableMapOf<Int, String?>()
        val extraInserts = mutableListOf<Pair<String, String?>>()

        for (decision in decisions) {
            if (!decision.merge) {
                extraInserts.add(decision.incomingName to decision.incomingQuantity)
                continue
            }
            val chosenQty = decision.mergedQuantity.trim().takeIf { it.isNotEmpty() }
            val existingId = decision.existingItemId
            val anchorIdx = decision.anchorIncomingIndex
            if (existingId != null) {
                updatesById[existingId] = decision.existingName to chosenQty
            } else if (anchorIdx != null) {
                anchorUpdatedQty[anchorIdx] = chosenQty
            }
        }

        val baseInserts = analysis.nonConflicting.map { item ->
            val finalQty = if (item.index in anchorUpdatedQty) {
                anchorUpdatedQty[item.index]
            } else {
                item.quantity
            }
            item.name to finalQty
        }

        return ResolvedMergeBatch(
            updatesExisting = updatesById.map { (id, pair) -> Triple(id, pair.first, pair.second) },
            itemsToInsert = baseInserts + extraInserts
        )
    }
}
