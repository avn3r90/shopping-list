package pl.shoplist.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shopping_lists")
data class ShoppingListEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "is_private")
    val isPrivate: Boolean = false,
    @ColumnInfo(name = "is_pinned")
    val isPinned: Boolean = false,
    val deleted: Boolean = false,
    @ColumnInfo(name = "updated_at")
    val updatedAt: String,
    @ColumnInfo(name = "updated_by_user_id")
    val updatedByUserId: String,
    @ColumnInfo(name = "updated_by_device_id")
    val updatedByDeviceId: String,
    val version: Long = 0L,
    @ColumnInfo(name = "pending_sync")
    val pendingSync: Boolean = false
)
