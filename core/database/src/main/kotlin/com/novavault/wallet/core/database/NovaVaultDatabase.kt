package com.novavault.wallet.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.novavault.wallet.core.database.dao.DemoDao
import com.novavault.wallet.core.database.dao.TxCacheDao
import com.novavault.wallet.core.database.dao.WalletDao
import com.novavault.wallet.core.database.entity.AccountEntity
import com.novavault.wallet.core.database.entity.DemoAssetEntity
import com.novavault.wallet.core.database.entity.DemoProfileEntity
import com.novavault.wallet.core.database.entity.SeedVaultEntity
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
    ],
    version = 1,
    exportSchema = false,
)
abstract class NovaVaultDatabase : RoomDatabase() {
    abstract fun walletDao(): WalletDao
    abstract fun demoDao(): DemoDao
    abstract fun txCacheDao(): TxCacheDao
}
