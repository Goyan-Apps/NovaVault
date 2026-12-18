package com.novavault.wallet.core.common.model

/**
 * Blockchains known to NovaVault.
 *
 * `supported` means a real, live-verified adapter exists. [TRON] (mainnet +
 * Nile/Shasta testnets), [ETHEREUM], [BNB_SMART_CHAIN], [BITCOIN] and [SOLANA]
 * ship read-only mainnet adapters; remaining chains are declared so the UI can
 * render them honestly as "not available yet" instead of hiding them.
 */
enum class Chain(
    val id: String,
    val displayName: String,
    val nativeSymbol: String,
    val addressPrefix: String,
    val supported: Boolean,
) {
    TRON("tron", "TRON", "TRX", "T", true),
    ETHEREUM("ethereum", "Ethereum", "ETH", "0x", true),
    BNB_SMART_CHAIN("bnb-smart-chain", "BNB Smart Chain", "BNB", "0x", true),
    BITCOIN("bitcoin", "Bitcoin", "BTC", "1/3/bc1", true),
    SOLANA("solana", "Solana", "SOL", "", true),
    POLYGON("polygon", "Polygon", "POL", "0x", false);

    companion object {
        fun fromId(id: String): Chain? = entries.firstOrNull { it.id == id }
    }
}
