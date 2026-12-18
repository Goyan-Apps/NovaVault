package com.novavault.wallet.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * Esplora (Blockstream) DTOs. Numeric sums can exceed Long? No - satoshis fit
 * comfortably, but the API returns them as JSON numbers; keep Long.
 */
@Serializable
data class EsploraAddressStats(
    @SerialName("address") val address: String? = null,
    @SerialName("chain_stats") val chainStats: EsploraStats = EsploraStats(),
    @SerialName("mempool_stats") val mempoolStats: EsploraStats = EsploraStats(),
)

@Serializable
data class EsploraStats(
    @SerialName("funded_txo_sum") val fundedTxoSum: Long = 0,
    @SerialName("spent_txo_sum") val spentTxoSum: Long = 0,
    @SerialName("tx_count") val txCount: Int = 0,
)

/** Tip height returns a bare JSON number; decoded as a holder element. */
typealias EsploraTip = JsonElement

@Serializable
data class EsploraTx(
    @SerialName("txid") val txid: String,
    @SerialName("status") val status: EsploraTxStatus = EsploraTxStatus(),
    @SerialName("block_time") val blockTime: Long? = null,
    @SerialName("fee") val fee: Long? = null,
    @SerialName("vin") val vin: List<EsploraVin> = emptyList(),
    @SerialName("vout") val vout: List<EsploraVout> = emptyList(),
)

@Serializable
data class EsploraTxStatus(
    @SerialName("confirmed") val confirmed: Boolean = false,
    @SerialName("block_height") val blockHeight: Long? = null,
)

@Serializable
data class EsploraVin(
    @SerialName("is_coinbase") val isCoinbase: Boolean = false,
    @SerialName("prevout") val prevout: EsploraPrevout? = null,
)

@Serializable
data class EsploraPrevout(
    @SerialName("scriptpubkey_address") val address: String? = null,
    @SerialName("value") val value: Long = 0,
)

@Serializable
data class EsploraVout(
    @SerialName("scriptpubkey_address") val address: String? = null,
    @SerialName("value") val value: Long = 0,
)
