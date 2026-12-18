package com.novavault.wallet.core.network.dto

import kotlinx.serialization.Serializable

/** Minimal CoinGecko contract-detail payload (market_data.current_price.usd). */
@Serializable
data class CoinContractDto(
    val id: String? = null,
    val symbol: String? = null,
    val name: String? = null,
    val marketData: CoinContractMarketData? = null,
) {
    val priceUsd: Double? get() = marketData?.currentPrice?.get("usd")
}

@Serializable
data class CoinContractMarketData(
    @kotlinx.serialization.SerialName("current_price")
    val currentPrice: Map<String, Double> = emptyMap(),
)
