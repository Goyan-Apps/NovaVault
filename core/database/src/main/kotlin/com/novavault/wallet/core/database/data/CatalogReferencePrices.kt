package com.novavault.wallet.core.database.data

import com.novavault.wallet.core.common.di.IoDispatcher
import com.novavault.wallet.core.network.api.MarketDataApi
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * USD reference prices for catalog tokens, sourced from CoinGecko's TRON
 * ecosystem rows. Reference data only - never a guarantee, never a swap quote.
 * Offline behavior: the last successful snapshot is served; when nothing was
 * ever fetched the map is empty and the UI says the reference price is
 * unavailable instead of inventing one. Prices are never assumed to be $1.
 */
@Singleton
class CatalogReferencePrices @Inject constructor(
    private val marketApi: MarketDataApi,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {

    @Volatile
    private var cache: Map<String, Double> = emptyMap()

    @Volatile
    private var fetchedAt: Long = 0

    suspend fun refresh(): Map<String, Double> = withContext(ioDispatcher) {
        try {
            val rows = marketApi.tronEcosystemMarkets()
            val mapped = rows
                .filter { it.symbol.isNotBlank() && it.current_price != null }
                .associate { it.symbol.trim().uppercase() to it.current_price!! }
            if (mapped.isNotEmpty()) {
                cache = mapped
                fetchedAt = System.currentTimeMillis()
            }
        } catch (_: Throwable) {
            // provider unreachable: keep the previous snapshot, empty stays empty
        }
        cache
    }

    fun priceFor(symbol: String): Double? = cache[symbol.trim().uppercase()]

    fun isFresh(nowMs: Long = System.currentTimeMillis()): Boolean =
        cache.isNotEmpty() && nowMs - fetchedAt < TTL_MS

    companion object {
        const val TTL_MS = 10 * 60 * 1000L
    }
}
