package pl.shoplist.data.recipes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.shoplist.domain.model.ShoppingItem

class IngredientMatcherTest {

    @Test
    fun `matches Puszka fasoli and Fasola and other Polish inflections`() {
        assertTrue(IngredientMatcher.isMatch("Puszka fasoli", "Fasola"))
        assertTrue(IngredientMatcher.isMatch("Fasola", "Puszka fasoli"))
        assertTrue(IngredientMatcher.isMatch("Ząbek czosnku", "Czosnek"))
        assertTrue(IngredientMatcher.isMatch("Pomidory malinowe", "Pomidor"))
        assertTrue(IngredientMatcher.isMatch("Mąka pszenna", "Mąka"))
        assertTrue(IngredientMatcher.isMatch("Duża cebula", "2 cebule"))
    }

    @Test
    fun `does not confuse distinct variants like mleko kokosowe and mleko owsiane`() {
        assertFalse(IngredientMatcher.isMatch("Mleko kokosowe", "Mleko owsiane"))
        assertFalse(IngredientMatcher.isMatch("Papryka słodka", "Papryka ostra"))
        assertFalse(IngredientMatcher.isMatch("Cebula", "Czosnek"))
    }

    @Test
    fun `suggestMergedQuantity sums matching units and joins differing ones`() {
        assertEquals("350 g", IngredientMatcher.suggestMergedQuantity("200 g", "150 g"))
        assertEquals("3 szt.", IngredientMatcher.suggestMergedQuantity("1 szt.", "2 szt."))
        assertEquals("1 puszka + 200 g", IngredientMatcher.suggestMergedQuantity("1 puszka", "200 g"))
        assertEquals("200 g", IngredientMatcher.suggestMergedQuantity(null, "200 g"))
        assertEquals("2 puszki", IngredientMatcher.suggestMergedQuantity("2 puszki", null))
        assertEquals("", IngredientMatcher.suggestMergedQuantity(null, null))
    }

    @Test
    fun `merge planner detects conflicts against existing list and intra-recipe duplicates`() {
        val existing = listOf(
            ShoppingItem(
                id = "ex-1",
                listId = "list-1",
                name = "Puszka fasoli",
                quantity = "1 puszka",
                checked = false,
                updatedAt = "2026-11-29T08:00:00.000Z",
                updatedByUserId = "u1",
                authorName = null,
                pendingSync = false
            )
        )
        val incoming = listOf(
            PendingRecipeIngredient(0, "Fasola", "200 g"),
            PendingRecipeIngredient(1, "Cebula", "1 szt."),
            PendingRecipeIngredient(2, "Duża cebula", "1 szt."),
            PendingRecipeIngredient(3, "Kminek", "1 łyżeczka")
        )

        val analysis = RecipeMergePlanner.analyze(existing, incoming)
        assertEquals(2, analysis.conflicts.size)
        assertEquals(2, analysis.nonConflicting.size) // Cebula (idx 1) + Kminek (idx 3)

        val firstConflict = analysis.conflicts[0]
        assertEquals("ex-1", firstConflict.existingItemId)
        assertEquals("1 puszka + 200 g", firstConflict.mergedQuantity)

        val secondConflict = analysis.conflicts[1]
        assertEquals(1, secondConflict.anchorIncomingIndex)
        assertEquals("2 szt.", secondConflict.mergedQuantity)

        // User approves merging Fasola with custom qty "2 puszki", and declines merging Duża cebula
        val decisions = listOf(
            firstConflict.copy(merge = true, mergedQuantity = "2 puszki"),
            secondConflict.copy(merge = false)
        )
        val resolved = RecipeMergePlanner.resolve(analysis, decisions)

        assertEquals(listOf(Triple("ex-1", "Puszka fasoli", "2 puszki")), resolved.updatesExisting)
        assertEquals(
            listOf(
                "Cebula" to "1 szt.",
                "Kminek" to "1 łyżeczka",
                "Duża cebula" to "1 szt."
            ),
            resolved.itemsToInsert
        )
    }
}
