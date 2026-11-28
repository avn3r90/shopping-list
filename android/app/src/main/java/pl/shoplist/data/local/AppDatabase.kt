package pl.shoplist.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import pl.shoplist.data.local.dao.MemberDao
import pl.shoplist.data.local.dao.OutboxDao
import pl.shoplist.data.local.dao.ShoppingItemDao
import pl.shoplist.data.local.dao.ShoppingListDao
import pl.shoplist.data.local.dao.SyncStateDao
import pl.shoplist.data.local.entity.MemberEntity
import pl.shoplist.data.local.entity.OutboxMutationEntity
import pl.shoplist.data.local.entity.ShoppingItemEntity
import pl.shoplist.data.local.entity.ShoppingListEntity
import pl.shoplist.data.local.entity.SyncStateEntity

@Database(
    entities = [
        ShoppingListEntity::class,
        ShoppingItemEntity::class,
        MemberEntity::class,
        OutboxMutationEntity::class,
        SyncStateEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun shoppingListDao(): ShoppingListDao
    abstract fun shoppingItemDao(): ShoppingItemDao
    abstract fun memberDao(): MemberDao
    abstract fun outboxDao(): OutboxDao
    abstract fun syncStateDao(): SyncStateDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "shoplist.db"
            ).build()
    }
}
