package pl.shoplist.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "item_route_order")
data class ItemRouteOrderEntity(
    @PrimaryKey
    @ColumnInfo(name = "normalized_name")
    val normalizedName: String,
    @ColumnInfo(name = "rank_score")
    val rankScore: Double,
    @ColumnInfo(name = "sample_count")
    val sampleCount: Int,
    @ColumnInfo(name = "last_checked_at")
    val lastCheckedAt: Long
)
