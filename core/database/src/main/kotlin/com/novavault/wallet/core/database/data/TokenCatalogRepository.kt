package com.novavault.wallet.core.database.data

import com.novavault.wallet.core.blockchain.tron.TokenMetadataProvider
import com.novavault.wallet.core.common.di.IoDispatcher
import com.novavault.wallet.core.database.dao.TokenCatalogDao
import com.novavault.wallet.core.database.entity.TokenCatalogEntity
import com.novavault.wallet.core.database.model.CatalogRefreshResult
import com.novavault.wallet.core.database.model.CatalogToken
import com.novavault.wallet.core.database.model.TronSeedCatalog
import com.novavault.wallet.core.network.api.TronTokenCatalogApi
import com.novavault.wallet.core.security.crypto.Base58Check
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * TRON Mainnet token directory backing the Balance Studio asset picker.
 *
 * Data sources (both HTTPS, read-only):
 *  - [TronSeedCatalog]: ~40 top tokens verified against live provider data at
 *    build time. Always available offline and flagged VERIFIED.
 *  - Tronscan TRC-20 directory: paged dynamic discovery, filtered aggressively
 *    for spam; rows stay flagged UNVERIFIED unless they match the seed.
 *
 * The catalog contains REAL token identities only. It does NOT claim complete
 * coverage of all TRON tokens; the picker labels cached dynamic rows honestly.
 */
@Singleton
class TokenCatalogRepository @Inject constructor(
    private val catalogApi: TronTokenCatalogApi,
    private val dao: TokenCatalogDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : TokenMetadataProvider {

    private val seedMutex = Mutex()
    private var seeded = false

    /** Inserts the verified seed catalog once per install. */
    suspend fun ensureSeeded() = withContext(ioDispatcher) {
        seedMutex.withLock {
            if (seeded) return@withLock
            if (dao.seedEntries().isEmpty()) {
                dao.insertAll(TronSeedCatalog.entries.map { it.toEntity() })
            }
            seeded = true
        }
    }

    /**
     * Dynamic discovery from the Tronscan directory. Fetches [maxPages] pages of
     * 50 tokens, validates every row, drops spam and inserts what survives.
     * Seed rows always win on conflict.
     */
    suspend fun refresh(maxPages: Int = 6): CatalogRefreshResult = withContext(ioDispatcher) {
        ensureSeeded()
        var added = 0
        var providerReached = false
        val now = System.currentTimeMillis()
        for (page in 0 until maxPages) {
            val listDto = try {
                catalogApi.tokens(limit = PAGE_SIZE, start = page * PAGE_SIZE)
            } catch (_: Throwable) {
                break // provider unavailable - keep the cache, no data invented
            }
            providerReached = true
            val candidates = listDto.trc20_tokens.mapNotNull { dto ->
                val validation = validateDynamicToken(dto)
                if (validation == null) {
                    null
                } else {
                    TokenCatalogEntity(
                        contract = validation.contract,
                        symbol = validation.symbol,
                        name = validation.name,
                        decimals = validation.decimals,
                        logoUrl = dto.icon_url?.takeIf { it.startsWith("https://") },
                        verified = false, // dynamic rows are never auto-promoted to verified
                        stablecoin = looksLikeStablecoin(validation.symbol),
                        holdersCount = dto.holders_count,
                        updatedAt = now,
                        source = CatalogToken.Source.TRONSCAN.name,
                    )
                }
            }
            if (candidates.isNotEmpty()) {
                val before = dao.count()
                dao.insertAll(candidates)
                added += dao.count() - before
            }
            if (listDto.trc20_tokens.size < PAGE_SIZE) break
        }
        CatalogRefreshResult(
            added = added,
            keptFromCache = dao.count(),
            providerReached = providerReached,
            refreshedAt = now,
        )
    }

    sealed interface Category {
        data object All : Category
        data object Stablecoins : Category
    }

    /** Paged catalog query. [query] blank = browse. */
    suspend fun page(category: Category, query: String, limit: Int, offset: Int): List<CatalogToken> =
        withContext(ioDispatcher) {
            ensureSeeded()
            val q = query.trim()
            val entities = when (category) {
                Category.Stablecoins ->
                    if (q.isEmpty()) dao.stablecoins(limit, offset)
                    else dao.search(q, limit, offset).filter { it.stablecoin }
                Category.All ->
                    if (q.isEmpty()) dao.page(limit, offset) else dao.search(q, limit, offset)
            }
            val rows = entities.map { it.toModel() }
            val nativeIncluded = when {
                offset != 0 -> false
                q.isEmpty() -> category == Category.All
                else -> category == Category.All &&
                    ("TRX".contains(q, ignoreCase = true) || "TRON".contains(q, ignoreCase = true))
            }
            if (nativeIncluded) listOf(CatalogToken.nativeTrx()) + rows else rows
        }

    suspend fun byContract(contract: String): CatalogToken? = withContext(ioDispatcher) {
        ensureSeeded()
        if (contract == CatalogToken.TRX_CONTRACT_ID) return@withContext CatalogToken.nativeTrx()
        dao.byContract(contract)?.toModel()
    }

    /** Latest dynamic refresh timestamp for honest "updated X ago" labels. */
    suspend fun lastRefreshAt(): Long? = withContext(ioDispatcher) { dao.lastDynamicRefresh().first() }

    // ---------------------------------------------------------------------
    // TokenMetadataProvider - feeds the chain adapter so on-chain balances of
    // catalog tokens display correctly without transfer history.
    // ---------------------------------------------------------------------

    override suspend fun metadataForContract(contract: String): TokenMetadataProvider.TokenMetadata? =
        byContract(contract)?.let {
            if (it.isNative) {
                null
            } else {
                TokenMetadataProvider.TokenMetadata(
                    contract = it.contract,
                    symbol = it.symbol,
                    name = it.name,
                    decimals = it.decimals,
                    logoUrl = it.logoUrl,
                )
            }
        }

    // ---------------------------------------------------------------------
    // Validation / spam filtering
    // ---------------------------------------------------------------------

    data class ValidatedToken(val contract: String, val symbol: String, val name: String, val decimals: Int)

    /** Structural + content validation. Returns null when the row must be dropped. */
    internal fun validateDynamicToken(dto: com.novavault.wallet.core.network.dto.TronscanTokenDto): ValidatedToken? {
        val contract = dto.contract_address.trim()
        if (!isValidTronContract(contract)) return null
        val decimals = dto.decimals
        if (decimals !in 0..MAX_DECIMALS) return null
        val symbol = dto.symbol.trim()
        if (symbol.isEmpty() || symbol.length > MAX_SYMBOL_LENGTH) return null
        if (!symbol.all { it.isLetterOrDigit() || it == '.' || it == '-' }) return null
        val name = dto.name.trim()
        if (name.isEmpty() || name.length > MAX_NAME_LENGTH) return null
        if (name.any { it.code < 0x20 || it.code == 0xFFFD }) return null
        val holders = dto.holders_count ?: return null // unknown popularity -> drop
        if (holders < MIN_HOLDERS) return null
        return ValidatedToken(contract, symbol, name, decimals)
    }

    internal fun isValidTronContract(address: String): Boolean {
        if (address.length !in 26..36) return false
        val payload = Base58Check.decodeOrNull(address) ?: return false
        return payload.size == 21 && (payload[0].toInt() and 0xFF) == 0x41
    }

    /**
     * Conservative stablecoin heuristic: symbol is an explicit USD-anchored
     * marker. Prices are NEVER assumed to be exactly $1; the picker shows a
     * live reference price or lets the user enter a demo price.
     */
    internal fun looksLikeStablecoin(symbol: String): Boolean = symbol.uppercase() in STABLECOIN_SYMBOLS

    private fun TokenCatalogEntity.toModel() = CatalogToken(
        contract = contract,
        symbol = symbol,
        name = name,
        decimals = decimals,
        logoUrl = logoUrl,
        verified = verified,
        stablecoin = stablecoin,
        holdersCount = holdersCount,
        source = if (source == CatalogToken.Source.SEED.name) CatalogToken.Source.SEED else CatalogToken.Source.TRONSCAN,
    )

    companion object {
        const val PAGE_SIZE = 50
        const val MAX_DECIMALS = 30
        const val MAX_SYMBOL_LENGTH = 11
        const val MAX_NAME_LENGTH = 64
        const val MIN_HOLDERS = 1_000L

        /** Explicit USD-anchored symbols recognised as stablecoins. */
        val STABLECOIN_SYMBOLS = setOf(
            "USDT", "USDC", "USDD", "TUSD", "USDJ", "USDX", "USD1", "USDU", "USDB", "USDST",
        )
    }
}
