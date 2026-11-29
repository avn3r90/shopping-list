package pl.shoplist.domain.model

const val DEFAULT_SHOPPING_LIST_ID = "00000000-0000-4000-8000-000000000100"
const val DEFAULT_SHOPPING_LIST_NAME = "Zakupy"

data class ShoppingListSummary(
    val id: String,
    val name: String,
    val sortOrder: Int,
    val uncheckedCount: Int,
    val totalCount: Int,
    val pendingSync: Boolean,
    val isPrivate: Boolean = false
) {
    /** True for the permanent default list that must never auto-expire or be deleted. */
    val isDefaultList: Boolean
        get() = id == DEFAULT_SHOPPING_LIST_ID

    /** True when the list has at least one item and all items have been checked off. */
    val isCompleted: Boolean
        get() = totalCount > 0 && uncheckedCount == 0
}

/** Moves completed lists to the right while preserving relative order within each group. */
fun List<ShoppingListSummary>.sortedCompletedLast(): List<ShoppingListSummary> =
    sortedBy { it.isCompleted }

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
