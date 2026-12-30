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

    private fun sampleItem(
        id: String,
        userId: String,
        authorName: String?,
        checked: Boolean = false
    ) = ShoppingItem(
        id = id,
        listId = "list-1",
        name = "Produkt $id",
        quantity = null,
        checked = checked,
        updatedAt = "2026-12-30T10:00:00.000Z",
        updatedByUserId = userId,
        authorName = authorName,
        pendingSync = false
    )

    @Test
    fun `summarizeOtherAuthors excludes current user and sorts alphabetically`() {
        val items = listOf(
            sampleItem("1", "me", "Ja"),
            sampleItem("2", "u-tomek", "Tomek", checked = false),
            sampleItem("3", "u-ania", "Ania", checked = false),
            sampleItem("4", "u-ania", "Ania", checked = true),
            sampleItem("5", "u-tomek", null, checked = true)
        )

        val authors = summarizeOtherAuthors(items, currentUserId = "me")

        assertEquals(listOf("u-ania", "u-tomek"), authors.map { it.userId })
        assertEquals(listOf("Ania", "Tomek"), authors.map { it.displayName })
        assertEquals(listOf(2, 2), authors.map { it.totalCount })
        assertEquals(listOf(1, 1), authors.map { it.uncheckedCount })
    }

    @Test
    fun `filterAndSortItems filters by All, Others, Mine, and ByAuthor`() {
        val items = listOf(
            sampleItem("1", "me", "Ja"),
            sampleItem("2", "u-ania", "Ania"),
            sampleItem("3", "u-tomek", "Tomek")
        )

        assertEquals(
            listOf("1", "2", "3"),
            filterAndSortItems(items, AuthorFilter.All, ItemSortMode.DEFAULT, "me").map { it.id }
        )
        assertEquals(
            listOf("2", "3"),
            filterAndSortItems(items, AuthorFilter.Others, ItemSortMode.DEFAULT, "me").map { it.id }
        )
        assertEquals(
            listOf("1"),
            filterAndSortItems(items, AuthorFilter.Mine, ItemSortMode.DEFAULT, "me").map { it.id }
        )
        assertEquals(
            listOf("2"),
            filterAndSortItems(items, AuthorFilter.ByAuthor("u-ania"), ItemSortMode.DEFAULT, "me").map { it.id }
        )
    }

    @Test
    fun `filterAndSortItems BY_AUTHOR groups others first alphabetically then mine while keeping checked last`() {
        val items = listOf(
            sampleItem("1", "me", "Ja", checked = false),
            sampleItem("2", "u-tomek", "Tomek", checked = false),
            sampleItem("3", "u-ania", "Ania", checked = true),
            sampleItem("4", "u-ania", "Ania", checked = false),
            sampleItem("5", "u-tomek", "Tomek", checked = false),
            sampleItem("6", "me", "Ja", checked = true)
        )

        val sorted = filterAndSortItems(items, AuthorFilter.All, ItemSortMode.BY_AUTHOR, "me")

        assertEquals(listOf("4", "2", "5", "1", "3", "6"), sorted.map { it.id })
    }
}
