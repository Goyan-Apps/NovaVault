package com.novavault.wallet.core.network.api

import com.novavault.wallet.core.network.dto.TronscanTokenListDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Public, HTTPS-only Tronscan TRC-20 token directory (mainnet).
 * Read-only metadata source: contract addresses, decimals, holders, logos.
 * Supports paging and per-contract lookup. Neither this endpoint nor any other
 * NovaVault request ever transmits secrets.
 */
interface TronTokenCatalogApi {

    @GET("api/token_trc20")
    suspend fun tokens(
        @Query("limit") limit: Int = 50,
        @Query("start") start: Int = 0,
        @Query("contract") contract: String? = null,
    ): TronscanTokenListDto
}
