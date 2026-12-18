package com.novavault.wallet.core.blockchain.tron

/**
 * Resolves TRC-20 token metadata (symbol/name/decimals) for a contract address.
 * Implementations back this with the verified token catalog so balances can be
 * displayed correctly even without recent transfer history to learn from.
 */
interface TokenMetadataProvider {
    suspend fun metadataForContract(contract: String): TokenMetadata?

    data class TokenMetadata(
        val contract: String,
        val symbol: String,
        val name: String,
        val decimals: Int,
        val logoUrl: String? = null,
    ) {
        val isValid: Boolean
            get() = contract.isNotBlank() && symbol.isNotBlank() && name.isNotBlank() &&
                decimals in 0..MAX_DECIMALS

        companion object {
            const val MAX_DECIMALS = 30
        }
    }
}
