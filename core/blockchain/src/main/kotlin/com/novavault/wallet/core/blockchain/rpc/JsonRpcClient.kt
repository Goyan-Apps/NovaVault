package com.novavault.wallet.core.blockchain.rpc

import com.novavault.wallet.core.common.error.AppError
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.network.error.toAppError
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.atomic.AtomicInteger

/**
 * Minimal JSON-RPC 2.0 client over OkHttp, shared by the EVM and Solana
 * adapters. READ method calls only - the client has no surface for anything
 * else. Transport failures, HTTP error statuses, rate limits and JSON-RPC
 * error objects all map onto typed [AppError]s; responses are validated
 * before they reach the adapters. [fallbackUrl] is tried once when the
 * primary endpoint fails at transport or server level.
 */
class JsonRpcClient(
    private val okHttpClient: OkHttpClient,
    private val json: Json,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val nextId = AtomicInteger(1)

    suspend fun call(
        method: String,
        params: List<JsonElement>,
        url: String,
        fallbackUrl: String? = null,
    ): DataResult<JsonElement> = withContext(ioDispatcher) {
        val body = buildJsonObject {
            put("jsonrpc", JsonPrimitive("2.0"))
            put("id", JsonPrimitive(nextId.getAndIncrement()))
            put("method", JsonPrimitive(method))
            put("params", JsonArray(params))
        }.toString().toRequestBody("application/json".toMediaType())

        val primary = post(url, body)
        if (primary !is DataResult.Failure) {
            return@withContext primary
        }
        // transport/server-level failures get one retry against the fallback
        if (fallbackUrl != null && primary.error !is AppError.Parsing) {
            val retry = post(fallbackUrl, body)
            if (retry !is DataResult.Failure) return@withContext retry
            return@withContext DataResult.Failure(primary.error)
        }
        primary
    }

    private fun post(url: String, body: okhttp3.RequestBody): DataResult<JsonElement> = try {
        val request = Request.Builder().url(url).post(body).build()
        okHttpClient.newCall(request).execute().use { response ->
            when {
                response.code == 429 -> DataResult.Failure(
                    AppError.Network(code = 429, message = "RPC rate limit reached"),
                )
                !response.isSuccessful -> DataResult.Failure(
                    AppError.Network(code = response.code, message = "RPC HTTP ${response.code}"),
                )
                else -> {
                    val text = response.body?.string() ?: return DataResult.Failure(
                        AppError.Network(code = null, message = "Empty RPC response"),
                    )
                    parseRpcResponse(text)
                }
            }
        }
    } catch (t: Throwable) {
        DataResult.Failure(t.toAppError())
    }

    private fun parseRpcResponse(text: String): DataResult<JsonElement> {
        val root = try {
            json.parseToJsonElement(text) as? JsonObject
                ?: return DataResult.Failure(AppError.Parsing)
        } catch (t: Throwable) {
            return DataResult.Failure(AppError.Parsing)
        }
        val error = root["error"] as? JsonObject
        if (error != null) {
            val message = (error["message"] as? JsonPrimitive)?.content ?: "RPC error"
            return DataResult.Failure(AppError.Network(code = null, message = message))
        }
        val result = root["result"]
            ?: return DataResult.Failure(AppError.Network(code = null, message = "RPC response missing result"))
        if (result is kotlinx.serialization.json.JsonNull) {
            return DataResult.Failure(
                AppError.Network(code = null, message = "RPC result is null (unknown address or unsupported method)"),
            )
        }
        return DataResult.Success(result)
    }
}
