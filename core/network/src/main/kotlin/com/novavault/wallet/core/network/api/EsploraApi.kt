package com.novavault.wallet.core.network.api

import com.novavault.wallet.core.network.dto.EsploraAddressStats
import com.novavault.wallet.core.network.dto.EsploraTip
import com.novavault.wallet.core.network.dto.EsploraTx
import retrofit2.http.GET
import retrofit2.http.Path

/**
 * Blockstream Esplora REST API (Bitcoin mainnet). READ endpoints only; no
 * key required. NovaVault never posts transaction data anywhere.
 */
interface EsploraApi {

    @GET("address/{address}")
    suspend fun addressStats(@Path("address") address: String): EsploraAddressStats

    /** Up to [limit] most recent transactions touching the address (confirmed or mempool). */
    @GET("address/{address}/txs")
    suspend fun addressTxs(@Path("address") address: String): List<EsploraTx>

    @GET("blocks/tip/height")
    suspend fun tipHeight(): EsploraTip
}
