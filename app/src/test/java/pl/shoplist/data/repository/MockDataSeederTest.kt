package pl.shoplist.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MockDataSeederTest {

    @Test
    fun `seed data has valid lists, items and members`() {
        val members = MockDataSeeder.members()
        val lists = MockDataSeeder.lists()
        val items = MockDataSeeder.items()

        assertTrue(members.isNotEmpty())
        assertEquals(3, lists.size)
        assertTrue(items.isNotEmpty())

        val listIds = lists.map { it.id }.toSet()
        assertTrue(items.all { it.listId in listIds })
        assertTrue(items.any { !it.checked })
        assertTrue(items.any { it.checked })
    }
}
