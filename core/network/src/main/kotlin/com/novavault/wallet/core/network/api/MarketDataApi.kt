package com.novavault.wallet.core.network.api

import com.novavault.wallet.core.network.dto.CoinCatalogRowDto
import com.novavault.wallet.core.network.dto.CoinContractDto
import com.novavault.wallet.core.network.dto.CoinMarketDto
import com.novavault.wallet.core.network.dto.MarketChartDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * CoinGecko public market data. Reference pricing only; testnet coins have no value.
 * The TRON-ecosystem catalog endpoint powers the token directory's reference prices.
 */
interface MarketDataApi {

    @GET("api/v3/coins/markets")
    suspend fun markets(
        @Query("vs_currency") currency: String = "usd",
        @Query("order") order: String = "market_cap_desc",
        @Query("per_page") perPage: Int = 50,
        @Query("page") page: Int = 1,
        @Query("sparkline") sparkline: Boolean = true,
    ): List<CoinMarketDto>

    @GET("api/v3/coins/{id}/market_chart")
    suspend fun marketChart(
        @Path("id") coinId: String,
        @Query("vs_currency") currency: String = "usd",
        @Query("days") days: Int = 7,
    ): MarketChartDto

    /** Reference price for one token contract on a CoinGecko platform ("ethereum", "binance-smart-chain"). */
    @GET("api/v3/coins/{platform}/contract/{contract}")
    suspend fun tokenByContract(
        @Path("platform") platform: String,
        @Path("contract") contract: String,
        @Query("localization") localization: Boolean = false,
        @Query("tickers") tickers: Boolean = false,
        @Query("market_data") marketData: Boolean = true,
        @Query("community_data") communityData: Boolean = false,
        @Query("developer_data") developerData: Boolean = false,
    ): CoinContractDto

    /** Top TRON-ecosystem tokens (reference prices + logos for the catalog). */
    @GET("api/v3/coins/markets")
    suspend fun tronEcosystemMarkets(
        @Query("vs_currency") currency: String = "usd",
        @Query("category") category: String = "tron-ecosystem",
        @Query("order") order: String = "market_cap_desc",
        @Query("per_page") perPage: Int = 125,
        @Query("page") page: Int = 1,
        @Query("sparkline") sparkline: Boolean = false,
    ): List<CoinCatalogRowDto>
}
