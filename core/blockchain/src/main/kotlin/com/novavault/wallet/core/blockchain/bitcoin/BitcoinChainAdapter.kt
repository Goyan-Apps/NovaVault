package com.novavault.wallet.core.blockchain.bitcoin

import com.novavault.wallet.core.blockchain.ChainAdapter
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
import com.novavault.wallet.core.common.util.Format
import com.novavault.wallet.core.network.api.EsploraApi
import com.novavault.wallet.core.network.error.toAppError
import com.novavault.wallet.core.network.dto.EsploraTx
import com.novavault.wallet.core.security.crypto.Base58Check
import java.math.BigDecimal

/**
 * Read-only Bitcoin adapter over the Blockstream Esplora REST API (no API key).
 *
 * Balance = confirmed chain_stats funded - spent satoshis. Mempool totals are
 * deliberately excluded: only confirmed data is ever displayed. Transaction
 * history uses the address txs endpoint. Address validation accepts P2PKH
 * (1...), P2SH (3...) and native segwit/taproot (bc1q.../bc1p...).
 *
 * Bitcoin has no token layer; the token requirements apply "where applicable".
 */
class BitcoinChainAdapter(
    private val api: EsploraApi,
    override val chain: Chain = Chain.BITCOIN,
) : ChainAdapter {

    override suspend fun networkStatus(): DataResult<NetworkStatus> = try {
        val started = System.currentTimeMillis()
        val tip = api.tipHeight()
        val height = tip.toString().replace(Regex("[^0-9]"), "").toLongOrNull()
        DataResult.Success(
            NetworkStatus(
                chain = chain,
                endpoint = "blockstream.info/api",
                isReachable = height != null && height > 0,
                latestBlockHeight = height,
                latencyMs = System.currentTimeMillis() - started,
                checkedAtMs = System.currentTimeMillis(),
            ),
        )
    } catch (t: Throwable) {
        DataResult.Failure(t.toAppError())
    }

    override suspend fun getBalances(address: String): DataResult<List<BalanceSnapshot>> {
        if (!validateAddress(address)) {
            return DataResult.Failure(AppError.Network(null, "Invalid Bitcoin address"))
        }
        return try {
            val stats = api.addressStats(address)
            val satoshis = stats.chainStats.fundedTxoSum - stats.chainStats.spentTxoSum
            DataResult.Success(
                listOf(
                    BalanceSnapshot(
                        asset = AssetRef(
                            chain = chain,
                            id = "bitcoin-native",
                            symbol = chain.nativeSymbol,
                            name = chain.displayName,
                            decimals = 8,
                            kind = AssetKind.NATIVE,
                            contractAddress = null,
                            glyph = chain.nativeSymbol.take(2),
                        ),
                        rawAmount = satoshis.toString(),
                        normalizedAmount = BigDecimal(satoshis)
                            .divide(BigDecimal(100_000_000), 20, java.math.RoundingMode.HALF_DOWN)
                            .stripTrailingZeros(),
                        decimalsKnown = true,
                        source = DataSource.VERIFIED,
                        fetchedAtMs = System.currentTimeMillis(),
                    ),
                ),
            )
        } catch (t: Throwable) {
            DataResult.Failure(t.toAppError())
        }
    }

    override suspend fun getTransactions(address: String, limit: Int): DataResult<List<TxSummary>> {
        if (!validateAddress(address)) {
            return DataResult.Failure(AppError.Network(null, "Invalid Bitcoin address"))
        }
        return try {
            val txs = api.addressTxs(address)
            val summaries = txs.mapNotNull { tx -> tx.toSummary(address) }
            DataResult.Success(summaries.sortedByDescending { it.timestampMs }.take(limit))
        } catch (t: Throwable) {
            DataResult.Failure(t.toAppError())
        }
    }

    override fun validateAddress(address: String): Boolean = when {
        address.length in 26..35 -> isValidBase58Address(address)
        address.lowercase().startsWith("bc1") -> Bech32.isValidMainnet(address) // BIP-173 allows all-upper
        else -> false
    }

    /** P2PKH (0x00) / P2SH (0x05) mainnet base58check payloads. */
    private fun isValidBase58Address(address: String): Boolean {
        val payload = Base58Check.decodeOrNull(address) ?: return false
        if (payload.size != 21) return false
        val version = payload[0].toInt() and 0xFF
        return version == 0x00 || version == 0x05
    }

    /**
     * A transaction is attributed to [address] when a prevout feeding it is
     * owned by the address (OUT) or one of its outputs pays it (IN). Amount is
     * computed from the matching side only; unclear cases render honestly
     * without an amount.
     */
    private fun EsploraTx.toSummary(address: String): TxSummary? {
        val received = vout.filter { it.address == address }.sumOf { it.value }
        val sentFrom = vin.sumOf { vin ->
            val prevout = vin.prevout
            if (prevout?.address == address) prevout.value else 0L
        }
        val direction = when {
            sentFrom > 0 && received > 0 -> TxDirection.OTHER // self/consolidation transfer
            sentFrom > 0 -> TxDirection.OUT
            received > 0 -> TxDirection.IN
            else -> return null // unrelated transaction (should not happen for address txs)
        }
        val amount = when (direction) {
            TxDirection.IN -> received
            TxDirection.OUT -> sentFrom - (vout.filter { it.address == address }.sumOf { it.value }) - feeOf()
            TxDirection.OTHER -> received
        }.coerceAtLeast(0)
        return TxSummary(
            id = txid,
            chain = chain,
            assetSymbol = chain.nativeSymbol,
            amountText = if (direction == TxDirection.OUT || direction == TxDirection.IN) {
                Format.amount(BigDecimal(amount).divide(BigDecimal(100_000_000), 20, java.math.RoundingMode.HALF_DOWN))
            } else {
                null
            },
            direction = direction,
            counterparty = when (direction) {
                TxDirection.OUT -> vout.firstOrNull { it.address != address }?.address
                TxDirection.IN -> vin.firstOrNull { it.prevout?.address != address }?.prevout?.address
                TxDirection.OTHER -> null
            },
            timestampMs = blockTime ?: 0,
            statusText = if (status.confirmed) "Confirmed" else "Pending",
            kindText = "Bitcoin transfer",
            source = DataSource.VERIFIED,
        )
    }

    private fun EsploraTx.feeOf(): Long = fee ?: 0
}
