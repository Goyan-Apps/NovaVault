package com.novavault.wallet.core.network.api

import com.novavault.wallet.core.network.dto.NowBlock
import com.novavault.wallet.core.network.dto.TronAccountEnvelope
import com.novavault.wallet.core.network.dto.TronNodeInfo
import com.novavault.wallet.core.network.dto.TronTxEnvelope
import com.novavault.wallet.core.network.dto.Trc20TransferEnvelope
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * TronGrid-compatible REST API.
 *
 * This interface exposes READ endpoints only. NovaVault never signs,
 * creates or broadcasts transactions on any network; the MainnetGuard
 * interceptor additionally blocks write paths at the HTTP layer.
 */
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

    /** Lightweight network-status probe (read-only full-node call). */
    @POST("wallet/getnowblock")
    suspend fun nowBlock(): NowBlock

    /** Confirms the endpoint serves the expected TRON network (read-only full-node call). */
    @POST("wallet/getnodeinfo")
    suspend fun nodeInfo(): TronNodeInfo
}
