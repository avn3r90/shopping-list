package pl.shoplist.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import pl.shoplist.data.local.entity.OutboxMutationEntity

@Dao
interface OutboxDao {
    @Query("SELECT COUNT(*) FROM outbox_mutations")
    fun observePendingCount(): Flow<Int>

    @Query(
        """
        SELECT * FROM outbox_mutations
        ORDER BY
            CASE type
                WHEN 'list_upsert' THEN 0
                WHEN 'item_upsert' THEN 1
                WHEN 'item_delete' THEN 2
                WHEN 'list_delete' THEN 3
                ELSE 4
            END ASC,
            created_at ASC
        LIMIT :limit
        """
    )
    suspend fun getBatch(limit: Int = 100): List<OutboxMutationEntity>

    @Query("SELECT * FROM outbox_mutations WHERE entity_id = :entityId ORDER BY created_at ASC")
    suspend fun getForEntity(entityId: String): List<OutboxMutationEntity>

    @Query("SELECT DISTINCT entity_id FROM outbox_mutations")
    suspend fun getPendingEntityIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(mutation: OutboxMutationEntity)

    @Query("DELETE FROM outbox_mutations WHERE entity_id = :entityId")
    suspend fun deleteForEntity(entityId: String)

    @Query("DELETE FROM outbox_mutations WHERE mutation_id IN (:mutationIds)")
    suspend fun deleteByIds(mutationIds: List<String>)

    @Query("DELETE FROM outbox_mutations")
    suspend fun deleteAll()
}
