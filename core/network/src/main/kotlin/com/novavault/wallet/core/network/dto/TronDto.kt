package com.novavault.wallet.core.network.dto

import kotlinx.serialization.Serializable

/**
 * TronGrid-compatible API DTOs. Field names and shapes mirror the live Nile
 * testnet responses captured during development (see tests for fixtures).
 */
@Serializable
data class TronAccountEnvelope(
    val data: List<TronAccount> = emptyList(),
    val success: Boolean = false,
    val error: String? = null,
)

@Serializable
data class TronAccount(
    val address: String? = null,
    val balance: Long = 0,
    val create_time: Long = 0,
    val trc20: List<Map<String, String>> = emptyList(),
)

@Serializable
data class Trc20TransferEnvelope(
    val data: List<Trc20Transfer> = emptyList(),
    val success: Boolean = false,
    val error: String? = null,
)

@Serializable
data class Trc20Transfer(
    val transaction_id: String = "",
    val token_info: Trc20TokenInfo = Trc20TokenInfo(),
    val block_timestamp: Long = 0,
    val from: String = "",
    val to: String = "",
    val type: String = "Transfer",
    val value: String = "0",
)

@Serializable
data class Trc20TokenInfo(
    val symbol: String = "",
    val name: String = "",
    val decimals: Int = 0,
    val address: String = "",
)

@Serializable
data class TronTxEnvelope(
    val data: List<TronTx> = emptyList(),
    val success: Boolean = false,
    val error: String? = null,
)

@Serializable
data class TronTx(
    val txID: String = "",
    val blockNumber: Long = 0,
    val block_timestamp: Long = 0,
    val ret: List<TronTxRet> = emptyList(),
    val raw_data: TronRawData = TronRawData(),
)

@Serializable
data class TronTxRet(val contractRet: String = "", val fee: Long = 0)

@Serializable
data class TronRawData(
    val contract: List<TronContractEntry> = emptyList(),
    val timestamp: Long = 0,
)

@Serializable
data class TronContractEntry(
    val type: String = "",
    val parameter: TronContractParameter = TronContractParameter(),
)

@Serializable
data class TronContractParameter(
    val type_url: String? = null,
    val value: TronContractValue = TronContractValue(),
)

@Serializable
data class TronContractValue(
    val amount: Long = 0,
    val owner_address: String? = null,
    val to_address: String? = null,
)

@Serializable
data class NowBlock(
    val blockID: String? = null,
    val block_header: NowBlockHeader? = null,
)

@Serializable
data class NowBlockHeader(val raw_data: NowBlockRaw? = null)

@Serializable
data class NowBlockRaw(
    val number: Long = 0,
    val timestamp: Long = 0,
)

@Serializable
data class TronNodeInfo(
    val blockHeight: Long = 0,
    val config: TronNodeConfig? = null,
)

@Serializable
data class TronNodeConfig(val nodeName: String? = null)
