package com.novavault.wallet.core.common.model

import java.math.BigDecimal

/**
 * One balance row. [normalizedAmount] is only meaningful when [decimalsKnown] is true;
 * tokens whose metadata has not been observed yet keep their raw on-chain amount so the
 * app never invents a decimal placement.
 */
data class BalanceSnapshot(
    val asset: AssetRef,
    val rawAmount: String,
    val normalizedAmount: BigDecimal,
    val decimalsKnown: Boolean,
    val source: DataSource,
    val fetchedAtMs: Long,
)
