package pl.shoplist.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.shoplist.core.TimeUtil
import pl.shoplist.domain.model.DEFAULT_SHOPPING_LIST_ID

class ListExpirationPolicyTest {

    private val baseMillis = 1_795_900_000_000L
    private val oneHour = ListExpirationPolicy.EXPIRATION_MILLIS

    @Test
    fun `expiration window is 1 hour`() {
        assertEquals(60L * 60L * 1000L, oneHour)
    }

    @Test
    fun `default Zakupy list never expires even if empty or checked for more than 1 hour`() {
        val oldIso = TimeUtil.toUtcIso(baseMillis - oneHour - 60_000L)

        assertFalse(
            ListExpirationPolicy.shouldExpire(
                listId = DEFAULT_SHOPPING_LIST_ID,
                listUpdatedAtIso = oldIso,
                uncheckedItemCount = 0,
                latestItemUpdatedAtIso = oldIso,
                nowMillis = baseMillis
            )
        )
    }

    @Test
    fun `list with unchecked items never expires`() {
        val oldIso = TimeUtil.toUtcIso(baseMillis - oneHour - 60_000L)

        assertFalse(
            ListExpirationPolicy.shouldExpire(
                listId = "11111111-1111-4111-8111-111111111111",
                listUpdatedAtIso = oldIso,
                uncheckedItemCount = 1,
                latestItemUpdatedAtIso = oldIso,
                nowMillis = baseMillis
            )
        )
    }

    @Test
    fun `empty list expires 1 hour after creation or last item removal`() {
        val listId = "11111111-1111-4111-8111-111111111111"
        val olderList = TimeUtil.toUtcIso(baseMillis - oneHour - 120_000L)
        val recentRemoval = TimeUtil.toUtcIso(baseMillis - oneHour + 30_000L)
        val expiredRemoval = TimeUtil.toUtcIso(baseMillis - oneHour)

        assertFalse(
            ListExpirationPolicy.shouldExpire(
                listId = listId,
                listUpdatedAtIso = olderList,
                uncheckedItemCount = 0,
                latestItemUpdatedAtIso = recentRemoval,
                nowMillis = baseMillis
            )
        )

        assertTrue(
            ListExpirationPolicy.shouldExpire(
                listId = listId,
                listUpdatedAtIso = olderList,
                uncheckedItemCount = 0,
                latestItemUpdatedAtIso = expiredRemoval,
                nowMillis = baseMillis
            )
        )

        assertTrue(
            ListExpirationPolicy.shouldExpire(
                listId = listId,
                listUpdatedAtIso = olderList,
                uncheckedItemCount = 0,
                latestItemUpdatedAtIso = null,
                nowMillis = baseMillis
            )
        )
    }

    @Test
    fun `fully checked list expires 1 hour after last item check`() {
        val listId = "22222222-2222-4222-8222-222222222222"
        val oldList = TimeUtil.toUtcIso(baseMillis - oneHour - 600_000L)
        val checkedRecently = TimeUtil.toUtcIso(baseMillis - 60_000L)
        val checkedThreeHoursAgo = TimeUtil.toUtcIso(baseMillis - oneHour)

        assertFalse(
            ListExpirationPolicy.shouldExpire(
                listId = listId,
                listUpdatedAtIso = oldList,
                uncheckedItemCount = 0,
                latestItemUpdatedAtIso = checkedRecently,
                nowMillis = baseMillis
            )
        )

        assertTrue(
            ListExpirationPolicy.shouldExpire(
                listId = listId,
                listUpdatedAtIso = oldList,
                uncheckedItemCount = 0,
                latestItemUpdatedAtIso = checkedThreeHoursAgo,
                nowMillis = baseMillis
            )
        )
    }

    @Test
    fun `pinned list never expires even when empty or fully checked after 1 hour`() {
        val oldIso = TimeUtil.toUtcIso(baseMillis - oneHour - 600_000L)

        assertFalse(
            ListExpirationPolicy.shouldExpire(
                listId = "33333333-3333-4333-8333-333333333333",
                listUpdatedAtIso = oldIso,
                uncheckedItemCount = 0,
                latestItemUpdatedAtIso = oldIso,
                nowMillis = baseMillis,
                isPinned = true
            )
        )
    }
}
