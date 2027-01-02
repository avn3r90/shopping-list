package pl.shoplist.data.sync

import androidx.room.withTransaction
import com.google.gson.JsonParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import pl.shoplist.core.TimeUtil
import pl.shoplist.data.local.AppDatabase
import pl.shoplist.data.local.AppMode
import pl.shoplist.data.local.SessionPreferences
import pl.shoplist.data.local.entity.MemberEntity
import pl.shoplist.data.local.entity.MutationType
import pl.shoplist.data.local.entity.OutboxMutationEntity
import pl.shoplist.data.local.entity.ShoppingItemEntity
import pl.shoplist.data.local.entity.ShoppingListEntity
import pl.shoplist.data.local.entity.SyncStateEntity
import pl.shoplist.data.remote.ApiClientFactory
import pl.shoplist.data.remote.ApiException
import pl.shoplist.data.remote.ShopListApiService
import pl.shoplist.data.remote.dto.ChangesRequest
import pl.shoplist.data.remote.dto.MutationDto
import pl.shoplist.data.remote.dto.ShoppingItemDto
import pl.shoplist.data.remote.dto.ShoppingListDto
import java.io.IOException

sealed interface SyncStatus {
    data object LocalOnly : SyncStatus
    data object Idle : SyncStatus
    data object Syncing : SyncStatus
    data class Synced(val version: Long, val syncedAt: String?) : SyncStatus
    data class Error(val message: String, val retryable: Boolean) : SyncStatus
    data object TokenRevoked : SyncStatus
}

data class RemoteItemChange(
    val previous: ShoppingItemEntity?,
    val current: ShoppingItemEntity
)

sealed interface SyncResult {
    data class Success(
        val version: Long,
        val remoteItemChanges: List<RemoteItemChange>
    ) : SyncResult
    data class RetryableFailure(val message: String) : SyncResult
    data class PermanentFailure(val message: String) : SyncResult
}

class SyncEngine(
    private val db: AppDatabase,
    private val sessionPreferences: SessionPreferences,
    private val apiClientFactory: ApiClientFactory,
    private val onRemoteChangesDetected: suspend (List<RemoteItemChange>, String) -> Unit = { _, _ -> }
) {
    private val syncMutex = Mutex()
    private val gson = apiClientFactory.gson

    private val listDao = db.shoppingListDao()
    private val itemDao = db.shoppingItemDao()
    private val memberDao = db.memberDao()
    private val outboxDao = db.outboxDao()
    private val syncStateDao = db.syncStateDao()

    private val _status = MutableStateFlow<SyncStatus>(
        if (sessionPreferences.state.value.appMode == AppMode.LOCAL_ONLY) {
            SyncStatus.LocalOnly
        } else {
            SyncStatus.Idle
        }
    )
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    private val _onlineUserIds = MutableStateFlow<Set<String>>(emptySet())
    val onlineUserIds: StateFlow<Set<String>> = _onlineUserIds.asStateFlow()

    fun observeSyncState(): Flow<SyncStateEntity?> = syncStateDao.observe()

    fun refreshStatusForMode() {
        val cfg = sessionPreferences.state.value
        _status.value = when {
            cfg.appMode == AppMode.LOCAL_ONLY -> SyncStatus.LocalOnly
            cfg.tokenRevoked -> SyncStatus.TokenRevoked
            else -> SyncStatus.Idle
        }
    }

    suspend fun syncNow(silent: Boolean = false): SyncResult = syncMutex.withLock {
        val cfg = sessionPreferences.state.value
        if (cfg.appMode != AppMode.SERVER) {
            _status.value = SyncStatus.LocalOnly
            return SyncResult.Success(0L, emptyList())
        }
        if (cfg.tokenRevoked || cfg.deviceToken.isNullOrBlank()) {
            _status.value = SyncStatus.TokenRevoked
            return SyncResult.PermanentFailure("Brak ważnego tokenu urządzenia")
        }

        if (!silent) {
            _status.value = SyncStatus.Syncing
        }
        return try {
            val api = apiClientFactory.serviceFor(cfg.serverUrl)
            pushOutbox(api)
            val pullOutcome = pullDeltaWithResetRecovery(api, cfg.deviceId)
            _status.value = SyncStatus.Synced(pullOutcome.version, TimeUtil.nowUtcIso())
            if (pullOutcome.isIncremental && pullOutcome.changes.isNotEmpty()) {
                runCatching { onRemoteChangesDetected(pullOutcome.changes, cfg.deviceId) }
            }
            SyncResult.Success(pullOutcome.version, pullOutcome.changes)
        } catch (e: ApiException) {
            when {
                e.httpCode == 401 -> {
                    sessionPreferences.markTokenRevoked()
                    _status.value = SyncStatus.TokenRevoked
                    SyncResult.PermanentFailure(e.message)
                }
                e.httpCode == 403 -> {
                    _status.value = SyncStatus.Error(e.message, retryable = false)
                    SyncResult.PermanentFailure(e.message)
                }
                e.httpCode in 500..599 || e.httpCode == 429 -> {
                    _status.value = SyncStatus.Error(e.message, retryable = true)
                    SyncResult.RetryableFailure(e.message)
                }
                else -> {
                    _status.value = SyncStatus.Error(e.message, retryable = false)
                    SyncResult.PermanentFailure(e.message)
                }
            }
        } catch (e: IOException) {
            val msg = "Brak połączenia z serwerem (${e.localizedMessage ?: "sieć niedostępna"})"
            _status.value = SyncStatus.Error(msg, retryable = true)
            SyncResult.RetryableFailure(msg)
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: "Błąd synchronizacji"
            _status.value = SyncStatus.Error(msg, retryable = true)
            SyncResult.RetryableFailure(msg)
        }
    }

    private suspend fun pushOutbox(api: ShopListApiService) {
        while (true) {
            val batch = outboxDao.getBatch(100)
            if (batch.isEmpty()) break

            val byMutationId = batch.associateBy { it.mutationId }
            val request = ChangesRequest(
                mutations = batch.map { m ->
                    MutationDto(
                        mutationId = m.mutationId,
                        type = m.type,
                        entityId = m.entityId,
                        updatedAt = m.updatedAt,
                        payload = JsonParser.parseString(m.payloadJson)
                    )
                }
            )
            val response = apiClientFactory.unwrap(api.postChanges(request))

            db.withTransaction {
                val processedIds = mutableListOf<String>()
                for (result in response.results) {
                    val sent = byMutationId[result.mutationId]
                    processedIds.add(result.mutationId)

                    val remainingForEntity = outboxDao.getForEntity(result.entityId)
                    val hasNewerLocalPending = remainingForEntity.any { it.mutationId != result.mutationId }

                    when (result.status) {
                        "applied", "already_applied" -> {
                            if (!hasNewerLocalPending && sent != null && result.record != null) {
                                applyMutationRecord(sent, result.record)
                            }
                        }
                        "conflict_lost" -> {
                            // Server version won LWW: delete all pending local mutations for this entity and apply winning record
                            if (remainingForEntity.isNotEmpty()) {
                                outboxDao.deleteForEntity(result.entityId)
                            }
                            if (sent != null && result.record != null) {
                                applyMutationRecord(sent, result.record)
                            }
                        }
                        "rejected" -> {
                            if (result.error?.code == "LIST_DELETED" && sent != null) {
                                handleRejectedListDeleted(sent)
                            }
                        }
                    }
                }
                if (processedIds.isNotEmpty()) {
                    outboxDao.deleteByIds(processedIds)
                }
            }
        }
    }

    private suspend fun applyMutationRecord(sent: OutboxMutationEntity, record: com.google.gson.JsonElement) {
        if (sent.type == MutationType.LIST_UPSERT || sent.type == MutationType.LIST_DELETE) {
            val dto = gson.fromJson(record, ShoppingListDto::class.java)
            listDao.upsert(dto.toEntity(pendingSync = false))
        } else {
            val dto = gson.fromJson(record, ShoppingItemDto::class.java)
            itemDao.upsert(dto.toEntity(pendingSync = false))
        }
    }

    private suspend fun handleRejectedListDeleted(sent: OutboxMutationEntity) {
        if (sent.type == MutationType.ITEM_UPSERT || sent.type == MutationType.ITEM_DELETE) {
            val existing = itemDao.getById(sent.entityId) ?: return
            itemDao.upsert(existing.copy(deleted = true, pendingSync = false))
        }
    }

    private data class PullOutcome(
        val version: Long,
        val changes: List<RemoteItemChange>,
        val isIncremental: Boolean
    )

    private suspend fun pullDeltaWithResetRecovery(
        api: ShopListApiService,
        myDeviceId: String
    ): PullOutcome {
        return try {
            pullDeltas(api, myDeviceId)
        } catch (e: ApiException) {
            if (e.httpCode == 410 && e.errorCode == "SYNC_RESET_REQUIRED") {
                db.withTransaction {
                    // Clear synced cache while preserving any unsent outbox mutations
                    val pendingEntityIds = outboxDao.getPendingEntityIds().toSet()
                    val activeLists = listDao.getAllActive().filter { it.id in pendingEntityIds }
                    val activeItems = itemDao.getAllActive().filter { it.id in pendingEntityIds }
                    itemDao.deleteAll()
                    listDao.deleteAll()
                    memberDao.deleteAll()
                    if (activeLists.isNotEmpty()) listDao.upsertAll(activeLists)
                    if (activeItems.isNotEmpty()) itemDao.upsertAll(activeItems)
                    syncStateDao.upsert(SyncStateEntity(id = 1, lastSyncedVersion = 0L, lastSyncAt = null))
                }
                pullDeltas(api, myDeviceId)
            } else {
                throw e
            }
        }
    }

    private suspend fun pullDeltas(
        api: ShopListApiService,
        myDeviceId: String
    ): PullOutcome {
        val initialSince = syncStateDao.getLastSyncedVersion()
        var since = initialSince
        var currentVersion = since
        val collectedChanges = mutableListOf<RemoteItemChange>()

        while (true) {
            val page = apiClientFactory.unwrap(api.getSync(since = since, limit = 500))
            if (page.onlineUserIds != null) {
                _onlineUserIds.value = page.onlineUserIds.toSet()
            }
            db.withTransaction {
                if (page.members.isNotEmpty()) {
                    memberDao.upsertAll(
                        page.members.map { m ->
                            MemberEntity(
                                id = m.id,
                                displayName = m.displayName,
                                role = m.role ?: "member"
                            )
                        }
                    )
                }

                val pendingEntityIds = outboxDao.getPendingEntityIds().toSet()

                val listsToUpsert = page.lists
                    .filter { it.id !in pendingEntityIds }
                    .map { it.toEntity(pendingSync = false) }
                if (listsToUpsert.isNotEmpty()) {
                    listDao.upsertAll(listsToUpsert)
                }

                val nonPendingItems = page.items.filter { it.id !in pendingEntityIds }
                if (nonPendingItems.isNotEmpty()) {
                    val existingMap = itemDao.getByIds(nonPendingItems.map { it.id }).associateBy { it.id }
                    val entities = nonPendingItems.map { dto ->
                        val entity = dto.toEntity(pendingSync = false)
                        if (dto.updatedByDeviceId != myDeviceId) {
                            collectedChanges.add(
                                RemoteItemChange(
                                    previous = existingMap[dto.id],
                                    current = entity
                                )
                            )
                        }
                        entity
                    }
                    itemDao.upsertAll(entities)
                }

                val nextVersion = if (page.hasMore) page.nextSince else page.currentVersion
                currentVersion = nextVersion
                syncStateDao.upsert(
                    SyncStateEntity(
                        id = 1,
                        lastSyncedVersion = nextVersion,
                        lastSyncAt = TimeUtil.nowUtcIso()
                    )
                )
            }

            if (!page.hasMore) break
            since = page.nextSince
        }

        return PullOutcome(
            version = currentVersion,
            changes = collectedChanges,
            isIncremental = initialSince > 0L
        )
    }
}

private fun ShoppingListDto.toEntity(pendingSync: Boolean): ShoppingListEntity =
    ShoppingListEntity(
        id = id,
        name = name,
        sortOrder = sortOrder,
        isPrivate = isPrivate,
        isPinned = isPinned,
        deleted = deleted,
        updatedAt = updatedAt,
        updatedByUserId = updatedByUserId,
        updatedByDeviceId = updatedByDeviceId,
        version = version,
        pendingSync = pendingSync
    )

private fun ShoppingItemDto.toEntity(pendingSync: Boolean): ShoppingItemEntity =
    ShoppingItemEntity(
        id = id,
        listId = listId,
        name = name,
        quantity = quantity,
        checked = checked,
        deleted = deleted,
        updatedAt = updatedAt,
        updatedByUserId = updatedByUserId,
        updatedByDeviceId = updatedByDeviceId,
        version = version,
        pendingSync = pendingSync
    )
