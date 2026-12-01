package pl.shoplist.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object MutationType {
    const val LIST_UPSERT = "list_upsert"
    const val LIST_DELETE = "list_delete"
    const val ITEM_UPSERT = "item_upsert"
    const val ITEM_DELETE = "item_delete"
}

@Entity(
    tableName = "outbox_mutations",
    indices = [Index(value = ["entity_id"]), Index(value = ["created_at"])]
)
data class OutboxMutationEntity(
    @PrimaryKey
    @ColumnInfo(name = "mutation_id")
    val mutationId: String,
    val type: String,
    @ColumnInfo(name = "entity_id")
    val entityId: String,
    @ColumnInfo(name = "updated_at")
    val updatedAt: String,
    @ColumnInfo(name = "payload_json")
    val payloadJson: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long
)
