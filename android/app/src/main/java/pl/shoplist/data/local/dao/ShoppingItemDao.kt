package pl.shoplist.data.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import pl.shoplist.data.local.entity.ShoppingItemEntity

data class ShoppingItemWithAuthorRow(
    val id: String,
    @ColumnInfo(name = "list_id")
    val listId: String,
    val name: String,
    val quantity: String?,
    val checked: Boolean,
    val deleted: Boolean,
    @ColumnInfo(name = "updated_at")
    val updatedAt: String,
    @ColumnInfo(name = "updated_by_user_id")
    val updatedByUserId: String,
    @ColumnInfo(name = "updated_by_device_id")
    val updatedByDeviceId: String,
    @ColumnInfo(name = "author_name")
    val authorName: String?,
    val version: Long,
    @ColumnInfo(name = "pending_sync")
    val pendingSync: Boolean
)

@Dao
interface ShoppingItemDao {
    @Query(
        """
        SELECT i.id, i.list_id, i.name, i.quantity, i.checked, i.deleted,
               i.updated_at, i.updated_by_user_id, i.updated_by_device_id,
               m.display_name AS author_name,
               i.version, i.pending_sync
        FROM shopping_items i
        LEFT JOIN members m ON m.id = i.updated_by_user_id
        WHERE i.list_id = :listId AND i.deleted = 0
        ORDER BY i.checked ASC, i.updated_at DESC
        """
    )
    fun observeItemsForList(listId: String): Flow<List<ShoppingItemWithAuthorRow>>

    @Query("SELECT * FROM shopping_items WHERE id = :itemId LIMIT 1")
    suspend fun getById(itemId: String): ShoppingItemEntity?

    @Query("SELECT * FROM shopping_items WHERE list_id = :listId AND deleted = 0 AND checked = 1")
    suspend fun getCheckedItems(listId: String): List<ShoppingItemEntity>

    @Query("SELECT * FROM shopping_items WHERE list_id = :listId AND deleted = 0")
    suspend fun getActiveItemsForList(listId: String): List<ShoppingItemEntity>

    @Query("SELECT COUNT(*) FROM shopping_items WHERE list_id = :listId AND deleted = 0 AND checked = 0")
    suspend fun countUncheckedItemsForList(listId: String): Int

    @Query("SELECT MAX(updated_at) FROM shopping_items WHERE list_id = :listId")
    suspend fun getLatestItemUpdatedAt(listId: String): String?

    @Query("SELECT * FROM shopping_items WHERE deleted = 0")
    suspend fun getAllActive(): List<ShoppingItemEntity>

    @Query("SELECT * FROM shopping_items WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<ShoppingItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ShoppingItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ShoppingItemEntity>)

    @Query("DELETE FROM shopping_items WHERE id = :itemId")
    suspend fun hardDeleteById(itemId: String)

    @Query("DELETE FROM shopping_items")
    suspend fun deleteAll()
}
