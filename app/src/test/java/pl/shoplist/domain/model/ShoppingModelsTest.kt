package pl.shoplist.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShoppingModelsTest {

    @Test
    fun `isDefaultList matches permanent Zakupy identifier`() {
        val defaultList = ShoppingListSummary(DEFAULT_SHOPPING_LIST_ID, DEFAULT_SHOPPING_LIST_NAME, 0, 0, 0, false)
        val customList = ShoppingListSummary("other-id", "Zakupy", 1, 0, 0, false)

        assertTrue(defaultList.isDefaultList)
        assertFalse(customList.isDefaultList)
    }

    @Test
    fun `isCompleted is true only when list has items and all are checked`() {
        val emptyList = ShoppingListSummary("1", "Pusta", 0, uncheckedCount = 0, totalCount = 0, pendingSync = false)
        val activeList = ShoppingListSummary("2", "Aktywna", 1, uncheckedCount = 2, totalCount = 5, pendingSync = false)
        val completedList = ShoppingListSummary("3", "Ukończona", 2, uncheckedCount = 0, totalCount = 4, pendingSync = false)

        assertFalse(emptyList.isCompleted)
        assertFalse(activeList.isCompleted)
        assertTrue(completedList.isCompleted)
    }

    @Test
    fun `sortedCompletedLast moves completed lists to the end while keeping default Zakupy first`() {
        val completedDefault = ShoppingListSummary(
            DEFAULT_SHOPPING_LIST_ID,
            DEFAULT_SHOPPING_LIST_NAME,
            0,
            uncheckedCount = 0,
            totalCount = 2,
            pendingSync = false
        )
        val completed1 = ShoppingListSummary("c1", "Apteka", 0, uncheckedCount = 0, totalCount = 2, pendingSync = false)
        val active1 = ShoppingListSummary("a1", "Zakupy 2", 1, uncheckedCount = 3, totalCount = 5, pendingSync = false)
        val empty = ShoppingListSummary("e1", "Nowa pusta", 2, uncheckedCount = 0, totalCount = 0, pendingSync = false)
        val completed2 = ShoppingListSummary("c2", "Budowlany", 3, uncheckedCount = 0, totalCount = 1, pendingSync = false)
        val active2 = ShoppingListSummary("a2", "Weekend", 4, uncheckedCount = 1, totalCount = 1, pendingSync = false)

        val result = listOf(completed1, active1, completedDefault, empty, completed2, active2).sortedCompletedLast()

        assertEquals(
            listOf(DEFAULT_SHOPPING_LIST_ID, "a1", "e1", "a2", "c1", "c2"),
            result.map { it.id }
        )
    }
}
