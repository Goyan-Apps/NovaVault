package com.novavault.wallet.core.network.dto

import kotlinx.serialization.Serializable

/** CoinGecko public API DTOs (verified against live responses; 429s are expected and handled). */
@Serializable
data class CoinMarketDto(
    val id: String = "",
    val symbol: String = "",
    val name: String = "",
    val image: String? = null,
    val current_price: Double? = null,
    val market_cap: Double? = null,
    val market_cap_rank: Int? = null,
    val total_volume: Double? = null,
    val price_change_percentage_24h: Double? = null,
    val sparkline_in_7d: SparklineDto? = null,
    val last_updated: String? = null,
)

@Serializable
data class SparklineDto(val price: List<Double> = emptyList())

@Serializable
data class MarketChartDto(val prices: List<List<Double>> = emptyList())
