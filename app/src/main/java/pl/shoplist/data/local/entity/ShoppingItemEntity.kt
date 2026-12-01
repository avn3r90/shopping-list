package pl.shoplist.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "shopping_items",
    foreignKeys = [
        ForeignKey(
            entity = ShoppingListEntity::class,
            parentColumns = ["id"],
            childColumns = ["list_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["list_id"]),
        Index(value = ["deleted"])
    ]
)
data class ShoppingItemEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "list_id")
    val listId: String,
    val name: String,
    val quantity: String? = null,
    val checked: Boolean = false,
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
