package pl.shoplist.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import pl.shoplist.core.TimeUtil
import pl.shoplist.data.local.AppDatabase
import pl.shoplist.data.local.AppMode
import pl.shoplist.data.local.SessionPreferences
import pl.shoplist.data.local.entity.ItemRouteOrderEntity
import pl.shoplist.data.local.entity.ShoppingItemEntity
import pl.shoplist.data.local.entity.ShoppingListEntity
import pl.shoplist.data.local.entity.SyncStateEntity
import pl.shoplist.domain.model.DEFAULT_SHOPPING_LIST_ID
import pl.shoplist.domain.model.DEFAULT_SHOPPING_LIST_NAME
import pl.shoplist.domain.model.Member
import pl.shoplist.domain.model.ShoppingItem
import pl.shoplist.domain.model.ShoppingListSummary
import java.util.Locale

class RoomShoppingRepository(
    private val db: AppDatabase,
    private val sessionPreferences: SessionPreferences,
    private val onLocalMutationRecorded: () -> Unit = {}
) : ShoppingRepository {

    private val listDao = db.shoppingListDao()
    private val itemDao = db.shoppingItemDao()
    private val memberDao = db.memberDao()
    private val outboxDao = db.outboxDao()
    private val syncStateDao = db.syncStateDao()
    private val routeOrderDao = db.itemRouteOrderDao()

    private fun isServerMode(): Boolean =
        sessionPreferences.state.value.appMode == AppMode.SERVER

    override fun observeLists(): Flow<List<ShoppingListSummary>> =
        listDao.observeActiveListsWithCounts().map { rows ->
            rows.map { row ->
                ShoppingListSummary(
                    id = row.id,
                    name = row.name,
                    sortOrder = row.sortOrder,
                    uncheckedCount = row.uncheckedCount,
                    totalCount = row.totalCount,
                    pendingSync = row.pendingSync,
                    isPrivate = row.isPrivate,
                    isPinned = row.isPinned
                )
            }
        }

    override fun observeItems(listId: String): Flow<List<ShoppingItem>> =
        combine(
            itemDao.observeItemsForList(listId),
            routeOrderDao.observeAll(),
            sessionPreferences.state
        ) { rows, routeRows, session ->
            val items = rows.map { row ->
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
            val routeScores = routeRows.associate { it.normalizedName to it.rankScore }
            StoreRouteSorter.sortItems(
                items = items,
                routeScores = routeScores,
                enabled = session.smartStoreSortEnabled
            )
        }

    override fun observePendingMutationCount(): Flow<Int> = outboxDao.observePendingCount()

    override fun observeFrequentItemNames(): Flow<List<String>> =
        routeOrderDao.observeFrequentItems().map { rows ->
            val pl = Locale("pl")
            rows.map { row ->
                row.normalizedName.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(pl) else ch.toString()
                }
            }
        }

    override fun observeMembers(): Flow<List<Member>> =
        memberDao.observeMembers().map { entities ->
            entities.map { Member(id = it.id, displayName = it.displayName, role = it.role) }
        }

    override suspend fun createList(name: String, isPrivate: Boolean): String {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Nazwa listy nie może być pusta" }
        val session = sessionPreferences.state.value
        val serverMode = isServerMode()
        val id = TimeUtil.newUuid()
        val now = TimeUtil.nowUtcIso()

        db.withTransaction {
            val nextOrder = listDao.getMaxSortOrder() + 1
            val entity = ShoppingListEntity(
                id = id,
                name = cleanName,
                sortOrder = nextOrder,
                isPrivate = isPrivate,
                deleted = false,
                updatedAt = now,
                updatedByUserId = session.userId,
                updatedByDeviceId = session.deviceId,
                version = 0L,
                pendingSync = serverMode
            )
            listDao.upsert(entity)
            if (serverMode) {
                outboxDao.insert(OutboxPlanner.planListUpsert(entity))
            }
        }
        if (serverMode) onLocalMutationRecorded()
        return id
    }

    override suspend fun renameList(listId: String, name: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val session = sessionPreferences.state.value
        val serverMode = isServerMode()
        val now = TimeUtil.nowUtcIso()

        db.withTransaction {
            val existing = listDao.getById(listId) ?: return@withTransaction
            val updated = existing.copy(
                name = cleanName,
                updatedAt = now,
                updatedByUserId = session.userId,
                updatedByDeviceId = session.deviceId,
                pendingSync = serverMode
            )
            listDao.upsert(updated)
            if (serverMode) {
                outboxDao.deleteForEntity(listId)
                outboxDao.insert(OutboxPlanner.planListUpsert(updated))
            }
        }
        if (serverMode) onLocalMutationRecorded()
    }

    override suspend fun toggleListPinned(listId: String): Boolean {
        if (listId == DEFAULT_SHOPPING_LIST_ID) return true
        val session = sessionPreferences.state.value
        val serverMode = isServerMode()
        val now = TimeUtil.nowUtcIso()
        var newPinned = false

        db.withTransaction {
            val existing = listDao.getById(listId) ?: return@withTransaction
            newPinned = !existing.isPinned
            val updated = existing.copy(
                isPinned = newPinned,
                updatedAt = now,
                updatedByUserId = session.userId,
                updatedByDeviceId = session.deviceId,
                pendingSync = serverMode
            )
            listDao.upsert(updated)
            if (serverMode) {
                outboxDao.deleteForEntity(listId)
                outboxDao.insert(OutboxPlanner.planListUpsert(updated))
            }
        }
        if (serverMode) onLocalMutationRecorded()
        return newPinned
    }

    override suspend fun deleteList(listId: String) {
        if (listId == DEFAULT_SHOPPING_LIST_ID) return
        val session = sessionPreferences.state.value
        val serverMode = isServerMode()
        val now = TimeUtil.nowUtcIso()

        db.withTransaction {
            val existing = listDao.getById(listId) ?: return@withTransaction
            val deleted = existing.copy(
                deleted = true,
                updatedAt = now,
                updatedByUserId = session.userId,
                updatedByDeviceId = session.deviceId,
                pendingSync = serverMode
            )
            listDao.upsert(deleted)
            if (serverMode) {
                val pending = outboxDao.getForEntity(listId)
                val decision = OutboxPlanner.planListDelete(deleted, pending)
                outboxDao.deleteForEntity(listId)
                decision.mutation?.let { outboxDao.insert(it) }
            }
        }
        if (serverMode) onLocalMutationRecorded()
    }

    override suspend fun addItem(listId: String, name: String, quantity: String?): String {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Nazwa produktu nie może być pusta" }
        val cleanQty = quantity?.trim()?.takeIf { it.isNotEmpty() }
        val session = sessionPreferences.state.value
        val serverMode = isServerMode()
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
                pendingSync = serverMode
            )
            itemDao.upsert(entity)
            if (serverMode) {
                outboxDao.insert(OutboxPlanner.planItemUpsert(entity))
            }
        }
        if (serverMode) onLocalMutationRecorded()
        return id
    }

    override suspend fun addItemsBatch(listId: String, items: List<Pair<String, String?>>): Int {
        val cleanItems = items.mapNotNull { (rawName, rawQty) ->
            val cleanName = rawName.trim().take(160)
            if (cleanName.isEmpty()) null
            else cleanName to rawQty?.trim()?.takeIf { it.isNotEmpty() }
        }
        if (cleanItems.isEmpty()) return 0

        val session = sessionPreferences.state.value
        val serverMode = isServerMode()
        val now = TimeUtil.nowUtcIso()

        db.withTransaction {
            val baseMillis = System.currentTimeMillis()
            cleanItems.forEachIndexed { idx, (cleanName, cleanQty) ->
                val entity = ShoppingItemEntity(
                    id = TimeUtil.newUuid(),
                    listId = listId,
                    name = cleanName,
                    quantity = cleanQty,
                    checked = false,
                    deleted = false,
                    updatedAt = now,
                    updatedByUserId = session.userId,
                    updatedByDeviceId = session.deviceId,
                    version = 0L,
                    pendingSync = serverMode
                )
                itemDao.upsert(entity)
                if (serverMode) {
                    outboxDao.insert(OutboxPlanner.planItemUpsert(entity, nowMillis = baseMillis + idx))
                }
            }
        }
        if (serverMode) onLocalMutationRecorded()
        return cleanItems.size
    }

    override suspend fun updateItem(itemId: String, name: String, quantity: String?) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val cleanQty = quantity?.trim()?.takeIf { it.isNotEmpty() }
        val session = sessionPreferences.state.value
        val serverMode = isServerMode()
        val now = TimeUtil.nowUtcIso()

        db.withTransaction {
            val existing = itemDao.getById(itemId) ?: return@withTransaction
            val updated = existing.copy(
                name = cleanName,
                quantity = cleanQty,
                updatedAt = now,
                updatedByUserId = session.userId,
                updatedByDeviceId = session.deviceId,
                pendingSync = serverMode
            )
            itemDao.upsert(updated)
            if (serverMode) {
                outboxDao.deleteForEntity(itemId)
                outboxDao.insert(OutboxPlanner.planItemUpsert(updated))
            }
        }
        if (serverMode) onLocalMutationRecorded()
    }

    override suspend fun toggleItemChecked(itemId: String) {
        val session = sessionPreferences.state.value
        val serverMode = isServerMode()
        val now = TimeUtil.nowUtcIso()

        db.withTransaction {
            val existing = itemDao.getById(itemId) ?: return@withTransaction
            val becomingChecked = !existing.checked
            if (becomingChecked) {
                val activeItems = itemDao.getActiveItemsForList(existing.listId)
                val checkedBefore = activeItems.count { it.checked && it.id != itemId }
                val key = StoreRouteSorter.normalizeKey(existing.name)
                if (key.isNotEmpty()) {
                    val prev = routeOrderDao.getByName(key)
                    StoreRouteSorter.nextRankScore(
                        existingScore = prev?.rankScore,
                        existingSamples = prev?.sampleCount ?: 0,
                        checkedBeforeCount = checkedBefore,
                        totalActiveCount = activeItems.size
                    )?.let { (score, samples) ->
                        routeOrderDao.upsert(
                            ItemRouteOrderEntity(
                                normalizedName = key,
                                rankScore = score,
                                sampleCount = samples,
                                lastCheckedAt = System.currentTimeMillis()
                            )
                        )
                    }
                }
            }
            val updated = existing.copy(
                checked = becomingChecked,
                updatedAt = now,
                updatedByUserId = session.userId,
                updatedByDeviceId = session.deviceId,
                pendingSync = serverMode
            )
            itemDao.upsert(updated)
            if (serverMode) {
                outboxDao.deleteForEntity(itemId)
                outboxDao.insert(OutboxPlanner.planItemUpsert(updated))
            }
        }
        if (serverMode) onLocalMutationRecorded()
    }

    override suspend fun deleteItem(itemId: String) {
        val session = sessionPreferences.state.value
        val serverMode = isServerMode()
        val now = TimeUtil.nowUtcIso()

        db.withTransaction {
            val existing = itemDao.getById(itemId) ?: return@withTransaction
            val deleted = existing.copy(
                deleted = true,
                updatedAt = now,
                updatedByUserId = session.userId,
                updatedByDeviceId = session.deviceId,
                pendingSync = serverMode
            )
            itemDao.upsert(deleted)
            if (serverMode) {
                val pending = outboxDao.getForEntity(itemId)
                val decision = OutboxPlanner.planItemDelete(deleted, pending)
                outboxDao.deleteForEntity(itemId)
                decision.mutation?.let { outboxDao.insert(it) }
            }
        }
        if (serverMode) onLocalMutationRecorded()
    }

    override suspend fun moveItemToList(itemId: String, targetListId: String) {
        val session = sessionPreferences.state.value
        val serverMode = isServerMode()
        val now = TimeUtil.nowUtcIso()

        db.withTransaction {
            val existing = itemDao.getById(itemId) ?: return@withTransaction
            if (existing.listId == targetListId) return@withTransaction

            val deleted = existing.copy(
                deleted = true,
                updatedAt = now,
                updatedByUserId = session.userId,
                updatedByDeviceId = session.deviceId,
                pendingSync = serverMode
            )
            itemDao.upsert(deleted)
            if (serverMode) {
                val pending = outboxDao.getForEntity(itemId)
                val decision = OutboxPlanner.planItemDelete(deleted, pending)
                outboxDao.deleteForEntity(itemId)
                decision.mutation?.let { outboxDao.insert(it) }
            }

            val movedEntity = ShoppingItemEntity(
                id = TimeUtil.newUuid(),
                listId = targetListId,
                name = existing.name,
                quantity = existing.quantity,
                checked = existing.checked,
                deleted = false,
                updatedAt = now,
                updatedByUserId = session.userId,
                updatedByDeviceId = session.deviceId,
                version = 0L,
                pendingSync = serverMode
            )
            itemDao.upsert(movedEntity)
            if (serverMode) {
                outboxDao.insert(OutboxPlanner.planItemUpsert(movedEntity))
            }
        }
        if (serverMode) onLocalMutationRecorded()
    }

    override suspend fun restoreItem(itemId: String) {
        val session = sessionPreferences.state.value
        val serverMode = isServerMode()
        val now = TimeUtil.nowUtcIso()

        db.withTransaction {
            val existing = itemDao.getById(itemId) ?: return@withTransaction
            val restored = existing.copy(
                deleted = false,
                updatedAt = now,
                updatedByUserId = session.userId,
                updatedByDeviceId = session.deviceId,
                pendingSync = serverMode
            )
            itemDao.upsert(restored)
            if (serverMode) {
                outboxDao.deleteForEntity(itemId)
                outboxDao.insert(OutboxPlanner.planItemUpsert(restored))
            }
        }
        if (serverMode) onLocalMutationRecorded()
    }

    override suspend fun clearCheckedItems(listId: String): Int {
        val session = sessionPreferences.state.value
        val serverMode = isServerMode()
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
                    pendingSync = serverMode
                )
                itemDao.upsert(deleted)
                if (serverMode) {
                    val pending = outboxDao.getForEntity(item.id)
                    val decision = OutboxPlanner.planItemDelete(deleted, pending)
                    outboxDao.deleteForEntity(item.id)
                    decision.mutation?.let { outboxDao.insert(it) }
                }
            }
        }
        if (serverMode && clearedCount > 0) onLocalMutationRecorded()
        return clearedCount
    }

    override suspend fun getUncheckedItems(listId: String): List<ShoppingItem> =
        itemDao.getActiveItemsForList(listId)
            .filter { !it.checked }
            .map { entity ->
                ShoppingItem(
                    id = entity.id,
                    listId = entity.listId,
                    name = entity.name,
                    quantity = entity.quantity,
                    checked = entity.checked,
                    updatedAt = entity.updatedAt,
                    updatedByUserId = entity.updatedByUserId,
                    authorName = null,
                    pendingSync = entity.pendingSync
                )
            }

    override suspend fun ensureLocalStarterList() {
        val session = sessionPreferences.state.value
        db.withTransaction {
            outboxDao.deleteAll()
            ensureDefaultListLocked(session.userId, session.deviceId)
        }
    }

    override suspend fun cleanupExpiredLocalLists(nowMillis: Long): Int {
        val session = sessionPreferences.state.value
        if (session.appMode != AppMode.LOCAL_ONLY) return 0

        val nowIso = TimeUtil.toUtcIso(nowMillis)
        var removedCount = 0

        db.withTransaction {
            outboxDao.deleteAll()
            val activeLists = listDao.getAllActive()
            for (list in activeLists) {
                if (list.id == DEFAULT_SHOPPING_LIST_ID) continue
                val uncheckedCount = itemDao.countUncheckedItemsForList(list.id)
                if (uncheckedCount > 0) continue
                val latestItemAt = itemDao.getLatestItemUpdatedAt(list.id)
                if (ListExpirationPolicy.shouldExpire(
                        listId = list.id,
                        listUpdatedAtIso = list.updatedAt,
                        uncheckedItemCount = uncheckedCount,
                        latestItemUpdatedAtIso = latestItemAt,
                        nowMillis = nowMillis,
                        isPinned = list.isPinned
                    )
                ) {
                    listDao.upsert(
                        list.copy(
                            deleted = true,
                            updatedAt = nowIso,
                            updatedByUserId = session.userId,
                            updatedByDeviceId = session.deviceId,
                            pendingSync = false
                        )
                    )
                    removedCount++
                }
            }
            ensureDefaultListLocked(session.userId, session.deviceId)
        }
        return removedCount
    }

    private suspend fun ensureDefaultListLocked(userId: String, deviceId: String) {
        val existingDefault = listDao.getById(DEFAULT_SHOPPING_LIST_ID)
        if (existingDefault == null || existingDefault.deleted) {
            val now = TimeUtil.nowUtcIso()
            listDao.upsert(
                ShoppingListEntity(
                    id = DEFAULT_SHOPPING_LIST_ID,
                    name = DEFAULT_SHOPPING_LIST_NAME,
                    sortOrder = 0,
                    deleted = false,
                    updatedAt = now,
                    updatedByUserId = userId,
                    updatedByDeviceId = deviceId,
                    version = 0L,
                    pendingSync = false
                )
            )
        }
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

    override suspend fun clearAllLocalData() {
        db.withTransaction {
            outboxDao.deleteAll()
            itemDao.deleteAll()
            listDao.deleteAll()
            memberDao.deleteAll()
            syncStateDao.deleteAll()
        }
    }

    override suspend fun enqueueLocalDataForServerPush() {
        val session = sessionPreferences.state.value
        val now = TimeUtil.nowUtcIso()
        db.withTransaction {
            val activeLists = listDao.getAllActive()
            for (list in activeLists) {
                val updated = list.copy(
                    updatedAt = now,
                    updatedByUserId = session.userId,
                    updatedByDeviceId = session.deviceId,
                    version = 0L,
                    pendingSync = true
                )
                listDao.upsert(updated)
                outboxDao.deleteForEntity(updated.id)
                outboxDao.insert(OutboxPlanner.planListUpsert(updated))
            }
            val activeItems = itemDao.getAllActive()
            for (item in activeItems) {
                val updated = item.copy(
                    updatedAt = now,
                    updatedByUserId = session.userId,
                    updatedByDeviceId = session.deviceId,
                    version = 0L,
                    pendingSync = true
                )
                itemDao.upsert(updated)
                outboxDao.deleteForEntity(updated.id)
                outboxDao.insert(OutboxPlanner.planItemUpsert(updated))
            }
            syncStateDao.upsert(
                SyncStateEntity(
                    id = 1,
                    lastSyncedVersion = 0L,
                    lastSyncAt = null
                )
            )
        }
    }

    override suspend fun removeFrequentItemSuggestion(name: String) {
        val key = StoreRouteSorter.normalizeKey(name)
        if (key.isNotEmpty()) {
            routeOrderDao.deleteByName(key)
        }
    }

    override suspend fun clearLearnedRouteOrder() {
        routeOrderDao.deleteAll()
    }
}
