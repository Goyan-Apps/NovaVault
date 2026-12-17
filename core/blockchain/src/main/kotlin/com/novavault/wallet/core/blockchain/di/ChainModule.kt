package com.novavault.wallet.core.blockchain.di

import com.novavault.wallet.core.blockchain.ChainAdapter
import com.novavault.wallet.core.blockchain.UnavailableChainAdapter
import com.novavault.wallet.core.blockchain.tron.TronChainAdapter
import com.novavault.wallet.core.common.model.Chain
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ChainModule {

    @Provides
    @Singleton
    fun provideChainRegistry(tronAdapter: TronChainAdapter): com.novavault.wallet.core.blockchain.ChainRegistry =
        com.novavault.wallet.core.blockchain.ChainRegistry(
            listOf(
                tronAdapter,
                UnavailableChainAdapter(Chain.ETHEREUM),
                UnavailableChainAdapter(Chain.BNB_SMART_CHAIN),
                UnavailableChainAdapter(Chain.POLYGON),
                UnavailableChainAdapter(Chain.SOLANA),
            ),
        )
}
