package com.novavault.wallet.core.network.repository

import com.novavault.wallet.core.common.error.AppError
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.network.api.MarketDataApi
import com.novavault.wallet.core.network.dto.CoinContractDto
import com.novavault.wallet.core.network.error.toAppError
import com.novavault.wallet.core.network.model.CoinMarket
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Live market data with a small in-memory cache of the last successful fetch.
 * Cached rows keep their [CoinMarket] identity; the UI must label cache age.
 */
@Singleton
class MarketsRepository @Inject constructor(
    private val api: MarketDataApi,
) {
    private var cachedMarkets: List<CoinMarket>? = null
    private var cachedAt: Long = 0
    private val cachedTokenPrices = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, Double>>()

    private companion object {
        const val TOKEN_PRICE_TTL_MS = 5 * 60 * 1000L
    }

    val lastKnownMarkets: List<CoinMarket>? get() = cachedMarkets
    val lastKnownAt: Long get() = cachedAt

    suspend fun markets(forceRefresh: Boolean = false): DataResult<List<CoinMarket>> {
        if (!forceRefresh) {
            cachedMarkets?.let { return DataResult.Success(it) }
        }
        return try {
            val dtos = api.markets()
            val mapped = dtos.map {
                CoinMarket(
                    id = it.id,
                    symbol = it.symbol.uppercase(),
                    name = it.name,
                    priceUsd = it.current_price,
                    change24hPercent = it.price_change_percentage_24h,
                    marketCapRank = it.market_cap_rank,
                    marketCap = it.market_cap,
                    sparkline = it.sparkline_in_7d?.price ?: emptyList(),
                    imageUrl = it.image,
                )
            }
            cachedMarkets = mapped
            cachedAt = System.currentTimeMillis()
            DataResult.Success(mapped)
        } catch (t: Throwable) {
            cachedMarkets?.let {
                // serve stale data only when the failure is transport level, keep honest error
                return DataResult.Failure(t.toAppError())
            }
            DataResult.Failure(t.toAppError())
        }
    }

    /**
     * Reference USD price for one token contract on a CoinGecko platform.
     * Results are cached per (platform, contract) with a small TTL so list
     * rendering does not hammer the provider; failures surface as errors and
     * never as invented prices.
     */
    suspend fun tokenPrice(platform: String, contract: String): DataResult<Double> {
        val key = "$platform:$contract".lowercase()
        cachedTokenPrices[key]?.let { (at, price) ->
            if (System.currentTimeMillis() - at < TOKEN_PRICE_TTL_MS) return DataResult.Success(price)
        }
        return try {
            val dto = api.tokenByContract(platform, contract)
            val price = dto.priceUsd ?: return DataResult.Failure(AppError.NotAvailable)
            cachedTokenPrices[key] = System.currentTimeMillis() to price
            DataResult.Success(price)
        } catch (t: Throwable) {
            DataResult.Failure(t.toAppError())
        }
    }

    suspend fun marketChart(coinId: String, days: Int = 7): DataResult<List<Double>> = try {
        val chart = api.marketChart(coinId, days = days)
        DataResult.Success(chart.prices.mapNotNull { row -> row.getOrNull(1) })
    } catch (t: Throwable) {
        DataResult.Failure(t.toAppError())
    }

    fun findBySymbol(symbol: String): CoinMarket? =
        cachedMarkets?.firstOrNull { it.symbol.equals(symbol, ignoreCase = true) }
}
