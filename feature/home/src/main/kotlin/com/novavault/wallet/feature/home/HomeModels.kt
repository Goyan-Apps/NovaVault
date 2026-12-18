package com.novavault.wallet.feature.home

import com.novavault.wallet.core.common.model.TxSummary
import com.novavault.wallet.core.database.data.WalletProfileUi

data class NetworkUiState(
    val checking: Boolean = false,
    val reachable: Boolean? = null,
    val blockHeight: Long? = null,
    val latencyMs: Long? = null,
    val endpointLabel: String = "Nile Testnet",
    val errorMessage: String? = null,
)

sealed interface ChartUiState {
    data object Loading : ChartUiState
    data class Data(val points: List<Float>, val label: String) : ChartUiState
    data class Unavailable(val message: String) : ChartUiState
}

/** Provenance of a token row, rendered as a small colored status dot + text. */
enum class TokenIndicator(val isSimulated: Boolean) {
    /** Verified data from a supported blockchain source (green dot). */
    VERIFIED(false),

    /** User-configured Balance Studio value (orange dot). */
    SIMULATED(true),

    /** Value/data unavailable right now (red dot) - never invented. */
    UNAVAILABLE(false),
}

/** One row of the unified Home token list (verified + Balance Studio). */
data class HomeTokenRow(
    /** Stable LazyColumn key; unique across both sources. */
    val key: String,
    val name: String,
    val symbol: String,
    val glyph: String,
    val logoUrl: String?,
    /** User-configured quantity, e.g. "3.3302057 TRX". */
    val quantityText: String,
    /** Estimated value; null when no price reference exists (never invented). */
    val valueText: String?,
    val indicator: TokenIndicator,
    /** Asset detail route id - null for simulated rows (they open Balance Studio). */
    val assetId: String?,
)

data class HomeUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val wallet: WalletProfileUi? = null,
    val network: NetworkUiState = NetworkUiState(),
    /** Unified token list: verified rows first, then enabled Balance Studio rows. */
    val tokenRows: List<HomeTokenRow> = emptyList(),
    /** True when any Balance Studio asset exists (hidden ones included). */
    val hasDemoAssets: Boolean = false,
    val verifiedTotalText: String? = null,
    val verifiedUsdReferenceText: String? = null,
    /**
     * Combined Home headline = verified reference value + Balance Studio value.
     * Null while nothing has been measured yet.
     */
    val combinedUsdText: String? = null,
    /** Simulated portion of [combinedUsdText], for the accessible breakdown line. */
    val simulatedUsdText: String? = null,
    /** True when Balance Studio assets contribute to the combined total (orange dot). */
    val hasSimulatedContribution: Boolean = false,
    val chart: ChartUiState = ChartUiState.Loading,
    val recentActivity: List<TxSummary> = emptyList(),
    val activityError: String? = null,
    val balancesError: String? = null,
    val hidden: Boolean = false,
    val isMainnet: Boolean = false,
    val isReadOnly: Boolean = false,
    /** User-configured branding name shown in the header (Settings > App name). */
    val appName: String? = null,
    /** Display name of the active chain (e.g. "Ethereum"). */
    val activeChainLabel: String = "TRON",
    /** True when the active chain needs a watch-only address before it can show data. */
    val needsWatchAddress: Boolean = false,
    /** True when the dashboard is showing TRON (the only chain with its own wallet). */
    val isTron: Boolean = true,
)
