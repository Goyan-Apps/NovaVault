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
    version = 2,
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
    }
}
