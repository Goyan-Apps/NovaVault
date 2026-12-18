package com.novavault.wallet.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.novavault.wallet.core.database.dao.DemoDao
import com.novavault.wallet.core.database.dao.TokenCatalogDao
import com.novavault.wallet.core.database.dao.TxCacheDao
import com.novavault.wallet.core.database.dao.WalletDao
import com.novavault.wallet.core.database.entity.AccountEntity
import com.novavault.wallet.core.database.entity.DemoAssetEntity
import com.novavault.wallet.core.database.entity.DemoProfileEntity
import com.novavault.wallet.core.database.entity.SeedVaultEntity
import com.novavault.wallet.core.database.entity.TokenCatalogEntity
import com.novavault.wallet.core.database.entity.TransactionCacheEntity
import com.novavault.wallet.core.database.entity.WalletEntity

@Database(
    entities = [
        WalletEntity::class,
        AccountEntity::class,
        SeedVaultEntity::class,
        DemoProfileEntity::class,
        DemoAssetEntity::class,
        TransactionCacheEntity::class,
        TokenCatalogEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class NovaVaultDatabase : RoomDatabase() {
    abstract fun walletDao(): WalletDao
    abstract fun demoDao(): DemoDao
    abstract fun txCacheDao(): TxCacheDao
    abstract fun tokenCatalogDao(): TokenCatalogDao

    companion object {
        /**
         * v1 -> v2: demo assets gain catalog metadata, transaction cache gains a
         * network scope, token catalog table is added. Additive only - existing
         * wallet and demo data survive the upgrade.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE demo_assets ADD COLUMN decimals INTEGER NOT NULL DEFAULT 6")
                db.execSQL("ALTER TABLE demo_assets ADD COLUMN priceIsReference INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE demo_assets ADD COLUMN logoUrl TEXT")
                db.execSQL("ALTER TABLE transaction_cache ADD COLUMN networkId TEXT NOT NULL DEFAULT 'nile'")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `token_catalog` (" +
                        "`contract` TEXT NOT NULL PRIMARY KEY, " +
                        "`symbol` TEXT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`decimals` INTEGER NOT NULL, " +
                        "`logoUrl` TEXT, " +
                        "`verified` INTEGER NOT NULL, " +
                        "`stablecoin` INTEGER NOT NULL, " +
                        "`holdersCount` INTEGER, " +
                        "`updatedAt` INTEGER NOT NULL, " +
                        "`source` TEXT NOT NULL)",
                )
            }
        }

        /**
         * v2 -> v3: demo assets gain user-controlled Home visibility and manual
         * ordering. Additive only - every existing demo asset stays visible and
         * keeps a deterministic order derived from its current symbol/id order.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE demo_assets ADD COLUMN enabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE demo_assets ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "UPDATE demo_assets SET sortOrder = (" +
                        "SELECT COUNT(*) FROM demo_assets a2 " +
                        "WHERE a2.profileId = demo_assets.profileId " +
                        "AND (a2.symbol < demo_assets.symbol " +
                        "OR (a2.symbol = demo_assets.symbol AND a2.id <= demo_assets.id))) - 1",
                )
            }
        }
    }
}
