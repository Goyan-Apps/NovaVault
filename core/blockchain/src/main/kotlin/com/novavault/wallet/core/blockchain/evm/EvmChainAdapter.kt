package com.novavault.wallet.core.blockchain.evm

import com.novavault.wallet.core.blockchain.ChainAdapter
import com.novavault.wallet.core.blockchain.rpc.JsonRpcClient
import com.novavault.wallet.core.common.error.AppError
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.common.model.AssetKind
import com.novavault.wallet.core.common.model.AssetRef
import com.novavault.wallet.core.common.model.BalanceSnapshot
import com.novavault.wallet.core.common.model.Chain
import com.novavault.wallet.core.common.model.DataSource
import com.novavault.wallet.core.common.model.NetworkStatus
import com.novavault.wallet.core.common.model.TxSummary
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode

/**
 * Read-only adapter for EVM mainnets (Ethereum, BNB Smart Chain) over JSON-RPC.
 *
 * Data sources: `eth_chainId` + `eth_blockNumber` (network identity/status),
 * `eth_getBalance` (native), `eth_call` on real ERC-20 contracts (balances +
 * name/symbol/decimals metadata fetched live from the chain). Every address is
 * checksum-validated (EIP-55). Nothing is fabricated: an unavailable value is
 * reported as unavailable.
 *
 * Known honest limitation: a public JSON-RPC node cannot enumerate which
 * ERC-20 tokens an address holds, so adapters probe a small curated list of
 * REAL mainnet contracts; holdings of other tokens are not visible.
 */
class EvmChainAdapter(
    override val chain: Chain,
    private val expectedChainIdHex: String,
    private val rpcUrl: String,
    private val fallbackRpcUrl: String?,
    private val rpc: JsonRpcClient,
    /** Real, verified mainnet token contracts probed for balances. */
    private val tokenContracts: List<String>,
) : ChainAdapter {

    override suspend fun networkStatus(): DataResult<NetworkStatus> {
        val chainIdResult = rpc.call("eth_chainId", emptyList(), rpcUrl, fallbackRpcUrl)
        val reported = when (chainIdResult) {
            is DataResult.Failure -> return chainIdResult
            is DataResult.Success -> (chainIdResult.data as? JsonPrimitive)?.contentOrNull
        } ?: return DataResult.Failure(AppError.Network(null, "Invalid chain id response"))
        // network identity check: the endpoint must answer for the expected chain
        if (!reported.equals(expectedChainIdHex, ignoreCase = true)) {
            return DataResult.Failure(
                AppError.Network(null, "Endpoint serves chain $reported, expected $expectedChainIdHex"),
            )
        }
        val height = when (val block = rpc.call("eth_blockNumber", emptyList(), rpcUrl, fallbackRpcUrl)) {
            is DataResult.Failure -> return block
            is DataResult.Success -> hexToLong((block.data as? JsonPrimitive)?.contentOrNull)
        }
        return DataResult.Success(
            NetworkStatus(
                chain = chain,
                endpoint = rpcUrl,
                isReachable = height != null && height > 0,
                latestBlockHeight = height,
                latencyMs = null,
                checkedAtMs = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun getBalances(address: String): DataResult<List<BalanceSnapshot>> {
        if (!validateAddress(address)) {
            return DataResult.Failure(AppError.Network(null, "Invalid ${chain.displayName} address"))
        }
        val now = System.currentTimeMillis()
        val result = ArrayList<BalanceSnapshot>()

        val nativeResult = rpc.call(
            "eth_getBalance",
            listOf(JsonPrimitive(address.lowercase()), JsonPrimitive("latest")),
            rpcUrl,
            fallbackRpcUrl,
        )
        val nativeHex = when (nativeResult) {
            is DataResult.Failure -> return nativeResult // node unreachable: fail loudly
            is DataResult.Success -> (nativeResult.data as? JsonPrimitive)?.contentOrNull
        }
        val nativeWei = nativeHex?.let { runCatching { BigInteger(it.removePrefix("0x"), 16) }.getOrNull() }
        if (nativeWei != null) {
            result += BalanceSnapshot(
                asset = AssetRef.native(chain),
                rawAmount = nativeWei.toString(),
                normalizedAmount = scale(nativeWei, 18),
                decimalsKnown = true,
                source = DataSource.VERIFIED,
                fetchedAtMs = now,
            )
        }

        for (contract in tokenContracts) {
            val raw = tokenBalanceOf(contract, address) ?: continue
            if (raw == BigInteger.ZERO) continue
            val meta = tokenMetadata(contract) ?: continue
            val decimals = meta.second.takeIf { it in 0..36 } ?: continue
            result += BalanceSnapshot(
                asset = AssetRef(
                    chain = chain,
                    id = contract,
                    symbol = meta.first?.takeIf { it.isNotBlank() } ?: shortContract(contract),
                    name = meta.first?.takeIf { it.isNotBlank() } ?: shortContract(contract),
                    decimals = decimals,
                    kind = AssetKind.TOKEN,
                    contractAddress = contract,
                    glyph = (meta.first ?: contract.take(2)).take(3),
                ),
                rawAmount = raw.toString(),
                normalizedAmount = scale(raw, decimals),
                decimalsKnown = true,
                source = DataSource.VERIFIED,
                fetchedAtMs = now,
            )
        }
        return DataResult.Success(result)
    }

    /**
     * Transaction history needs an indexer API, not a plain JSON-RPC node.
     * Reported honestly as unavailable instead of an empty list that would
     * look like "no transactions".
     */
    override suspend fun getTransactions(address: String, limit: Int): DataResult<List<TxSummary>> =
        DataResult.Failure(AppError.NotAvailable)

    override fun validateAddress(address: String): Boolean = Eip55.isValid(address)

    private suspend fun tokenBalanceOf(contract: String, address: String): BigInteger? {
        val response = ethCall(contract, "0x70a08231" + Eip55.padAddressTo32Bytes(address)) // balanceOf(address)
        val hex = response ?: return null
        return runCatching { BigInteger(hex.removePrefix("0x"), 16) }.getOrNull()
    }

    /** (symbol-or-name, decimals) fetched live from the contract; null when unreadable. */
    private suspend fun tokenMetadata(contract: String): Pair<String?, Int>? {
        val decimalsHex = ethCall(contract, "0x313ce567") ?: return null // decimals()
        val decimals = runCatching { BigInteger(decimalsHex.removePrefix("0x"), 16).toInt() }.getOrNull() ?: return null
        if (decimals !in 0..36) return null
        val symbol = decodeAbiString(ethCall(contract, "0x95d89b41")) // symbol()
        val name = decodeAbiString(ethCall(contract, "0x06fdde03")) // name()
        return (symbol ?: name) to decimals
    }

    private suspend fun ethCall(contract: String, data: String): String? {
        val callResult = rpc.call(
            "eth_call",
            listOf(
                buildJsonObject {
                    put("to", JsonPrimitive(contract))
                    put("data", JsonPrimitive(data))
                },
                JsonPrimitive("latest"),
            ),
            rpcUrl,
            fallbackRpcUrl,
        )
        return when (callResult) {
            is DataResult.Failure -> null // individual token failure skips that token only
            is DataResult.Success -> (callResult.data as? JsonPrimitive)?.contentOrNull
        }
    }

    /** Decodes an ABI-encoded dynamic string (or falls back to a bytes32 literal). */
    private fun decodeAbiString(hex: String?): String? {
        val clean = hex?.removePrefix("0x") ?: return null
        if (clean.length < 128) return null
        return runCatching {
            val dataOffset = BigInteger(clean.substring(0, 64), 16).toInt()
            val length = BigInteger(clean.substring(64, 128), 16).toInt()
            if (dataOffset in 1 until clean.length && length in 0 until clean.length) {
                // offset points at the length word; the bytes follow 32 bytes later
                val start = (dataOffset + 32) * 2
                val end = (start + length * 2).coerceAtMost(clean.length)
                String(
                    clean.substring(start, end)
                        .chunked(2)
                        .map { it.toInt(16).toByte() }
                        .toByteArray(),
                    Charsets.UTF_8,
                )
            } else {
                null
            }
        }.getOrNull()
            ?: clean.toByteArray().takeWhile { it.toInt() != 0 } // bytes32 fallback (e.g. MKR)
                .map { it.toChar() }.takeWhile { it.isLetterOrDigit() }.joinToString("")
                .ifEmpty { null }
    }

    private fun shortContract(contract: String): String = contract.take(10) + "..."

    private fun hexToLong(hex: String?): Long? = hex?.let {
        runCatching { BigInteger(it.removePrefix("0x"), 16).longValueExact() }.getOrNull()
    }

    private companion object {
        fun scale(raw: BigInteger, decimals: Int): BigDecimal =
            BigDecimal(raw).divide(BigDecimal(BigInteger.TEN.pow(decimals)), 20, RoundingMode.HALF_DOWN)
                .stripTrailingZeros()
    }
}
