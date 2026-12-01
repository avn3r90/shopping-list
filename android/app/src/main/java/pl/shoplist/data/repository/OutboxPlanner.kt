package pl.shoplist.data.repository

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import pl.shoplist.core.TimeUtil
import pl.shoplist.data.local.entity.MutationType
import pl.shoplist.data.local.entity.OutboxMutationEntity
import pl.shoplist.data.local.entity.ShoppingItemEntity
import pl.shoplist.data.local.entity.ShoppingListEntity

data class ListUpsertPayload(
    val name: String,
    @SerializedName("sort_order")
    val sortOrder: Int,
    @SerializedName("is_private")
    val isPrivate: Boolean = false,
    @SerializedName("is_pinned")
    val isPinned: Boolean = false
)

data class ItemUpsertPayload(
    @SerializedName("list_id")
    val listId: String,
    val name: String,
    val quantity: String?,
    val checked: Boolean
)

data class ItemDeletePayload(
    @SerializedName("list_id")
    val listId: String
)

enum class OutboxAction {
    INSERT_NEW,
    DROP_ALL_FOR_ENTITY
}

data class CompactionDecision(
    val action: OutboxAction,
    val mutation: OutboxMutationEntity? = null
)

object OutboxPlanner {
    private val gson = Gson()

    fun planListUpsert(list: ShoppingListEntity, nowMillis: Long = System.currentTimeMillis()): OutboxMutationEntity =
        OutboxMutationEntity(
            mutationId = TimeUtil.newUuid(),
            type = MutationType.LIST_UPSERT,
            entityId = list.id,
            updatedAt = list.updatedAt,
            payloadJson = gson.toJson(
                ListUpsertPayload(
                    name = list.name,
                    sortOrder = list.sortOrder,
                    isPrivate = list.isPrivate,
                    isPinned = list.isPinned
                )
            ),
            createdAt = nowMillis
        )

    fun planListDelete(
        list: ShoppingListEntity,
        existingPending: List<OutboxMutationEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): CompactionDecision {
        val neverSynced = list.version == 0L && existingPending.any { it.type == MutationType.LIST_UPSERT }
        if (neverSynced) {
            return CompactionDecision(OutboxAction.DROP_ALL_FOR_ENTITY)
        }
        return CompactionDecision(
            action = OutboxAction.INSERT_NEW,
            mutation = OutboxMutationEntity(
                mutationId = TimeUtil.newUuid(),
                type = MutationType.LIST_DELETE,
                entityId = list.id,
                updatedAt = list.updatedAt,
                payloadJson = "{}",
                createdAt = nowMillis
            )
        )
    }

    fun planItemUpsert(item: ShoppingItemEntity, nowMillis: Long = System.currentTimeMillis()): OutboxMutationEntity =
        OutboxMutationEntity(
            mutationId = TimeUtil.newUuid(),
            type = MutationType.ITEM_UPSERT,
            entityId = item.id,
            updatedAt = item.updatedAt,
            payloadJson = gson.toJson(
                ItemUpsertPayload(
                    listId = item.listId,
                    name = item.name,
                    quantity = item.quantity,
                    checked = item.checked
                )
            ),
            createdAt = nowMillis
        )

    fun planItemDelete(
        item: ShoppingItemEntity,
        existingPending: List<OutboxMutationEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): CompactionDecision {
        val neverSynced = item.version == 0L && existingPending.any { it.type == MutationType.ITEM_UPSERT }
        if (neverSynced) {
            return CompactionDecision(OutboxAction.DROP_ALL_FOR_ENTITY)
        }
        return CompactionDecision(
            action = OutboxAction.INSERT_NEW,
            mutation = OutboxMutationEntity(
                mutationId = TimeUtil.newUuid(),
                type = MutationType.ITEM_DELETE,
                entityId = item.id,
                updatedAt = item.updatedAt,
                payloadJson = gson.toJson(ItemDeletePayload(listId = item.listId)),
                createdAt = nowMillis
            )
        )
    }
}
