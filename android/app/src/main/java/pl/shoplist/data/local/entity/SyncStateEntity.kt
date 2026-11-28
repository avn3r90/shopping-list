package pl.shoplist.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sync_state")
data class SyncStateEntity(
    @PrimaryKey
    val id: Int = 1,
    @ColumnInfo(name = "last_synced_version")
    val lastSyncedVersion: Long = 0L,
    @ColumnInfo(name = "last_sync_at")
    val lastSyncAt: String? = null
)
