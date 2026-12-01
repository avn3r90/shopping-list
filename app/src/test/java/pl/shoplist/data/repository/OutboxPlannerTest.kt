package pl.shoplist.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.shoplist.data.local.entity.MutationType
import pl.shoplist.data.local.entity.ShoppingItemEntity
import pl.shoplist.data.local.entity.ShoppingListEntity

class OutboxPlannerTest {

    @Test
    fun `planItemUpsert serializes full item payload`() {
        val item = ShoppingItemEntity(
            id = "item-1",
            listId = "list-1",
            name = "Mleko",
            quantity = "2 l",
            checked = true,
            updatedAt = "2026-11-28T15:30:00.000Z",
            updatedByUserId = "user-1",
            updatedByDeviceId = "dev-1",
            version = 0L
        )

        val mutation = OutboxPlanner.planItemUpsert(item, nowMillis = 1234L)

        assertEquals(MutationType.ITEM_UPSERT, mutation.type)
        assertEquals("item-1", mutation.entityId)
        assertEquals("2026-11-28T15:30:00.000Z", mutation.updatedAt)
        assertTrue(mutation.payloadJson.contains("\"list_id\":\"list-1\""))
        assertTrue(mutation.payloadJson.contains("\"name\":\"Mleko\""))
        assertTrue(mutation.payloadJson.contains("\"quantity\":\"2 l\""))
        assertTrue(mutation.payloadJson.contains("\"checked\":true"))
    }

    @Test
    fun `planItemDelete drops pending mutation when item was never synced`() {
        val item = ShoppingItemEntity(
            id = "item-1",
            listId = "list-1",
            name = "Mleko",
            deleted = true,
            updatedAt = "2026-11-28T15:31:00.000Z",
            updatedByUserId = "user-1",
            updatedByDeviceId = "dev-1",
            version = 0L
        )
        val pending = listOf(OutboxPlanner.planItemUpsert(item.copy(deleted = false), nowMillis = 1000L))

        val decision = OutboxPlanner.planItemDelete(item, pending, nowMillis = 2000L)

        assertEquals(OutboxAction.DROP_ALL_FOR_ENTITY, decision.action)
        assertNull(decision.mutation)
    }

    @Test
    fun `planItemDelete creates item_delete when item already exists on server`() {
        val item = ShoppingItemEntity(
            id = "item-1",
            listId = "list-1",
            name = "Mleko",
            deleted = true,
            updatedAt = "2026-11-28T15:31:00.000Z",
            updatedByUserId = "user-1",
            updatedByDeviceId = "dev-1",
            version = 42L
        )

        val decision = OutboxPlanner.planItemDelete(item, existingPending = emptyList(), nowMillis = 2000L)

        assertEquals(OutboxAction.INSERT_NEW, decision.action)
        assertNotNull(decision.mutation)
        assertEquals(MutationType.ITEM_DELETE, decision.mutation?.type)
        assertTrue(decision.mutation?.payloadJson?.contains("\"list_id\":\"list-1\"") == true)
    }

    @Test
    fun `planListDelete drops pending mutation when list was never synced`() {
        val list = ShoppingListEntity(
            id = "list-1",
            name = "Nowa",
            deleted = true,
            updatedAt = "2026-11-28T15:31:00.000Z",
            updatedByUserId = "user-1",
            updatedByDeviceId = "dev-1",
            version = 0L
        )
        val pending = listOf(OutboxPlanner.planListUpsert(list.copy(deleted = false), nowMillis = 1000L))

        val decision = OutboxPlanner.planListDelete(list, pending, nowMillis = 2000L)

        assertEquals(OutboxAction.DROP_ALL_FOR_ENTITY, decision.action)
        assertNull(decision.mutation)
    }

    @Test
    fun `planListUpsert serializes is_private and is_pinned flags`() {
        val list = ShoppingListEntity(
            id = "list-priv",
            name = "Moja prywatna",
            sortOrder = 2,
            isPrivate = true,
            isPinned = true,
            updatedAt = "2026-11-29T09:00:00.000Z",
            updatedByUserId = "user-1",
            updatedByDeviceId = "dev-1",
            version = 0L
        )

        val mutation = OutboxPlanner.planListUpsert(list, nowMillis = 1234L)

        assertEquals(MutationType.LIST_UPSERT, mutation.type)
        assertTrue(mutation.payloadJson.contains("\"name\":\"Moja prywatna\""))
        assertTrue(mutation.payloadJson.contains("\"sort_order\":2"))
        assertTrue(mutation.payloadJson.contains("\"is_private\":true"))
        assertTrue(mutation.payloadJson.contains("\"is_pinned\":true"))
    }
}
