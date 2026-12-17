package com.novavault.wallet.core.common.model

/** Result of a live probe against the configured endpoint (current block + latency). */
data class NetworkStatus(
    val chain: Chain,
    val endpoint: String,
    val isReachable: Boolean,
    val latestBlockHeight: Long?,
    val latencyMs: Long?,
    val checkedAtMs: Long,
)
