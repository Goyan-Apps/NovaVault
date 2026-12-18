package com.novavault.wallet.core.blockchain.solana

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
import com.novavault.wallet.core.common.model.TxDirection
import com.novavault.wallet.core.common.model.TxSummary
import com.novavault.wallet.core.network.error.toAppError
import com.novavault.wallet.core.security.crypto.Base58Check
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode

/**
 * Read-only Solana mainnet adapter over the public JSON-RPC
 * (api.mainnet-beta.solana.com).
 *
 * - `getVersion` / `getBlockHeight` for network identity and status
 * - `getBalance` for native SOL (lamports / 1e9)
 * - `getTokenAccountsByOwner` (SPL Token program, jsonParsed) for token
 *   balances incl. decimals; mint symbol/name are NOT carried by the RPC
 *   payload, so tokens render as "SPL" + mint prefix - an honest limitation
 *   documented in the README (no name/symbol is ever invented)
 * - `getSignaturesForAddress` for confirmed transaction signatures; amounts
 *   require a per-signature fetch, so history rows show signature + status
 *
 * Address validation: base58 decode of exactly 32 bytes (no checksum - that is
 * the Solana ed25519 pubkey format).
 */
class SolanaChainAdapter(
    private val rpc: JsonRpcClient,
    private val rpcUrl: String,
    override val chain: Chain = Chain.SOLANA,
) : ChainAdapter {

    private val tokenProgramId = "TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA"

    override suspend fun networkStatus(): DataResult<NetworkStatus> {
        val versionResult = rpc.call("getVersion", emptyList(), rpcUrl)
        val versionText = when (versionResult) {
            is DataResult.Failure -> return versionResult
            is DataResult.Success -> (versionResult.data as? JsonObject)?.get("solana-core")
                ?.let { (it as? JsonPrimitive)?.contentOrNull }
        } ?: return DataResult.Failure(AppError.Network(null, "Invalid version response"))
        val height = when (val heightResult = rpc.call("getBlockHeight", emptyList(), rpcUrl)) {
            is DataResult.Failure -> return heightResult
            is DataResult.Success -> (heightResult.data as? JsonPrimitive)?.contentOrNull?.toLongOrNull()
        }
        return DataResult.Success(
            NetworkStatus(
                chain = chain,
                endpoint = rpcUrl,
                isReachable = versionText.isNotBlank() && height != null && height > 0,
                latestBlockHeight = height,
                latencyMs = null,
                checkedAtMs = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun getBalances(address: String): DataResult<List<BalanceSnapshot>> {
        if (!validateAddress(address)) {
            return DataResult.Failure(AppError.Network(null, "Invalid Solana address"))
        }
        val now = System.currentTimeMillis()
        val result = ArrayList<BalanceSnapshot>()

        val balanceResult = rpc.call("getBalance", listOf(JsonPrimitive(address)), rpcUrl)
        val lamports = when (balanceResult) {
            is DataResult.Failure -> return balanceResult
            is DataResult.Success -> (balanceResult.data as? JsonObject)?.get("value")
                ?.let { (it as? JsonPrimitive)?.contentOrNull?.toLongOrNull() }
        }
        if (lamports != null) {
            result += BalanceSnapshot(
                asset = AssetRef.native(chain),
                rawAmount = lamports.toString(),
                normalizedAmount = BigDecimal(lamports)
                    .divide(BigDecimal(1_000_000_000), 20, RoundingMode.HALF_DOWN)
                    .stripTrailingZeros(),
                decimalsKnown = true,
                source = DataSource.VERIFIED,
                fetchedAtMs = now,
            )
        }

        val tokenAccountsResult = rpc.call(
            "getTokenAccountsByOwner",
            listOf(
                JsonPrimitive(address),
                buildJsonObject { put("programId", JsonPrimitive(tokenProgramId)) },
                buildJsonObject { put("encoding", JsonPrimitive("jsonParsed")) },
            ),
            rpcUrl,
        )
        val accounts = when (tokenAccountsResult) {
            is DataResult.Failure -> emptyList() // token listing failure does not hide the native balance
            is DataResult.Success -> ((tokenAccountsResult.data as? JsonObject)?.get("value") as? JsonArray)
                ?.filterIsInstance<JsonObject>()
                ?.mapNotNull { account -> parseTokenAccount(account) }
                .orEmpty()
        }

        for ((mint, decimals, raw) in tokenAccountsToBalances(accounts)) {
            result += BalanceSnapshot(
                asset = AssetRef(
                    chain = chain,
                    id = mint,
                    symbol = "SPL",
                    name = shortMint(mint),
                    decimals = decimals,
                    kind = AssetKind.TOKEN,
                    contractAddress = mint,
                    glyph = "SP",
                ),
                rawAmount = raw,
                normalizedAmount = BigDecimal(BigInteger(raw))
                    .divide(BigDecimal(BigInteger.TEN.pow(decimals)), 20, RoundingMode.HALF_DOWN)
                    .stripTrailingZeros(),
                decimalsKnown = decimals in 0..12,
                source = DataSource.VERIFIED,
                fetchedAtMs = now,
            )
        }
        return DataResult.Success(result)
    }

    private fun parseTokenAccount(account: JsonObject): Triple<String, Int, String>? {
        val parsed = ((account["account"] as? JsonObject)
            ?.get("data") as? JsonObject)
            ?.get("parsed") as? JsonObject ?: return null
        val info = parsed["info"] as? JsonObject ?: return null
        val mint = (info["mint"] as? JsonPrimitive)?.contentOrNull ?: return null
        val amount = info["tokenAmount"] as? JsonObject ?: return null
        val decimals = (amount["decimals"] as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: return null
        val raw = (amount["amount"] as? JsonPrimitive)?.contentOrNull ?: return null
        return Triple(mint, decimals, raw)
    }

    private fun tokenAccountsToBalances(accounts: List<Triple<String, Int, String>>): List<Triple<String, Int, String>> {
        if (accounts.isEmpty()) return emptyList()
        // de-duplicate ATAs holding the same mint (owner may own several accounts per mint)
        return accounts
            .groupBy { it.first }
            .map { (mint, group) ->
                val decimals = group.first().second
                val total = group.sumOf { runCatching { BigInteger(it.third) }.getOrDefault(BigInteger.ZERO) }
                Triple(mint, decimals, total.toString())
            }
    }

    override suspend fun getTransactions(address: String, limit: Int): DataResult<List<TxSummary>> {
        if (!validateAddress(address)) {
            return DataResult.Failure(AppError.Network(null, "Invalid Solana address"))
        }
        val signaturesResult = rpc.call(
            "getSignaturesForAddress",
            listOf(JsonPrimitive(address), buildJsonObject { put("limit", JsonPrimitive(limit)) }),
            rpcUrl,
        )
        val signatures = when (signaturesResult) {
            is DataResult.Failure -> return signaturesResult
            is DataResult.Success -> signaturesResult.data as? JsonArray
                ?: return DataResult.Failure(AppError.Network(null, "Unexpected history response"))
        }
        val rows = signatures.mapNotNull { el ->
            val entry = el as? JsonObject ?: return@mapNotNull null
            val sig = (entry["signature"] as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
            val err = entry["err"]
            val failed = err !is kotlinx.serialization.json.JsonNull && err != null
            val blockTime = (entry["blockTime"] as? JsonPrimitive)?.contentOrNull?.toLongOrNull() ?: 0L
            TxSummary(
                id = sig,
                chain = chain,
                assetSymbol = chain.nativeSymbol,
                amountText = null, // per-signature amount needs an extra fetch; never guessed
                direction = TxDirection.OTHER,
                counterparty = null,
                timestampMs = blockTime,
                statusText = if (failed) "Failed" else "Confirmed",
                kindText = "Solana transaction",
                source = DataSource.VERIFIED,
            )
        }
        return DataResult.Success(rows)
    }

    override fun validateAddress(address: String): Boolean {
        if (address.length !in 32..44) return false
        val bytes = Base58Check.decodeRawOrNull(address) ?: return false
        return bytes.size == 32
    }

    private fun shortMint(mint: String): String = "SPL token ${mint.take(6)}..."
}
