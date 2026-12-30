package pl.shoplist.domain.model

import java.text.Collator
import java.util.Locale

const val DEFAULT_SHOPPING_LIST_ID = "00000000-0000-4000-8000-000000000100"
const val DEFAULT_SHOPPING_LIST_NAME = "Zakupy"

data class ShoppingListSummary(
    val id: String,
    val name: String,
    val sortOrder: Int,
    val uncheckedCount: Int,
    val totalCount: Int,
    val pendingSync: Boolean,
    val isPrivate: Boolean = false,
    val isPinned: Boolean = false
) {
    /** True for the permanent default list that must never auto-expire or be deleted. */
    val isDefaultList: Boolean
        get() = id == DEFAULT_SHOPPING_LIST_ID

    /** True when the list has at least one item and all items have been checked off. */
    val isCompleted: Boolean
        get() = totalCount > 0 && uncheckedCount == 0
}

/**
 * Keeps the default "Zakupy" list first on the left, followed by active/empty lists,
 * and moves other completed lists to the right while preserving relative order.
 */
fun List<ShoppingListSummary>.sortedCompletedLast(): List<ShoppingListSummary> =
    sortedBy {
        when {
            it.isDefaultList -> 0
            !it.isCompleted -> 1
            else -> 2
        }
    }

data class ShoppingItem(
    val id: String,
    val listId: String,
    val name: String,
    val quantity: String?,
    val checked: Boolean,
    val updatedAt: String,
    val updatedByUserId: String,
    val authorName: String?,
    val pendingSync: Boolean
)

data class Member(
    val id: String,
    val displayName: String,
    val role: String
)

sealed interface AuthorFilter {
    data object All : AuthorFilter
    data object Others : AuthorFilter
    data object Mine : AuthorFilter
    data class ByAuthor(val userId: String) : AuthorFilter
}

enum class ItemSortMode {
    DEFAULT,
    BY_AUTHOR
}

data class AuthorSummary(
    val userId: String,
    val displayName: String,
    val totalCount: Int,
    val uncheckedCount: Int
)

private val polishCollator: Collator = Collator.getInstance(Locale("pl", "PL")).apply {
    strength = Collator.PRIMARY
}

fun summarizeOtherAuthors(
    items: List<ShoppingItem>,
    currentUserId: String,
    members: List<Member> = emptyList()
): List<AuthorSummary> {
    val memberNames = members.associate { it.id to it.displayName.trim() }
    val grouped = LinkedHashMap<String, MutableList<ShoppingItem>>()
    for (item in items) {
        if (item.updatedByUserId == currentUserId) continue
        grouped.getOrPut(item.updatedByUserId) { mutableListOf() }.add(item)
    }
    return grouped.entries.map { (userId, userItems) ->
        val name = userItems.firstNotNullOfOrNull { it.authorName?.trim()?.takeIf(String::isNotEmpty) }
            ?: memberNames[userId]?.takeIf(String::isNotEmpty)
            ?: "Domownik"
        AuthorSummary(
            userId = userId,
            displayName = name,
            totalCount = userItems.size,
            uncheckedCount = userItems.count { !it.checked }
        )
    }.sortedWith { a, b ->
        val cmp = polishCollator.compare(a.displayName, b.displayName)
        if (cmp != 0) cmp else a.userId.compareTo(b.userId)
    }
}

fun filterAndSortItems(
    items: List<ShoppingItem>,
    filter: AuthorFilter,
    sortMode: ItemSortMode,
    currentUserId: String,
    members: List<Member> = emptyList()
): List<ShoppingItem> {
    val filtered = when (filter) {
        AuthorFilter.All -> items
        AuthorFilter.Others -> items.filter { it.updatedByUserId != currentUserId }
        AuthorFilter.Mine -> items.filter { it.updatedByUserId == currentUserId }
        is AuthorFilter.ByAuthor -> items.filter { it.updatedByUserId == filter.userId }
    }
    if (sortMode != ItemSortMode.BY_AUTHOR || filtered.size <= 1) {
        return filtered
    }
    val memberNames = members.associate { it.id to it.displayName.trim() }
    fun authorLabel(item: ShoppingItem): String =
        item.authorName?.trim()?.takeIf(String::isNotEmpty)
            ?: memberNames[item.updatedByUserId]?.takeIf(String::isNotEmpty)
            ?: item.updatedByUserId

    return filtered.sortedWith { a, b ->
        val checkedCmp = a.checked.compareTo(b.checked)
        if (checkedCmp != 0) return@sortedWith checkedCmp

        val aIsMine = a.updatedByUserId == currentUserId
        val bIsMine = b.updatedByUserId == currentUserId
        if (aIsMine != bIsMine) return@sortedWith if (aIsMine) 1 else -1

        val nameCmp = polishCollator.compare(authorLabel(a), authorLabel(b))
        if (nameCmp != 0) return@sortedWith nameCmp

        a.updatedByUserId.compareTo(b.updatedByUserId)
    }
}
