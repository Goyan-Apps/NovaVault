package com.novavault.wallet.core.common.model

enum class AssetKind { NATIVE, TOKEN }

/**
 * An asset identity shared by verified balances, demo balances and market data.
 * [id] is stable and URL-safe: native assets use "<chain>-native", tokens use the
 * contract address.
 */
data class AssetRef(
    val chain: Chain,
    val id: String,
    val symbol: String,
    val name: String,
    val decimals: Int,
    val kind: AssetKind,
    val contractAddress: String?,
    val glyph: String,
) {
    companion object {
        fun native(chain: Chain): AssetRef = AssetRef(
            chain = chain,
            id = "${chain.id}-native",
            symbol = chain.nativeSymbol,
            name = chain.displayName,
            decimals = 6,
            kind = AssetKind.NATIVE,
            contractAddress = null,
            glyph = chain.nativeSymbol.take(2),
        )
    }
}
