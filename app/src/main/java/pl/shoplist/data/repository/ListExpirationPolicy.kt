package pl.shoplist.data.repository

import pl.shoplist.core.TimeUtil
import pl.shoplist.domain.model.DEFAULT_SHOPPING_LIST_ID

/**
 * Determines when a shopping list should auto-expire and disappear.
 *
 * Rules:
 * - The default "Zakupy" list ([DEFAULT_SHOPPING_LIST_ID]) never expires.
 * - Any other list expires 1 hour after its last activity if it is either empty
 *   or has all active items checked off.
 */
object ListExpirationPolicy {
    const val EXPIRATION_MILLIS: Long = 1L * 60L * 60L * 1000L

    fun shouldExpire(
        listId: String,
        listUpdatedAtIso: String,
        uncheckedItemCount: Int,
        latestItemUpdatedAtIso: String?,
        nowMillis: Long,
        isPinned: Boolean = false
    ): Boolean {
        if (listId == DEFAULT_SHOPPING_LIST_ID || isPinned) return false
        if (uncheckedItemCount > 0) return false
        val listMillis = TimeUtil.parseUtcIsoMillis(listUpdatedAtIso) ?: return false
        val itemMillis = latestItemUpdatedAtIso?.let(TimeUtil::parseUtcIsoMillis)
        val lastActivityMillis = if (itemMillis != null) maxOf(listMillis, itemMillis) else listMillis
        return (nowMillis - lastActivityMillis) >= EXPIRATION_MILLIS
    }
}
