package com.novavault.wallet.feature.home

import com.novavault.wallet.core.common.model.BalanceSnapshot
import com.novavault.wallet.core.common.model.TxSummary
import com.novavault.wallet.core.database.data.WalletProfileUi
import com.novavault.wallet.core.database.model.DemoAssetDisplay
import java.math.BigDecimal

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

data class HomeUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val wallet: WalletProfileUi? = null,
    val network: NetworkUiState = NetworkUiState(),
    val verifiedBalances: List<BalanceSnapshot> = emptyList(),
    val verifiedTotalText: String? = null,
    val verifiedUsdReferenceText: String? = null,
    val demoAssets: List<DemoAssetDisplay> = emptyList(),
    val demoTotalUsdText: String? = null,
    val chart: ChartUiState = ChartUiState.Loading,
    val recentActivity: List<TxSummary> = emptyList(),
    val activityError: String? = null,
    val balancesError: String? = null,
    val hidden: Boolean = false,
    val isMainnet: Boolean = false,
    val isReadOnly: Boolean = false,
)
