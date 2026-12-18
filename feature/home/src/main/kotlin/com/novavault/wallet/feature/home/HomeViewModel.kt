package com.novavault.wallet.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novavault.wallet.core.blockchain.ChainRegistry
import com.novavault.wallet.core.common.di.DefaultDispatcher
import com.novavault.wallet.core.common.error.AppError
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.common.model.Chain
import com.novavault.wallet.core.common.model.DataSource
import com.novavault.wallet.core.common.settings.TronNetwork
import com.novavault.wallet.core.common.settings.UserPreferencesRepository
import com.novavault.wallet.core.common.settings.resolveNetwork
import com.novavault.wallet.core.common.util.Format
import com.novavault.wallet.core.common.util.MoneyMath
import com.novavault.wallet.core.database.data.DemoRepository
import com.novavault.wallet.core.database.data.WalletRepository
import com.novavault.wallet.core.network.repository.MarketsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

/**
 * Dashboard state. Verified blockchain data and simulated demo data are kept in
 * separate state fields and never merged; the UI labels each section explicitly.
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
    private var trxPriceRef: Double? = null
    private var activeNetwork: TronNetwork = TronNetwork.NILE

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        // keep wallet/demo/hidden state live from their own flows
        viewModelScope.launch(dispatcher) {
            combine(
                walletRepository.wallets(),
                preferences.preferences,
                demoRepository.activeProfileAssets(),
            ) { wallets, prefs, demo ->
                val wallet = wallets.firstOrNull { it.isActive } ?: wallets.firstOrNull()
                val network = prefs.resolveNetwork()
                activeNetwork = network
                Triple(wallet, prefs, demo to network)
            }
                .collect { (wallet, prefs, pair) ->
                    val (demo, network) = pair
                    applyDerived {
                        it.copy(
                            wallet = wallet,
                            hidden = prefs.hideBalances,
                            network = it.network.copy(endpointLabel = networkLabel(network)),
                            isMainnet = network.isMainnet,
                            isReadOnly = network.readOnly,
                            demoAssets = demo,
                            demoTotalUsdText = if (demo.isEmpty()) {
                                null
                            } else {
                                Format.usd(
                                    MoneyMath.portfolioTotal(demo.map { d -> d.amount to (d.priceOverride ?: BigDecimal.ZERO) }),
                                )
                            },
                        )
                    }
                }
        }
        listOf(networkState, verifiedState, balancesError, chartState, activityState, activityError, refreshing, initialLoading)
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
            patch(current).copy(
                loading = initialLoading.value,
                refreshing = refreshing.value,
                network = networkState.value.let { n ->
                    if (current.network.checking == n.checking && current.network.reachable == n.reachable &&
                        current.network.blockHeight == n.blockHeight && current.network.errorMessage == n.errorMessage
                    ) current.network else n
                },
                verifiedBalances = verifiedState.value,
                verifiedTotalText = native?.let { Format.amount(it.normalizedAmount) },
                verifiedUsdReferenceText = trxPriceRef?.let { price ->
                    native?.let { Format.usd(it.normalizedAmount.multiply(BigDecimal.valueOf(price))) }
                },
                chart = chartState.value,
                recentActivity = activityState.value.take(3),
                activityError = activityError.value,
                balancesError = balancesError.value,
            )
        }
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

    private suspend fun probeNetwork() {
        val adapter = chainRegistry.adapterFor(Chain.TRON) ?: run {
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
        val wallet = walletRepository.activeWallet() ?: run {
            verifiedState.value = emptyList()
            return
        }
        val address = wallet.accounts.firstOrNull()?.address ?: run {
            verifiedState.value = emptyList()
            return
        }
        val adapter = chainRegistry.adapterFor(Chain.TRON)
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
        val wallet = walletRepository.activeWallet() ?: run {
            activityState.value = emptyList()
            return
        }
        val address = wallet.accounts.firstOrNull()?.address ?: return
        val adapter = chainRegistry.adapterFor(Chain.TRON)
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
        when (val markets = marketsRepository.markets(forceRefresh = false)) {
            is DataResult.Success -> {
                trxPriceRef = markets.data.firstOrNull { it.symbol.equals("TRX", true) }?.priceUsd
            }
            else -> Unit
        }
    }
}
