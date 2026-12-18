package com.novavault.wallet.feature.assets.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novavault.wallet.core.blockchain.ChainRegistry
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.common.model.AssetKind
import com.novavault.wallet.core.common.model.BalanceSnapshot
import com.novavault.wallet.core.common.model.Chain
import com.novavault.wallet.core.common.model.DataSource
import com.novavault.wallet.core.common.settings.UserPreferencesRepository
import com.novavault.wallet.core.common.settings.resolveNetwork
import com.novavault.wallet.core.database.data.WalletRepository
import com.novavault.wallet.core.database.data.DemoRepository
import com.novavault.wallet.core.database.model.DemoAssetDisplay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AssetRowUi(
    val assetId: String,
    val symbol: String,
    val name: String,
    val glyph: String,
    val amountText: String,
    val subText: String,
    val source: DataSource,
    val isDemo: Boolean,
    val logoUrl: String? = null,
)

data class AssetsUiState(
    val loading: Boolean = true,
    val rows: List<AssetRowUi> = emptyList(),
    val query: String = "",
    val error: String? = null,
    val networkLabel: String = "",
)

/** Shared asset directory used by the Assets tab and asset search. */
@HiltViewModel
class AssetsViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
    private val demoRepository: DemoRepository,
    private val chainRegistry: ChainRegistry,
    private val preferences: UserPreferencesRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val verified = MutableStateFlow<List<BalanceSnapshot>>(emptyList())
    private val demo = MutableStateFlow<List<DemoAssetDisplay>>(emptyList())
    private val loading = MutableStateFlow(true)
    private val error = MutableStateFlow<String?>(null)
    private val networkLabel = MutableStateFlow("Nile Testnet")

    private fun isDemo(assetId: String): Boolean = demo.value.any { it.symbol.uppercase() == assetId }

    val state: StateFlow<AssetsUiState> = combine(
        combine(query, verified, demo, loading, error) { q, v, d, l, e ->
            val demoRows = d.map {
                AssetRowUi(
                    assetId = it.contractAddress ?: it.symbol.uppercase(),
                    symbol = it.symbol,
                    name = it.name,
                    glyph = it.glyph,
                    amountText = com.novavault.wallet.core.common.util.Format.amount(it.amount),
                    subText = if (it.isRealToken) {
                        "Real TRON token - demo quantity"
                    } else {
                        "Simulated in Balance Studio"
                    },
                    source = DataSource.SIMULATED,
                    isDemo = true,
                    logoUrl = it.logoUrl,
                )
            }
            val verifiedRows = v.map { b ->
                AssetRowUi(
                    assetId = b.asset.id,
                    symbol = b.asset.symbol,
                    name = b.asset.name,
                    glyph = b.asset.glyph,
                    amountText = if (b.decimalsKnown) com.novavault.wallet.core.common.util.Format.amount(b.normalizedAmount) else b.rawAmount,
                    subText = if (b.asset.kind == AssetKind.NATIVE) {
                        "Native asset"
                    } else {
                        "Contract " + com.novavault.wallet.core.common.util.Format.shortAddress(b.asset.contractAddress ?: "", 4, 6)
                    },
                    source = DataSource.VERIFIED,
                    isDemo = false,
                )
            }
            val filtered = (verifiedRows + demoRows).filter {
                q.isBlank() || it.symbol.contains(q, true) || it.name.contains(q, true)
            }
            AssetsUiState(loading = l, rows = filtered, query = q, error = e)
        },
        networkLabel,
    ) { base, label ->
        base.copy(networkLabel = label)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AssetsUiState())

    init {
        refresh()
    }

    fun setQuery(value: String) {
        query.value = value
    }

    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            demo.value = demoRepository.activeProfileAssets()
                .first()
            networkLabel.value = when (preferences.preferences.first().resolveNetwork().id) {
                com.novavault.wallet.core.common.settings.TronNetwork.MAINNET_ID -> "Mainnet (read-only)"
                com.novavault.wallet.core.common.settings.TronNetwork.SHASTA_ID -> "Shasta Testnet"
                com.novavault.wallet.core.common.settings.TronNetwork.CUSTOM_ID -> "Custom testnet"
                else -> "Nile Testnet"
            }
            val address = walletRepository.activeWallet()?.accounts?.firstOrNull()?.address
            if (address == null) {
                verified.value = emptyList()
            } else {
                when (val result = chainRegistry.adapterFor(Chain.TRON)?.getBalances(address)
                    ?: DataResult.Failure(com.novavault.wallet.core.common.error.AppError.NotAvailable)) {
                    is DataResult.Success -> {
                        verified.value = result.data
                        error.value = null
                    }
                    is DataResult.Failure -> {
                        if (verified.value.isEmpty()) error.value = result.error.userMessage()
                    }
                }
            }
            loading.value = false
        }
    }
}
