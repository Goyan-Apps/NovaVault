package com.novavault.wallet.core.common.model

enum class TxDirection { IN, OUT, OTHER }

/** A presentation-ready transaction summary. Only confirmed on-chain data is included. */
data class TxSummary(
    val id: String,
    val chain: Chain,
    val assetSymbol: String,
    val amountText: String?,
    val direction: TxDirection,
    val counterparty: String?,
    val timestampMs: Long,
    val statusText: String,
    val kindText: String,
    val source: DataSource,
)
