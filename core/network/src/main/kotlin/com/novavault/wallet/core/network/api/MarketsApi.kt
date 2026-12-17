package com.novavault.wallet.core.network.api

import com.novavault.wallet.core.network.dto.CoinMarketDto
import com.novavault.wallet.core.network.dto.MarketChartDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/** CoinGecko public market data. Reference pricing only; testnet coins have no value. */
interface MarketsApi {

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
}
