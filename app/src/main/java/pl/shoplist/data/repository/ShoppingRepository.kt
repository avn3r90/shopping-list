package pl.shoplist.data.repository

import kotlinx.coroutines.flow.Flow
import pl.shoplist.domain.model.Member
import pl.shoplist.domain.model.ShoppingItem
import pl.shoplist.domain.model.ShoppingListSummary

interface ShoppingRepository {
    fun observeLists(): Flow<List<ShoppingListSummary>>
    fun observeItems(listId: String): Flow<List<ShoppingItem>>
    fun observeFrequentItemNames(): Flow<List<String>>
    fun observePendingMutationCount(): Flow<Int>
    fun observeMembers(): Flow<List<Member>>

    suspend fun createList(name: String, isPrivate: Boolean = false): String
    suspend fun renameList(listId: String, name: String)
    suspend fun toggleListPinned(listId: String): Boolean
    suspend fun deleteList(listId: String)

    suspend fun addItem(listId: String, name: String, quantity: String?): String
    suspend fun addItemsBatch(listId: String, items: List<Pair<String, String?>>): Int
    suspend fun updateItem(itemId: String, name: String, quantity: String?)
    suspend fun toggleItemChecked(itemId: String)
    suspend fun deleteItem(itemId: String)
    suspend fun moveItemToList(itemId: String, targetListId: String)
    suspend fun restoreItem(itemId: String)
    suspend fun clearCheckedItems(listId: String): Int

    suspend fun getUncheckedItems(listId: String): List<ShoppingItem>
    suspend fun ensureLocalStarterList()
    suspend fun cleanupExpiredLocalLists(nowMillis: Long = System.currentTimeMillis()): Int
    suspend fun seedMockDataIfEmpty()
    suspend fun resetMockData()
    suspend fun clearAllLocalData()
    suspend fun enqueueLocalDataForServerPush()
    suspend fun removeFrequentItemSuggestion(name: String)
    suspend fun clearLearnedRouteOrder()
}
