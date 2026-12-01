package pl.shoplist.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.shoplist.data.local.entity.ShoppingItemEntity
import pl.shoplist.data.sync.RemoteItemChange

class NotificationFormatterTest {

    private val members = mapOf(
        "u-ania" to "Ania",
        "u-tomek" to "Tomek",
        "u-kuba" to "Kuba"
    )

    private fun item(
        id: String,
        name: String,
        checked: Boolean = false,
        deleted: Boolean = false,
        userId: String = "u-ania",
        deviceId: String = "dev-ania"
    ) = ShoppingItemEntity(
        id = id,
        listId = "list-1",
        name = name,
        quantity = "1 szt.",
        checked = checked,
        deleted = deleted,
        updatedAt = "2026-11-28T15:30:00.000Z",
        updatedByUserId = userId,
        updatedByDeviceId = deviceId,
        version = 10L
    )

    @Test
    fun `classify ignores own device changes`() {
        val change = RemoteItemChange(
            previous = null,
            current = item("i1", "Mleko", deviceId = "my-device")
        )
        assertNull(NotificationFormatter.classify(change, myDeviceId = "my-device", membersById = members))
    }

    @Test
    fun `classify detects added, deleted, and checked actions with Polish gender`() {
        val added = NotificationFormatter.classify(
            RemoteItemChange(null, item("i1", "Mleko", userId = "u-ania", deviceId = "dev-ania")),
            myDeviceId = "my-device",
            membersById = members
        )!!
        assertEquals(ChangeAction.ADDED, added.action)

        val deleted = NotificationFormatter.classify(
            RemoteItemChange(item("i2", "Masło"), item("i2", "Masło", deleted = true, userId = "u-tomek", deviceId = "dev-tomek")),
            myDeviceId = "my-device",
            membersById = members
        )!!
        assertEquals(ChangeAction.DELETED, deleted.action)

        val checked = NotificationFormatter.classify(
            RemoteItemChange(item("i3", "Chleb"), item("i3", "Chleb", checked = true, userId = "u-kuba", deviceId = "dev-kuba")),
            myDeviceId = "my-device",
            membersById = members
        )!!
        assertEquals(ChangeAction.CHECKED, checked.action)

        val plan = NotificationFormatter.formatPlan(listOf(added, deleted, checked), silentUpdate = false)!!
        assertEquals(3, plan.lines.size)
        assertTrue(plan.lines.contains("Ania dodała: Mleko"))
        assertTrue(plan.lines.contains("Tomek usunął: Masło"))
        assertTrue(plan.lines.contains("Kuba kupił: Chleb"))
    }

    @Test
    fun `formatPlan summarizes 4 or more items concisely`() {
        val entries = listOf(
            NotificationEntry("u-ania", "Ania", "1", "Dynia", ChangeAction.ADDED),
            NotificationEntry("u-ania", "Ania", "2", "Mleko kokosowe", ChangeAction.ADDED),
            NotificationEntry("u-ania", "Ania", "3", "Imbir", ChangeAction.ADDED),
            NotificationEntry("u-ania", "Ania", "4", "Chili", ChangeAction.ADDED)
        )
        val plan = NotificationFormatter.formatPlan(entries, silentUpdate = false)!!
        assertEquals(listOf("Ania dodała: Dynia, Mleko kokosowe i 2 innych"), plan.lines)
    }

    @Test
    fun `aggregator groups bursts within 10s silently and resets after window`() {
        val aggregator = NotificationAggregator(windowMillis = 10_000L)
        val first = aggregator.addAndBuildPlan(
            listOf(NotificationEntry("u-ania", "Ania", "1", "Mleko", ChangeAction.ADDED)),
            nowMillis = 1_000L
        )
        assertNotNull(first)
        assertFalse(first!!.silentUpdate)
        assertEquals(listOf("Ania dodała: Mleko"), first.lines)

        val second = aggregator.addAndBuildPlan(
            listOf(NotificationEntry("u-ania", "Ania", "2", "Chleb", ChangeAction.ADDED)),
            nowMillis = 6_000L
        )
        assertNotNull(second)
        assertTrue(second!!.silentUpdate)
        assertEquals(listOf("Ania dodała: Mleko, Chleb"), second.lines)

        val afterWindow = aggregator.addAndBuildPlan(
            listOf(NotificationEntry("u-tomek", "Tomek", "3", "Masło", ChangeAction.DELETED)),
            nowMillis = 20_000L
        )
        assertNotNull(afterWindow)
        assertFalse(afterWindow!!.silentUpdate)
        assertEquals(listOf("Tomek usunął: Masło"), afterWindow.lines)
    }
}
