package pl.shoplist.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import pl.shoplist.data.local.entity.MemberEntity

@Dao
interface MemberDao {
    @Query("SELECT * FROM members ORDER BY display_name COLLATE NOCASE ASC")
    fun observeMembers(): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members")
    suspend fun getAll(): List<MemberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(members: List<MemberEntity>)

    @Query("DELETE FROM members")
    suspend fun deleteAll()
}
