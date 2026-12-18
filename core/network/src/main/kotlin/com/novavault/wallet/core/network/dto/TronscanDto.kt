package com.novavault.wallet.core.network.dto

import kotlinx.serialization.Serializable

/**
 * Tronscan TRC-20 token directory DTOs (api/token_trc20). Field names mirror the
 * live mainnet responses captured during development; tests pin the shapes.
 */
@Serializable
data class TronscanTokenListDto(
    val total: Long = 0,
    val trc20_tokens: List<TronscanTokenDto> = emptyList(),
)

@Serializable
data class TronscanTokenDto(
    val contract_address: String = "",
    val symbol: String = "",
    val name: String = "",
    val decimals: Int = -1,
    val holders_count: Long? = null,
    val icon_url: String? = null,
    val publicTag: String? = null,
    val blueTag: String? = null,
    val greyTag: String? = null,
    val redTag: String? = null,
    val market_cap_usd: Double? = null,
    val price: String? = null,
    val tokenType: String? = null,
    val date_created: Long? = null,
)

/**
 * CoinGecko market rows scoped to the TRON ecosystem, used as a secondary
 * catalog source and for reference prices. Reuses the same endpoint as the
 * markets feature with an extra category parameter.
 */
@kotlinx.serialization.Serializable
data class CoinCatalogRowDto(
    val id: String = "",
    val symbol: String = "",
    val name: String = "",
    val current_price: Double? = null,
    val image: String? = null,
    val market_cap_rank: Int? = null,
    val market_cap: Double? = null,
)
