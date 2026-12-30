package pl.shoplist.data.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import pl.shoplist.data.local.entity.ShoppingListEntity

data class ShoppingListWithCountRow(
    val id: String,
    val name: String,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int,
    @ColumnInfo(name = "is_private")
    val isPrivate: Boolean,
    @ColumnInfo(name = "is_pinned")
    val isPinned: Boolean,
    @ColumnInfo(name = "updated_at")
    val updatedAt: String,
    val version: Long,
    @ColumnInfo(name = "pending_sync")
    val pendingSync: Boolean,
    @ColumnInfo(name = "unchecked_count")
    val uncheckedCount: Int,
    @ColumnInfo(name = "total_count")
    val totalCount: Int
)

@Dao
interface ShoppingListDao {
    @Query(
        """
        SELECT l.id, l.name, l.sort_order, l.is_private, l.is_pinned, l.updated_at, l.version, l.pending_sync,
               COALESCE(SUM(CASE WHEN i.id IS NOT NULL AND i.checked = 0 THEN 1 ELSE 0 END), 0) AS unchecked_count,
               COUNT(i.id) AS total_count
        FROM shopping_lists l
        LEFT JOIN shopping_items i ON i.list_id = l.id AND i.deleted = 0
        WHERE l.deleted = 0
        GROUP BY l.id
        ORDER BY l.sort_order ASC, l.name COLLATE NOCASE ASC
        """
    )
    fun observeActiveListsWithCounts(): Flow<List<ShoppingListWithCountRow>>

    @Query("SELECT * FROM shopping_lists WHERE id = :listId LIMIT 1")
    suspend fun getById(listId: String): ShoppingListEntity?

    @Query("SELECT * FROM shopping_lists WHERE deleted = 0")
    suspend fun getAllActive(): List<ShoppingListEntity>

    @Query("SELECT COUNT(*) FROM shopping_lists")
    suspend fun countAll(): Int

    @Query("SELECT COALESCE(MAX(sort_order), -1) FROM shopping_lists WHERE deleted = 0")
    suspend fun getMaxSortOrder(): Int

    // Use @Upsert (INSERT + UPDATE on conflict) instead of REPLACE, because REPLACE deletes
    // the row in SQLite and triggers ON DELETE CASCADE on shopping_items.
    @Upsert
    suspend fun upsert(list: ShoppingListEntity)

    @Upsert
    suspend fun upsertAll(lists: List<ShoppingListEntity>)

    @Query("DELETE FROM shopping_lists")
    suspend fun deleteAll()
}
