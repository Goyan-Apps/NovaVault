package com.novavault.wallet.core.network.model

/** Presentation model for market rows. Reference data only (mainnet market pricing). */
data class CoinMarket(
    val id: String,
    val symbol: String,
    val name: String,
    val priceUsd: Double?,
    val change24hPercent: Double?,
    val marketCapRank: Int?,
    val marketCap: Double?,
    val sparkline: List<Double>,
    val imageUrl: String?,
)
