package com.novavault.wallet.core.database.model

/**
 * One row of the Balance Studio asset catalog. Real TRON Mainnet token identity
 * (contract, symbol, name, decimals) - quantities and prices entered against it
 * in Balance Studio are always simulated.
 */
data class CatalogToken(
    val contract: String,
    val symbol: String,
    val name: String,
    val decimals: Int,
    val logoUrl: String?,
    val verified: Boolean,
    val stablecoin: Boolean,
    val holdersCount: Long?,
    val source: Source,
) {
    /** Provenance of the catalog row itself. */
    enum class Source { SEED, TRONSCAN }

    val isNative: Boolean get() = contract == TRX_CONTRACT_ID

    companion object {
        /** Synthetic id of the native TRX asset inside the catalog. */
        const val TRX_CONTRACT_ID = "TRX-native"

        fun nativeTrx(): CatalogToken = CatalogToken(
            contract = TRX_CONTRACT_ID,
            symbol = "TRX",
            name = "TRON",
            decimals = 6,
            logoUrl = null,
            verified = true,
            stablecoin = false,
            holdersCount = null,
            source = Source.SEED,
        )
    }
}

/** Result of a catalog refresh against the live providers. */
data class CatalogRefreshResult(
    val added: Int,
    val keptFromCache: Int,
    val providerReached: Boolean,
    val refreshedAt: Long,
)
