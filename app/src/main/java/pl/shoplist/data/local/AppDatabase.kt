package pl.shoplist.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import pl.shoplist.data.local.dao.ItemRouteOrderDao
import pl.shoplist.data.local.dao.MemberDao
import pl.shoplist.data.local.dao.OutboxDao
import pl.shoplist.data.local.dao.ShoppingItemDao
import pl.shoplist.data.local.dao.ShoppingListDao
import pl.shoplist.data.local.dao.SyncStateDao
import pl.shoplist.data.local.entity.ItemRouteOrderEntity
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
        SyncStateEntity::class,
        ItemRouteOrderEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun shoppingListDao(): ShoppingListDao
    abstract fun shoppingItemDao(): ShoppingItemDao
    abstract fun memberDao(): MemberDao
    abstract fun outboxDao(): OutboxDao
    abstract fun syncStateDao(): SyncStateDao
    abstract fun itemRouteOrderDao(): ItemRouteOrderDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE shopping_lists ADD COLUMN is_private INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE shopping_lists ADD COLUMN is_pinned INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS item_route_order (
                        normalized_name TEXT NOT NULL PRIMARY KEY,
                        rank_score REAL NOT NULL,
                        sample_count INTEGER NOT NULL,
                        last_checked_at INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "shoplist.db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()
    }
}
