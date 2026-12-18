package com.novavault.wallet.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novavault.wallet.core.blockchain.ChainRegistry
import com.novavault.wallet.core.common.di.DefaultDispatcher
import com.novavault.wallet.core.common.error.AppError
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.common.model.Chain
import com.novavault.wallet.core.common.settings.NetworkCatalog
import com.novavault.wallet.core.common.settings.TronNetwork
import com.novavault.wallet.core.common.settings.UserPreferencesRepository
import com.novavault.wallet.core.common.settings.resolveActiveChain
import com.novavault.wallet.core.common.settings.resolveNetwork
import com.novavault.wallet.core.common.util.Format
import com.novavault.wallet.core.database.data.DemoRepository
import com.novavault.wallet.core.database.data.WalletRepository
import com.novavault.wallet.core.network.repository.MarketsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

/**
 * Dashboard state. Verified blockchain data and the user's Balance Studio
 * portfolio are combined only in the headline figure via [PortfolioAggregator];
 * their provenance stays separate internally and is explained in the UI.
 *
 * Multi-chain: the dashboard renders the ACTIVE chain (Settings > Networks).
 * TRON uses the wallet's own derived address; every other chain is strictly
 * watch-only and reads the PUBLIC address the user configured in network
 * settings. No key material is ever requested for those chains.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
    private val demoRepository: DemoRepository,
    private val chainRegistry: ChainRegistry,
    private val marketsRepository: MarketsRepository,
    private val preferences: UserPreferencesRepository,
    @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val networkState = MutableStateFlow(NetworkUiState(checking = true))
    private val verifiedState = MutableStateFlow<List<com.novavault.wallet.core.common.model.BalanceSnapshot>>(emptyList())
    private val balancesError = MutableStateFlow<String?>(null)
    private val chartState = MutableStateFlow<ChartUiState>(ChartUiState.Loading)
    private val activityState = MutableStateFlow<List<com.novavault.wallet.core.common.model.TxSummary>>(emptyList())
    private val activityError = MutableStateFlow<String?>(null)
    private val refreshing = MutableStateFlow(false)
    private val initialLoading = MutableStateFlow(true)
    private val demoState = MutableStateFlow<List<com.novavault.wallet.core.database.model.DemoAssetDisplay>>(emptyList())
    private val activeChainState = MutableStateFlow(Chain.TRON)
    private val watchAddressState = MutableStateFlow<String?>(null)
    private var trxPriceRef: Double? = null
    private var priceBySymbol: Map<String, Double> = emptyMap()
    private var appName: String? = null

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        // keep wallet/demo/chain/hidden state live from their own flows
        var lastChain: Chain? = null
        var lastWatch: String? = null
        viewModelScope.launch(dispatcher) {
            combine(
                walletRepository.wallets(),
                preferences.preferences,
                demoRepository.activeProfileAssets(),
            ) { wallets, prefs, demo ->
                val wallet = wallets.firstOrNull { it.isActive } ?: wallets.firstOrNull()
                val chain = prefs.resolveActiveChain()
                val tronNetwork = prefs.resolveNetwork()
                Triple(wallet to prefs, chain to tronNetwork, demo)
            }
                .collect { (walletPrefs, chainNet, demo) ->
                    val (wallet, prefs) = walletPrefs
                    val (chain, tronNetwork) = chainNet
                    // single source of truth: the Home list is a projection of the
                    // same Balance Studio repository Balance Studio edits
                    demoState.value = demo
                    appName = prefs.appName?.trim()?.takeIf { it.isNotEmpty() }
                    activeChainState.value = chain
                    watchAddressState.value = prefs.watchAddresses[chain.id]
                    val connected = NetworkCatalog.forChain(chain)
                    val isTron = chain == Chain.TRON
                    val label = when {
                        isTron -> networkLabel(tronNetwork)
                        connected != null -> connected.displayName
                        else -> chain.displayName
                    }
                    applyDerived {
                        it.copy(
                            wallet = wallet,
                            hidden = prefs.hideBalances,
                            network = it.network.copy(endpointLabel = label),
                            isMainnet = if (isTron) tronNetwork.isMainnet else connected?.isMainnet ?: true,
                            isReadOnly = if (isTron) tronNetwork.readOnly else connected?.readOnly ?: true,
                            activeChainLabel = label,
                            isTron = isTron,
                        )
                    }
                    // reload verified data when the active chain or its address changed
                    val watch = watchAddressState.value
                    if (chain != lastChain || watch != lastWatch) {
                        lastChain = chain
                        lastWatch = watch
                        refresh()
                    }
                }
        }
        listOf(networkState, verifiedState, balancesError, chartState, activityState, activityError, refreshing, initialLoading, demoState)
            .forEach { flow ->
                viewModelScope.launch(dispatcher) {
                    flow.collect { applyDerived { it } }
                }
            }
        viewModelScope.launch(dispatcher) { demoRepository.ensureDefaultProfile() }
        refresh()
    }

    private fun applyDerived(patch: (HomeUiState) -> HomeUiState) {
        _state.update { current ->
            val native = verifiedState.value.firstOrNull { it.asset.kind == com.novavault.wallet.core.common.model.AssetKind.NATIVE }
            val demo = demoState.value
            val visibleDemo = PortfolioAggregator.visibleDemoAssets(demo)
            // Combined headline = verified reference value + user's Balance Studio
            // portfolio. Unpriced entries contribute nothing - never an invented value.
            val aggregated = PortfolioAggregator.combine(verifiedState.value, demo, priceBySymbol)
            val hasAnything = verifiedState.value.isNotEmpty() || demo.isNotEmpty()
            val needsWatch = activeChainState.value != Chain.TRON && watchAddressState.value.isNullOrBlank()
            patch(current).copy(
                loading = initialLoading.value,
                refreshing = refreshing.value,
                network = networkState.value.let { n ->
                    if (current.network.checking == n.checking && current.network.reachable == n.reachable &&
                        current.network.blockHeight == n.blockHeight && current.network.errorMessage == n.errorMessage
                    ) current.network else n
                },
                verifiedTotalText = native?.let { Format.amount(it.normalizedAmount) },
                verifiedUsdReferenceText = trxPriceRef?.let { price ->
                    native?.let { Format.usd(it.normalizedAmount.multiply(BigDecimal.valueOf(price))) }
                },
                tokenRows = buildTokenRows(verifiedState.value, visibleDemo),
                hasDemoAssets = demo.isNotEmpty(),
                combinedUsdText = if (hasAnything) Format.usd(aggregated.combinedUsd) else null,
                simulatedUsdText = if (aggregated.hasSimulatedContribution) Format.usd(aggregated.simulatedUsd) else null,
                hasSimulatedContribution = aggregated.hasSimulatedContribution,
                chart = chartState.value,
                recentActivity = activityState.value.take(3),
                activityError = activityError.value,
                balancesError = balancesError.value,
                appName = appName,
                needsWatchAddress = needsWatch,
            )
        }
    }

    /**
     * Unified list projection: verified rows first, then the enabled Balance
     * Studio rows in the user's manual order. Every row keeps its own
     * provenance indicator; a missing reference price renders as unavailable
     * rather than an invented value.
     */
    private fun buildTokenRows(
        verified: List<com.novavault.wallet.core.common.model.BalanceSnapshot>,
        visibleDemo: List<com.novavault.wallet.core.database.model.DemoAssetDisplay>,
    ): List<HomeTokenRow> {
        val verifiedRows = verified.map { snap ->
            val price = priceBySymbol[snap.asset.symbol.uppercase()]
            HomeTokenRow(
                key = "verified:${snap.asset.id}",
                name = snap.asset.name,
                symbol = snap.asset.symbol,
                glyph = snap.asset.glyph,
                logoUrl = null,
                quantityText = if (snap.decimalsKnown) {
                    "${Format.amount(snap.normalizedAmount)} ${snap.asset.symbol}"
                } else {
                    snap.rawAmount
                },
                valueText = price?.let {
                    Format.usd(snap.normalizedAmount.multiply(BigDecimal.valueOf(it)))
                },
                indicator = if (price != null) TokenIndicator.VERIFIED else TokenIndicator.UNAVAILABLE,
                assetId = snap.asset.id,
            )
        }
        val demoRows = visibleDemo.map { demo ->
            HomeTokenRow(
                key = "demo:${demo.contractAddress ?: demo.symbol}:${demo.id}",
                name = demo.name,
                symbol = demo.symbol,
                glyph = demo.glyph,
                logoUrl = demo.logoUrl,
                quantityText = "${Format.amount(demo.amount)} ${demo.symbol}",
                valueText = demo.priceOverride?.let { Format.usd(demo.amount.multiply(it)) },
                // the origin of a simulated row never changes; only its value
                // can be unavailable (still shown, never invented)
                indicator = TokenIndicator.SIMULATED,
                assetId = null,
            )
        }
        return verifiedRows + demoRows
    }

    private fun networkLabel(network: TronNetwork): String = when {
        network.id == TronNetwork.CUSTOM_ID -> "Custom testnet"
        network.isMainnet -> "Mainnet (read-only)"
        else -> network.label
    }

    fun refresh() {
        viewModelScope.launch(dispatcher) {
            refreshing.value = true
            networkState.update { it.copy(checking = true) }
            try {
                coroutineScope {
                    val statusDeferred = async { probeNetwork() }
                    val balancesDeferred = async { loadBalances() }
                    val activityDeferred = async { loadActivity() }
                    val chartDeferred = async { loadChart() }
                    statusDeferred.await()
                    balancesDeferred.await()
                    activityDeferred.await()
                    chartDeferred.await()
                }
            } finally {
                refreshing.value = false
                initialLoading.value = false
            }
        }
    }

    /** Public address for the active chain: derived TRON account or watch address. */
    private suspend fun resolveAddress(): String? {
        val chain = activeChainState.value
        if (chain == Chain.TRON) {
            val wallet = walletRepository.activeWallet() ?: return null
            return wallet.accounts.firstOrNull()?.address
        }
        return watchAddressState.value?.takeIf { it.isNotBlank() }
    }

    private suspend fun probeNetwork() {
        val chain = activeChainState.value
        val adapter = chainRegistry.adapterFor(chain)
        if (adapter == null) {
            networkState.value = NetworkUiState(checking = false, reachable = false, errorMessage = "Adapter missing")
            return
        }
        when (val result = adapter.networkStatus()) {
            is DataResult.Success -> networkState.value = NetworkUiState(
                checking = false,
                reachable = result.data.isReachable,
                blockHeight = result.data.latestBlockHeight,
                latencyMs = result.data.latencyMs,
                endpointLabel = networkState.value.endpointLabel,
            )
            is DataResult.Failure -> networkState.value = NetworkUiState(
                checking = false,
                reachable = false,
                endpointLabel = networkState.value.endpointLabel,
                errorMessage = result.error.userMessage(),
            )
        }
    }

    private suspend fun loadBalances() {
        val chain = activeChainState.value
        val address = resolveAddress() ?: run {
            verifiedState.value = emptyList()
            balancesError.value = null
            return
        }
        val adapter = chainRegistry.adapterFor(chain)
        when (val result = adapter?.getBalances(address) ?: DataResult.Failure(AppError.NotAvailable)) {
            is DataResult.Success -> {
                verifiedState.value = result.data
                balancesError.value = null
            }
            is DataResult.Failure -> {
                if (verifiedState.value.isEmpty()) {
                    balancesError.value = result.error.userMessage()
                }
            }
        }
    }

    private suspend fun loadActivity() {
        val chain = activeChainState.value
        val address = resolveAddress() ?: run {
            activityState.value = emptyList()
            activityError.value = null
            return
        }
        val adapter = chainRegistry.adapterFor(chain)
        when (val result = adapter?.getTransactions(address, 20) ?: DataResult.Failure(AppError.NotAvailable)) {
            is DataResult.Success -> {
                activityState.value = result.data
                activityError.value = null
            }
            is DataResult.Failure -> {
                if (activityState.value.isEmpty()) {
                    activityError.value = result.error.userMessage()
                }
            }
        }
    }

    private suspend fun loadChart() {
        // the reference chart is a TRX feature; other chains get no invented chart
        if (activeChainState.value != Chain.TRON) {
            chartState.value = ChartUiState.Unavailable("No reference chart for this network.")
            loadPriceMap()
            return
        }
        when (val result = marketsRepository.marketChart("tron", days = 7)) {
            is DataResult.Success -> {
                val points = result.data.map { it.toFloat() }
                chartState.value = if (points.size >= 2) {
                    ChartUiState.Data(
                        points = points,
                        label = "TRX reference price (USD), 7 days - CoinGecko market data. Testnet TRX has no real value.",
                    )
                } else {
                    ChartUiState.Unavailable("No chart data available right now.")
                }
            }
            is DataResult.Failure -> chartState.value = ChartUiState.Unavailable(result.error.userMessage())
        }
        // TRX reference price is independent of the chart succeeding
        loadPriceMap()
    }

    private suspend fun loadPriceMap() {
        when (val markets = marketsRepository.markets(forceRefresh = false)) {
            is DataResult.Success -> {
                trxPriceRef = markets.data.firstOrNull { it.symbol.equals("TRX", true) }?.priceUsd
                // reference prices for verified rows across chains; symbols
                // without a market price simply have no USD reference
                priceBySymbol = markets.data
                    .mapNotNull { m -> m.priceUsd?.let { m.symbol.uppercase() to it } }
                    .toMap()
            }
            else -> Unit
        }
    }
}
