package pl.shoplist.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.shoplist.domain.model.ShoppingItem

class StoreRouteSorterTest {

    private fun item(id: String, name: String, checked: Boolean = false) = ShoppingItem(
        id = id,
        listId = "l1",
        name = name,
        quantity = null,
        checked = checked,
        updatedAt = "2026-12-05T10:00:00Z",
        updatedByUserId = "u1",
        authorName = "Ja",
        pendingSync = false
    )

    @Test
    fun `normalizeKey normalizes case, whitespace and edge punctuation`() {
        assertEquals("mleko 2%", StoreRouteSorter.normalizeKey("  Mleko   2% ! "))
        assertEquals("chleb żytni", StoreRouteSorter.normalizeKey("Chleb żytni"))
    }

    @Test
    fun `nextRankScore learns relative order and adapts via EMA`() {
        assertNull(StoreRouteSorter.nextRankScore(null, 0, 0, totalActiveCount = 1))

        val first = StoreRouteSorter.nextRankScore(null, 0, checkedBeforeCount = 0, totalActiveCount = 5)
        assertEquals(0.0, first!!.first, 0.0001)
        assertEquals(1, first.second)

        val last = StoreRouteSorter.nextRankScore(null, 0, checkedBeforeCount = 4, totalActiveCount = 5)
        assertEquals(1.0, last!!.first, 0.0001)

        val adapted = StoreRouteSorter.nextRankScore(0.0, 1, checkedBeforeCount = 2, totalActiveCount = 5)
        assertTrue(adapted!!.first in 0.19..0.21)
        assertEquals(2, adapted.second)
    }

    @Test
    fun `sortItems orders known unchecked by route score, then unknown, then checked`() {
        val items = listOf(
            item("1", "Masło"),
            item("2", "Kawa"),
            item("3", "Banany"),
            item("4", "Chleb"),
            item("5", "Ser", checked = true)
        )
        val routeScores = mapOf(
            "banany" to 0.1,
            "chleb" to 0.4,
            "masło" to 0.8
        )

        val sorted = StoreRouteSorter.sortItems(items, routeScores, enabled = true)
        assertEquals(listOf("Banany", "Chleb", "Masło", "Kawa", "Ser"), sorted.map { it.name })

        val disabled = StoreRouteSorter.sortItems(items, routeScores, enabled = false)
        assertEquals(items, disabled)
    }
}
