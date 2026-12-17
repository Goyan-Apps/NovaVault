package com.novavault.wallet.core.network.api

import com.novavault.wallet.core.network.dto.NowBlock
import com.novavault.wallet.core.network.dto.TronAccountEnvelope
import com.novavault.wallet.core.network.dto.TronTxEnvelope
import com.novavault.wallet.core.network.dto.Trc20TransferEnvelope
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** TronGrid-compatible REST API (Nile/Shasta testnets in this version). */
interface TronApi {

    @GET("v1/accounts/{address}")
    suspend fun account(@Path("address") base58Address: String): TronAccountEnvelope

    @GET("v1/accounts/{address}/transactions/trc20")
    suspend fun trc20Transfers(
        @Path("address") base58Address: String,
        @Query("limit") limit: Int = 20,
    ): Trc20TransferEnvelope

    @GET("v1/accounts/{address}/transactions")
    suspend fun transactions(
        @Path("address") base58Address: String,
        @Query("limit") limit: Int = 20,
    ): TronTxEnvelope

    /** Lightweight network-status probe. */
    @POST("wallet/getnowblock")
    suspend fun nowBlock(): NowBlock
}
