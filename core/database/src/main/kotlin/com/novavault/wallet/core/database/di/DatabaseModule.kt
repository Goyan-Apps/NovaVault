package com.novavault.wallet.core.database.di

import android.content.Context
import androidx.room.Room
import com.novavault.wallet.core.database.NovaVaultDatabase
import com.novavault.wallet.core.database.dao.DemoDao
import com.novavault.wallet.core.database.dao.TokenCatalogDao
import com.novavault.wallet.core.database.dao.TxCacheDao
import com.novavault.wallet.core.database.dao.WalletDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): NovaVaultDatabase =
        Room.databaseBuilder(context, NovaVaultDatabase::class.java, "novavault.db")
            .addMigrations(NovaVaultDatabase.MIGRATION_1_2, NovaVaultDatabase.MIGRATION_2_3)
            .build()

    @Provides
    fun provideWalletDao(db: NovaVaultDatabase): WalletDao = db.walletDao()

    @Provides
    fun provideDemoDao(db: NovaVaultDatabase): DemoDao = db.demoDao()

    @Provides
    fun provideTxCacheDao(db: NovaVaultDatabase): TxCacheDao = db.txCacheDao()

    @Provides
    fun provideTokenCatalogDao(db: NovaVaultDatabase): TokenCatalogDao = db.tokenCatalogDao()
}

