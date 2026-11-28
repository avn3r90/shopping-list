package pl.shoplist.domain.model

data class ShoppingListSummary(
    val id: String,
    val name: String,
    val sortOrder: Int,
    val uncheckedCount: Int,
    val totalCount: Int,
    val pendingSync: Boolean
)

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
