package com.novavault.wallet.core.database.model

import java.math.BigDecimal

/** Presentation-ready demo asset. Always rendered with SIMULATED labelling. */
data class DemoAssetDisplay(
    val id: Long,
    val profileId: Long,
    val symbol: String,
    val name: String,
    val amount: BigDecimal,
    val priceOverride: BigDecimal?,
    val glyph: String,
    val chainId: String,
    val contractAddress: String?,
)
