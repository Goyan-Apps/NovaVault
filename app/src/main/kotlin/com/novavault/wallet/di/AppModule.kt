package com.novavault.wallet.di

import com.novavault.wallet.core.blockchain.tron.TronBalanceCache
import com.novavault.wallet.core.blockchain.tron.TokenMetadataProvider
import com.novavault.wallet.core.common.di.ApplicationScope
import com.novavault.wallet.core.common.settings.UserPreferencesRepository
import com.novavault.wallet.core.database.data.TokenCatalogRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** Binds the token catalog as the metadata source for on-chain balance display. */
@Module
@InstallIn(SingletonComponent::class)
abstract class MetadataBindingModule {

    @Binds
    abstract fun bindTokenMetadataProvider(
        impl: CatalogTokenMetadataProvider,
    ): TokenMetadataProvider
}

@Singleton
class CatalogTokenMetadataProvider @Inject constructor(
    private val catalogRepository: TokenCatalogRepository,
) : TokenMetadataProvider {

    override suspend fun metadataForContract(contract: String): TokenMetadataProvider.TokenMetadata? =
        catalogRepository.metadataForContract(contract)
}

/**
 * Invalidates per-network in-memory caches whenever the user switches networks,
 * so nothing from the previous network can linger.
 */
@Singleton
class NetworkSwitchObserver @Inject constructor(
    preferencesRepository: UserPreferencesRepository,
    private val balanceCache: TronBalanceCache,
    @ApplicationScope scope: CoroutineScope,
) {
    init {
        scope.launch {
            preferencesRepository.preferences
                .map { it.networkId }
                .distinctUntilChanged()
                .drop(1) // initial emission is not a "switch"
                .collect {
                    balanceCache.clearAll()
                }
        }
    }
}
