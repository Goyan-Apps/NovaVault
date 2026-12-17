package com.novavault.wallet.core.common.model

/**
 * Blockchains known to NovaVault.
 *
 * v1.0 ships a working adapter only for [TRON] testnets (Nile / Shasta). The remaining
 * chains are declared so the UI and repository layer can already render them as
 * "not available yet" instead of silently hiding multi-chain support.
 */
enum class Chain(
    val id: String,
    val displayName: String,
    val nativeSymbol: String,
    val addressPrefix: String,
    val supported: Boolean,
) {
    TRON("tron", "TRON", "TRX", "T", true),
    ETHEREUM("ethereum", "Ethereum", "ETH", "0x", false),
    BNB_SMART_CHAIN("bnb-smart-chain", "BNB Smart Chain", "BNB", "0x", false),
    POLYGON("polygon", "Polygon", "POL", "0x", false),
    SOLANA("solana", "Solana", "SOL", "", false);

    companion object {
        fun fromId(id: String): Chain? = entries.firstOrNull { it.id == id }
    }
}
