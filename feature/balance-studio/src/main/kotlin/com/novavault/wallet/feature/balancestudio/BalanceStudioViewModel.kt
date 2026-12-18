package com.novavault.wallet.feature.balancestudio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novavault.wallet.core.common.di.IoDispatcher
import com.novavault.wallet.core.common.util.Format
import com.novavault.wallet.core.database.data.CatalogReferencePrices
import com.novavault.wallet.core.database.data.DemoRepository
import com.novavault.wallet.core.database.data.TokenCatalogRepository
import com.novavault.wallet.core.database.model.CatalogRefreshResult
import com.novavault.wallet.core.database.model.CatalogToken
import com.novavault.wallet.core.database.model.DemoAssetDisplay
import com.novavault.wallet.feature.balancestudio.logic.BalanceCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import javax.inject.Inject

/**
 * One row of the staged (not yet applied) demo portfolio. Identified by a
 * stable [tokenId] (contract address for real tokens) so duplicate symbols can
 * never collide.
 */
data class StagedAsset(
    val dbId: Long,
    val tokenId: String,
    val symbol: String,
    val name: String,
    val glyph: String,
    val decimals: Int,
    val isRealToken: Boolean,
    val amountText: String,
    val priceText: String,
    val priceIsReference: Boolean,
    val logoUrl: String?,
    /** Independent Home-list visibility; persisted immediately for saved rows. */
    val enabled: Boolean = true,
    /** Manual order used when (re)applying the portfolio. */
    val sortOrder: Int = 0,
) {
    val amount: BigDecimal? get() = BalanceCalculator.parseAmount(amountText)
    val price: BigDecimal? get() = BalanceCalculator.parseAmount(priceText)
}

/** Catalog picker state (real TRON mainnet token identities). */
data class CatalogUiState(
    val loading: Boolean = false,
    val entries: List<CatalogToken> = emptyList(),
    val query: String = "",
    val stablecoinsOnly: Boolean = false,
    val refreshing: Boolean = false,
    val canLoadMore: Boolean = false,
    val error: String? = null,
    val lastRefreshAtMs: Long? = null,
)

data class BalanceStudioUiState(
    val loading: Boolean = true,
    val profiles: List<ProfileChip> = emptyList(),
    val activeProfileId: Long? = null,
    val staged: List<StagedAsset> = emptyList(),
    val stagedTotalText: String? = null,
    val persistedTotalText: String? = null,
    val dirty: Boolean = false,
    val amountError: Boolean = false,
    val applying: Boolean = false,
    val catalog: CatalogUiState = CatalogUiState(),
) {
    data class ProfileChip(val id: Long, val name: String, val isActive: Boolean)
}

/**
 * Balance Studio. Every value edited here is SIMULATED. The asset catalog
 * contains real TRON Mainnet token identities, but quantities and prices are
 * demo data: they are always labelled Demo and never touch verified balances.
 */
@HiltViewModel
class BalanceStudioViewModel @Inject constructor(
    private val demoRepository: DemoRepository,
    private val catalogRepository: TokenCatalogRepository,
    private val referencePrices: CatalogReferencePrices,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _state = MutableStateFlow(BalanceStudioUiState())
    val state: StateFlow<BalanceStudioUiState> = _state.asStateFlow()

    private val pageSize = 30
    private var catalogJob: Job? = null

    init {
        viewModelScope.launch(ioDispatcher) {
            demoRepository.ensureDefaultProfile()
            referencePrices.refresh() // best effort; offline keeps the empty cache
            reload()
            catalogRepository.ensureSeeded()
            loadCatalogPage(reset = true)
        }
    }

    fun reload() {
        viewModelScope.launch(ioDispatcher) {
            val activeId = demoRepository.activeProfileId()
            val profileList = demoRepository.profiles().first()
            val assets = if (activeId != null) demoRepository.assetsForOnce(activeId) else emptyList()
            val staged = assets.map {
                StagedAsset(
                    dbId = it.id,
                    tokenId = it.contractAddress ?: "legacy:${it.symbol}",
                    symbol = it.symbol,
                    name = it.name,
                    glyph = it.glyph,
                    decimals = it.decimals,
                    isRealToken = it.isRealToken,
                    amountText = it.amount.stripTrailingZeros().toPlainString(),
                    priceText = it.priceOverride?.stripTrailingZeros()?.toPlainString() ?: "",
                    priceIsReference = it.priceIsReference,
                    logoUrl = it.logoUrl,
                    enabled = it.enabled,
                    sortOrder = it.sortOrder,
                )
            }
            val persistedTotal = BalanceCalculator.total(assets.map { it.amount to it.priceOverride })
            _state.update {
                it.copy(
                    loading = false,
                    profiles = profileList.map { p -> BalanceStudioUiState.ProfileChip(p.id, p.name, p.id == activeId) },
                    activeProfileId = activeId,
                    staged = staged,
                    stagedTotalText = formatTotal(staged),
                    persistedTotalText = Format.usd(persistedTotal),
                    dirty = false,
                    amountError = false,
                )
            }
        }
    }

    private fun formatTotal(staged: List<StagedAsset>): String =
        Format.usd(BalanceCalculator.total(staged.map { it.amount to it.price }))

    // ------------------------------------------------------------------
    // Staged portfolio edits
    // ------------------------------------------------------------------

    fun updateAmount(tokenId: String, text: String) {
        _state.update { current ->
            val patched = current.staged.map { a -> if (a.tokenId == tokenId) a.copy(amountText = text) else a }
            current.copy(
                staged = patched,
                stagedTotalText = formatTotal(patched),
                dirty = true,
                amountError = false,
            )
        }
    }

    fun updatePrice(tokenId: String, text: String) {
        _state.update { current ->
            val patched = current.staged.map { a ->
                if (a.tokenId == tokenId) {
                    a.copy(priceText = text, priceIsReference = false)
                } else {
                    a
                }
            }
            current.copy(
                staged = patched,
                stagedTotalText = formatTotal(patched),
                dirty = true,
            )
        }
    }

    /** Adds a REAL catalog token to the staged demo portfolio (quantity simulated). */
    fun addCatalogToken(token: CatalogToken) {
        _state.update { current ->
            if (current.staged.any { it.tokenId == token.contract }) {
                current
            } else {
                val referencePrice = referencePrices.priceFor(token.symbol)?.let {
                    runCatching { BigDecimal.valueOf(it) }.getOrNull()
                }
                val newAsset = StagedAsset(
                    dbId = 0,
                    tokenId = token.contract,
                    symbol = token.symbol,
                    name = if (token.isNative) token.name else "${token.name} (TRC-20)",
                    glyph = token.symbol.take(2),
                    decimals = token.decimals,
                    isRealToken = true,
                    amountText = "0",
                    priceText = referencePrice?.stripTrailingZeros()?.toPlainString() ?: "",
                    priceIsReference = referencePrice != null,
                    logoUrl = token.logoUrl,
                )
                current.copy(
                    staged = current.staged + newAsset,
                    dirty = true,
                    stagedTotalText = formatTotal(current.staged + newAsset),
                )
            }
        }
    }

    fun removeAsset(tokenId: String) {
        _state.update { current ->
            val patched = current.staged.filterNot { a -> a.tokenId == tokenId }
            current.copy(
                staged = patched,
                stagedTotalText = formatTotal(patched),
                dirty = true,
            )
        }
    }

    fun apply() {
        val current = _state.value
        val profileId = current.activeProfileId ?: return
        val invalid = current.staged.any { !BalanceCalculator.isValidAmount(it.amountText) }
        if (invalid) {
            _state.update { it.copy(amountError = true) }
            return
        }
        viewModelScope.launch(ioDispatcher) {
            _state.update { it.copy(applying = true) }
            val displays = current.staged.map {
                DemoAssetDisplay(
                    id = it.dbId,
                    profileId = profileId,
                    symbol = it.symbol,
                    name = it.name,
                    amount = it.amount ?: BigDecimal.ZERO,
                    priceOverride = it.price,
                    glyph = it.glyph,
                    chainId = if (it.isRealToken) "tron-mainnet" else "demo",
                    contractAddress = if (it.isRealToken) it.tokenId else null,
                    decimals = it.decimals,
                    priceIsReference = it.priceIsReference,
                    logoUrl = it.logoUrl,
                    enabled = it.enabled,
                    sortOrder = it.sortOrder,
                )
            }
            demoRepository.replaceAssets(profileId, displays)
            withContext(ioDispatcher) { reload() }
        }
    }

    fun resetProfile() {
        val profileId = _state.value.activeProfileId ?: return
        viewModelScope.launch(ioDispatcher) {
            demoRepository.resetProfile(profileId)
            reload()
        }
    }

    fun discard() {
        reload()
    }

    /**
     * Toggles one asset's Home visibility. Saved rows persist immediately so
     * the Home dashboard updates without an Apply; rows only staged so far
     * keep the flag in memory until Apply. Independent per asset - toggling
     * one never touches another.
     */
    fun setAssetEnabled(tokenId: String, enabled: Boolean) {
        val row = _state.value.staged.firstOrNull { it.tokenId == tokenId } ?: return
        _state.update { current ->
            current.copy(staged = current.staged.map { if (it.tokenId == tokenId) it.copy(enabled = enabled) else it })
        }
        if (row.dbId != 0L) {
            viewModelScope.launch(ioDispatcher) {
                demoRepository.setAssetEnabled(row.dbId, enabled)
            }
        } else {
            _state.update { it.copy(dirty = true) }
        }
    }

    /**
     * Moves one asset within the manual order. The new relative order of the
     * already-saved rows persists immediately; the whole order is normalized
     * again on Apply.
     */
    fun moveAsset(tokenId: String, up: Boolean) {
        val current = _state.value
        val index = current.staged.indexOfFirst { it.tokenId == tokenId }
        if (index == -1) return
        val target = if (up) index - 1 else index + 1
        if (target !in current.staged.indices) return
        val reordered = current.staged.toMutableList().apply {
            add(target, removeAt(index))
        }
        _state.update { it.copy(staged = reordered, dirty = true) }
        val persistedIds = reordered.filter { it.dbId != 0L }.map { it.dbId }
        if (persistedIds.isNotEmpty()) {
            viewModelScope.launch(ioDispatcher) {
                demoRepository.reorderAssets(persistedIds)
            }
        }
    }

    // ------------------------------------------------------------------
    // Profile management (create / switch / rename / delete-with-confirm)
    // ------------------------------------------------------------------

    fun createProfile(name: String) {
        viewModelScope.launch(ioDispatcher) {
            demoRepository.createProfile(name)
            reload()
        }
    }

    fun switchProfile(profileId: Long) {
        viewModelScope.launch(ioDispatcher) {
            demoRepository.setActiveProfile(profileId)
            reload()
        }
    }

    fun renameProfile(profileId: Long, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch(ioDispatcher) {
            demoRepository.renameProfile(profileId, name.trim())
            reload()
        }
    }

    fun deleteProfile(profileId: Long) {
        viewModelScope.launch(ioDispatcher) {
            demoRepository.deleteProfile(profileId)
            // ensure at least one profile remains for the studio to edit
            demoRepository.ensureDefaultProfile()
            reload()
        }
    }

    // ------------------------------------------------------------------
    // Catalog picker (real TRON token directory)
    // ------------------------------------------------------------------

    fun catalogSetQuery(query: String) {
        _state.update { it.copy(catalog = it.catalog.copy(query = query)) }
        loadCatalogPage(reset = true)
    }

    fun catalogSetStablecoinsOnly(enabled: Boolean) {
        _state.update { it.copy(catalog = it.catalog.copy(stablecoinsOnly = enabled)) }
        loadCatalogPage(reset = true)
    }

    fun loadCatalogPage(reset: Boolean) {
        catalogJob?.cancel()
        catalogJob = viewModelScope.launch(ioDispatcher) {
            val current = _state.value.catalog
            val offset = if (reset) 0 else current.entries.size
            _state.update { it.copy(catalog = it.catalog.copy(loading = true, error = null)) }
            val category =
                if (current.stablecoinsOnly) TokenCatalogRepository.Category.Stablecoins
                else TokenCatalogRepository.Category.All
            val rows = catalogRepository.page(category, current.query, pageSize, offset)
            _state.update {
                it.copy(
                    catalog = it.catalog.copy(
                        loading = false,
                        entries = if (reset) rows else it.catalog.entries + rows,
                        canLoadMore = rows.size >= pageSize,
                    ),
                )
            }
        }
    }

    /** Pulls fresh pages from the Tronscan directory; cache survives failures. */
    fun refreshCatalog() {
        _state.update { it.copy(catalog = it.catalog.copy(refreshing = true, error = null)) }
        viewModelScope.launch(ioDispatcher) {
            val result = catalogRepository.refresh()
            val lastRefresh = catalogRepository.lastRefreshAt()
            _state.update {
                it.copy(
                    catalog = it.catalog.copy(
                        refreshing = false,
                        lastRefreshAtMs = lastRefresh,
                        error = if (!result.providerReached) "Catalog provider unavailable - showing cached tokens." else null,
                    ),
                )
            }
            loadCatalogPage(reset = true)
        }
    }
}
