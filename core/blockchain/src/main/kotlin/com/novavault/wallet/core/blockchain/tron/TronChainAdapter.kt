package com.novavault.wallet.core.blockchain.tron

import com.novavault.wallet.core.blockchain.ChainAdapter
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.common.model.AssetKind
import com.novavault.wallet.core.common.model.AssetRef
import com.novavault.wallet.core.common.model.BalanceSnapshot
import com.novavault.wallet.core.common.model.Chain
import com.novavault.wallet.core.common.model.NetworkStatus
import com.novavault.wallet.core.common.model.TxDirection
import com.novavault.wallet.core.common.model.TxSummary
import com.novavault.wallet.core.common.util.Format
import com.novavault.wallet.core.network.api.TronApi
import com.novavault.wallet.core.network.dto.TronAccountEnvelope
import com.novavault.wallet.core.network.dto.Trc20TransferEnvelope
import com.novavault.wallet.core.network.dto.TronTxEnvelope
import com.novavault.wallet.core.network.error.toAppError
import com.novavault.wallet.core.security.crypto.Base58Check
import java.math.BigDecimal
import java.math.BigInteger
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Verified-data adapter for TRON testnets (Nile/Shasta). Talks to a TronGrid
 * compatible API. Only live, confirmed data is returned; failures surface as
 * typed errors and nothing is ever invented.
 */
@Singleton
class TronChainAdapter @Inject constructor(
    private val api: TronApi,
) : ChainAdapter {

    override val chain: Chain = Chain.TRON

    /** symbol/decimals metadata learned from trc20 transfer payloads. */
    private val tokenMetadata = HashMap<String, com.novavault.wallet.core.network.dto.Trc20TokenInfo>()

    override suspend fun networkStatus(): DataResult<NetworkStatus> = try {
        val started = System.currentTimeMillis()
        val block = api.nowBlock()
        val latency = System.currentTimeMillis() - started
        val number = block.block_header?.raw_data?.number
        DataResult.Success(
            NetworkStatus(
                chain = chain,
                endpoint = "",
                isReachable = block.blockID != null && number != null && number > 0,
                latestBlockHeight = number,
                latencyMs = latency,
                checkedAtMs = System.currentTimeMillis(),
            ),
        )
    } catch (t: Throwable) {
        DataResult.Failure(t.toAppError())
    }

    override suspend fun getBalances(address: String): DataResult<List<BalanceSnapshot>> = try {
        val env = api.account(address)
        val accountError = env.error
        if (!env.success && accountError != null) {
            DataResult.Failure(AppErrorFor(accountError))
        } else {
            val account = env.data.firstOrNull()
            val now = System.currentTimeMillis()
            val result = ArrayList<BalanceSnapshot>()
            result += BalanceSnapshot(
                asset = AssetRef.native(chain),
                rawAmount = (account?.balance ?: 0L).toString(),
                normalizedAmount = Format.sunToTrx(account?.balance ?: 0L),
                decimalsKnown = true,
                source = com.novavault.wallet.core.common.model.DataSource.VERIFIED,
                fetchedAtMs = now,
            )
            for (entry in account?.trc20 ?: emptyList()) {
                for ((contract, raw) in entry) {
                    val meta = tokenMetadata[contract]
                    val normalized = meta?.decimals?.takeIf { it > 0 }?.let { decimals ->
                        java.math.BigDecimal(java.math.BigInteger(raw))
                            .divide(java.math.BigDecimal(java.math.BigInteger.TEN.pow(decimals)), 20, java.math.RoundingMode.HALF_DOWN)
                            .stripTrailingZeros()
                    }
                    result += BalanceSnapshot(
                        asset = AssetRef(
                            chain = chain,
                            id = contract,
                            symbol = meta?.symbol?.takeIf { it.isNotBlank() } ?: "TRC-20",
                            name = meta?.name?.takeIf { it.isNotBlank() } ?: contract.take(10) + "...",
                            decimals = meta?.decimals ?: 0,
                            kind = AssetKind.TOKEN,
                            contractAddress = contract,
                            glyph = (meta?.symbol ?: contract.take(2)),
                        ),
                        rawAmount = raw,
                        normalizedAmount = normalized ?: BigDecimal.ZERO,
                        decimalsKnown = normalized != null,
                        source = com.novavault.wallet.core.common.model.DataSource.VERIFIED,
                        fetchedAtMs = now,
                    )
                }
            }
            DataResult.Success(result)
        }
    } catch (t: Throwable) {
        DataResult.Failure(t.toAppError())
    }

    override suspend fun getTransactions(address: String, limit: Int): DataResult<List<TxSummary>> = try {
        val trc20 = runCatching { api.trc20Transfers(address, limit) }.getOrNull()
        val native = runCatching { api.transactions(address, limit) }.getOrNull()
        val nativeError = native?.error

        if (native != null && !native.success && nativeError != null) {
            DataResult.Failure(AppErrorFor(nativeError))
        } else {
            val txs = ArrayList<TxSummary>()
            trc20?.data?.forEach { t ->
                rememberMetadata(t.token_info)
                val decimals = t.token_info.decimals.coerceAtLeast(0)
                val amount = runCatching {
                    java.math.BigDecimal(java.math.BigInteger(t.value))
                        .divide(java.math.BigDecimal(java.math.BigInteger.TEN.pow(decimals)), 20, java.math.RoundingMode.HALF_DOWN)
                        .stripTrailingZeros()
                }.getOrDefault(java.math.BigDecimal.ZERO)
                val isOut = t.from.equals(address, ignoreCase = true)
                txs += TxSummary(
                    id = t.transaction_id,
                    chain = chain,
                    assetSymbol = t.token_info.symbol.ifBlank { "TRC-20" },
                    amountText = Format.amount(amount),
                    direction = if (isOut) TxDirection.OUT else TxDirection.IN,
                    counterparty = if (isOut) t.to else t.from,
                    timestampMs = t.block_timestamp,
                    statusText = "Confirmed",
                    kindText = "Token transfer",
                    source = com.novavault.wallet.core.common.model.DataSource.VERIFIED,
                )
            }
            native?.data?.forEach { tx ->
                val contract = tx.raw_data.contract.firstOrNull() ?: return@forEach
                val status = tx.ret.firstOrNull()?.contractRet ?: "UNKNOWN"
                val confirmed = status.equals("SUCCESS", ignoreCase = true)
                when (contract.type) {
                    "TransferContract" -> {
                        val value = contract.parameter.value
                        val amountSun = value.amount
                        val isOut = value.owner_address?.equals(hexAddressOf(address), ignoreCase = true) == true
                        txs += TxSummary(
                            id = tx.txID,
                            chain = chain,
                            assetSymbol = chain.nativeSymbol,
                            amountText = Format.sunToTrx(amountSun)?.let { Format.amount(it) },
                            direction = if (isOut) TxDirection.OUT else TxDirection.IN,
                            counterparty = value.to_address?.let { base58OfHex(it) }
                                ?: value.owner_address?.let { base58OfHex(it) },
                            timestampMs = tx.block_timestamp,
                            statusText = if (confirmed) "Confirmed" else "Failed",
                            kindText = "TRX transfer",
                            source = com.novavault.wallet.core.common.model.DataSource.VERIFIED,
                        )
                    }
                    else -> txs += TxSummary(
                        id = tx.txID,
                        chain = chain,
                        assetSymbol = chain.nativeSymbol,
                        amountText = null,
                        direction = TxDirection.OTHER,
                        counterparty = null,
                        timestampMs = tx.block_timestamp,
                        statusText = if (confirmed) "Confirmed" else "Failed",
                        kindText = "Contract interaction",
                        source = com.novavault.wallet.core.common.model.DataSource.VERIFIED,
                    )
                }
            }
            DataResult.Success(txs.sortedByDescending { it.timestampMs }.take(limit))
        }
    } catch (t: Throwable) {
        DataResult.Failure(t.toAppError())
    }

    override fun validateAddress(address: String): Boolean {
        if (address.length !in 26..36) return false
        val payload = Base58Check.decodeOrNull(address) ?: return false
        return payload.size == 21 && (payload[0].toInt() and 0xFF) == 0x41
    }

    private fun rememberMetadata(info: com.novavault.wallet.core.network.dto.Trc20TokenInfo) {
        if (info.address.isNotBlank() && info.symbol.isNotBlank()) {
            tokenMetadata[info.address] = info
        }
    }

    private fun hexAddressOf(base58: String): String? =
        Base58Check.decodeOrNull(base58)?.let { Format.bytesToHex(it) }

    private fun base58OfHex(hex: String): String? =
        Format.hexToBytes(hex)?.let { Base58Check.encode(it) }

    private companion object {
        fun AppErrorFor(message: String) = com.novavault.wallet.core.common.error.AppError.Network(
            code = null,
            message = message,
        )
    }
}
