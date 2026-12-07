package pl.shoplist.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import pl.shoplist.data.local.entity.ItemRouteOrderEntity

@Dao
interface ItemRouteOrderDao {
    @Query("SELECT * FROM item_route_order")
    fun observeAll(): Flow<List<ItemRouteOrderEntity>>

    @Query("SELECT * FROM item_route_order ORDER BY sample_count DESC, last_checked_at DESC LIMIT 30")
    fun observeFrequentItems(): Flow<List<ItemRouteOrderEntity>>

    @Query("SELECT * FROM item_route_order WHERE normalized_name = :normalizedName LIMIT 1")
    suspend fun getByName(normalizedName: String): ItemRouteOrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ItemRouteOrderEntity)

    @Query("DELETE FROM item_route_order WHERE normalized_name = :normalizedName")
    suspend fun deleteByName(normalizedName: String)

    @Query("DELETE FROM item_route_order")
    suspend fun deleteAll()
}
