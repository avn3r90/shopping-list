package pl.shoplist.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pl.shoplist.core.TimeUtil
import pl.shoplist.data.local.AppDatabase
import pl.shoplist.data.local.SessionPreferences
import pl.shoplist.data.local.entity.ShoppingItemEntity
import pl.shoplist.data.local.entity.ShoppingListEntity
import pl.shoplist.data.local.entity.SyncStateEntity
import pl.shoplist.domain.model.Member
import pl.shoplist.domain.model.ShoppingItem
import pl.shoplist.domain.model.ShoppingListSummary

class RoomShoppingRepository(
    private val db: AppDatabase,
    private val sessionPreferences: SessionPreferences
) : ShoppingRepository {

    private val listDao = db.shoppingListDao()
    private val itemDao = db.shoppingItemDao()
    private val memberDao = db.memberDao()
    private val outboxDao = db.outboxDao()
    private val syncStateDao = db.syncStateDao()

    override fun observeLists(): Flow<List<ShoppingListSummary>> =
        listDao.observeActiveListsWithCounts().map { rows ->
            rows.map { row ->
                ShoppingListSummary(
                    id = row.id,
                    name = row.name,
                    sortOrder = row.sortOrder,
                    uncheckedCount = row.uncheckedCount,
                    totalCount = row.totalCount,
                    pendingSync = row.pendingSync
                )
            }
        }

    override fun observeItems(listId: String): Flow<List<ShoppingItem>> =
        itemDao.observeItemsForList(listId).map { rows ->
            rows.map { row ->
                ShoppingItem(
                    id = row.id,
                    listId = row.listId,
                    name = row.name,
                    quantity = row.quantity,
                    checked = row.checked,
                    updatedAt = row.updatedAt,
                    updatedByUserId = row.updatedByUserId,
                    authorName = row.authorName,
                    pendingSync = row.pendingSync
                )
            }
        }

    override fun observePendingMutationCount(): Flow<Int> = outboxDao.observePendingCount()

    override fun observeMembers(): Flow<List<Member>> =
        memberDao.observeMembers().map { entities ->
            entities.map { Member(id = it.id, displayName = it.displayName, role = it.role) }
        }

    override suspend fun createList(name: String): String {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Nazwa listy nie może być pusta" }
        val session = sessionPreferences.state.value
        val id = TimeUtil.newUuid()
        val now = TimeUtil.nowUtcIso()

        db.withTransaction {
            val nextOrder = listDao.getMaxSortOrder() + 1
            val entity = ShoppingListEntity(
                id = id,
                name = cleanName,
                sortOrder = nextOrder,
                deleted = false,
                updatedAt = now,
                updatedByUserId = session.userId,
                updatedByDeviceId = session.deviceId,
                version = 0L,
                pendingSync = true
            )
            listDao.upsert(entity)
            outboxDao.insert(OutboxPlanner.planListUpsert(entity))
        }
        return id
    }

    override suspend fun renameList(listId: String, name: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val session = sessionPreferences.state.value
        val now = TimeUtil.nowUtcIso()

        db.withTransaction {
            val existing = listDao.getById(listId) ?: return@withTransaction
            val updated = existing.copy(
                name = cleanName,
                updatedAt = now,
                updatedByUserId = session.userId,
                updatedByDeviceId = session.deviceId,
                pendingSync = true
            )
            listDao.upsert(updated)
            outboxDao.deleteForEntity(listId)
            outboxDao.insert(OutboxPlanner.planListUpsert(updated))
        }
    }

    override suspend fun deleteList(listId: String) {
        val session = sessionPreferences.state.value
        val now = TimeUtil.nowUtcIso()

        db.withTransaction {
            val existing = listDao.getById(listId) ?: return@withTransaction
            val deleted = existing.copy(
                deleted = true,
                updatedAt = now,
                updatedByUserId = session.userId,
                updatedByDeviceId = session.deviceId,
                pendingSync = true
            )
            val pending = outboxDao.getForEntity(listId)
            val decision = OutboxPlanner.planListDelete(deleted, pending)
            listDao.upsert(deleted)
            outboxDao.deleteForEntity(listId)
            decision.mutation?.let { outboxDao.insert(it) }
        }
    }

    override suspend fun addItem(listId: String, name: String, quantity: String?): String {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Nazwa produktu nie może być pusta" }
        val cleanQty = quantity?.trim()?.takeIf { it.isNotEmpty() }
        val session = sessionPreferences.state.value
        val id = TimeUtil.newUuid()
        val now = TimeUtil.nowUtcIso()

        db.withTransaction {
            val entity = ShoppingItemEntity(
                id = id,
                listId = listId,
                name = cleanName,
                quantity = cleanQty,
                checked = false,
                deleted = false,
                updatedAt = now,
                updatedByUserId = session.userId,
                updatedByDeviceId = session.deviceId,
                version = 0L,
                pendingSync = true
            )
            itemDao.upsert(entity)
            outboxDao.insert(OutboxPlanner.planItemUpsert(entity))
        }
        return id
    }

    override suspend fun updateItem(itemId: String, name: String, quantity: String?) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val cleanQty = quantity?.trim()?.takeIf { it.isNotEmpty() }
        val session = sessionPreferences.state.value
        val now = TimeUtil.nowUtcIso()

        db.withTransaction {
            val existing = itemDao.getById(itemId) ?: return@withTransaction
            val updated = existing.copy(
                name = cleanName,
                quantity = cleanQty,
                updatedAt = now,
                updatedByUserId = session.userId,
                updatedByDeviceId = session.deviceId,
                pendingSync = true
            )
            itemDao.upsert(updated)
            outboxDao.deleteForEntity(itemId)
            outboxDao.insert(OutboxPlanner.planItemUpsert(updated))
        }
    }

    override suspend fun toggleItemChecked(itemId: String) {
        val session = sessionPreferences.state.value
        val now = TimeUtil.nowUtcIso()

        db.withTransaction {
            val existing = itemDao.getById(itemId) ?: return@withTransaction
            val updated = existing.copy(
                checked = !existing.checked,
                updatedAt = now,
                updatedByUserId = session.userId,
                updatedByDeviceId = session.deviceId,
                pendingSync = true
            )
            itemDao.upsert(updated)
            outboxDao.deleteForEntity(itemId)
            outboxDao.insert(OutboxPlanner.planItemUpsert(updated))
        }
    }

    override suspend fun deleteItem(itemId: String) {
        val session = sessionPreferences.state.value
        val now = TimeUtil.nowUtcIso()

        db.withTransaction {
            val existing = itemDao.getById(itemId) ?: return@withTransaction
            val deleted = existing.copy(
                deleted = true,
                updatedAt = now,
                updatedByUserId = session.userId,
                updatedByDeviceId = session.deviceId,
                pendingSync = true
            )
            val pending = outboxDao.getForEntity(itemId)
            val decision = OutboxPlanner.planItemDelete(deleted, pending)
            itemDao.upsert(deleted)
            outboxDao.deleteForEntity(itemId)
            decision.mutation?.let { outboxDao.insert(it) }
        }
    }

    override suspend fun restoreItem(itemId: String) {
        val session = sessionPreferences.state.value
        val now = TimeUtil.nowUtcIso()

        db.withTransaction {
            val existing = itemDao.getById(itemId) ?: return@withTransaction
            val restored = existing.copy(
                deleted = false,
                updatedAt = now,
                updatedByUserId = session.userId,
                updatedByDeviceId = session.deviceId,
                pendingSync = true
            )
            itemDao.upsert(restored)
            outboxDao.deleteForEntity(itemId)
            outboxDao.insert(OutboxPlanner.planItemUpsert(restored))
        }
    }

    override suspend fun clearCheckedItems(listId: String): Int {
        val session = sessionPreferences.state.value
        val now = TimeUtil.nowUtcIso()
        var clearedCount = 0

        db.withTransaction {
            val checkedItems = itemDao.getCheckedItems(listId)
            clearedCount = checkedItems.size
            for (item in checkedItems) {
                val deleted = item.copy(
                    deleted = true,
                    updatedAt = now,
                    updatedByUserId = session.userId,
                    updatedByDeviceId = session.deviceId,
                    pendingSync = true
                )
                val pending = outboxDao.getForEntity(item.id)
                val decision = OutboxPlanner.planItemDelete(deleted, pending)
                itemDao.upsert(deleted)
                outboxDao.deleteForEntity(item.id)
                decision.mutation?.let { outboxDao.insert(it) }
            }
        }
        return clearedCount
    }

    override suspend fun seedMockDataIfEmpty() {
        db.withTransaction {
            if (listDao.countAll() > 0) return@withTransaction
            memberDao.upsertAll(MockDataSeeder.members())
            listDao.upsertAll(MockDataSeeder.lists())
            itemDao.upsertAll(MockDataSeeder.items())
            syncStateDao.upsert(SyncStateEntity(id = 1, lastSyncedVersion = 21L, lastSyncAt = TimeUtil.nowUtcIso()))
        }
    }

    override suspend fun resetMockData() {
        db.withTransaction {
            outboxDao.deleteAll()
            itemDao.deleteAll()
            listDao.deleteAll()
            memberDao.deleteAll()
            memberDao.upsertAll(MockDataSeeder.members())
            listDao.upsertAll(MockDataSeeder.lists())
            itemDao.upsertAll(MockDataSeeder.items())
            syncStateDao.upsert(SyncStateEntity(id = 1, lastSyncedVersion = 21L, lastSyncAt = TimeUtil.nowUtcIso()))
        }
    }
}
