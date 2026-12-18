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
    val decimals: Int = 6,
    val priceIsReference: Boolean = false,
    val logoUrl: String? = null,
    /** Independent Home-list visibility controlled by the user in Balance Studio. */
    val enabled: Boolean = true,
    /** Manual ordering; smaller values sort first. */
    val sortOrder: Int = 0,
) {
    /** True when the token identity comes from the real TRON catalog. */
    val isRealToken: Boolean get() = !contractAddress.isNullOrBlank()
}
