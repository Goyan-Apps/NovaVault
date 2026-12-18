package com.novavault.wallet.feature.assets.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novavault.wallet.core.blockchain.ChainRegistry
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.common.error.getOrNull
import com.novavault.wallet.core.common.model.BalanceSnapshot
import com.novavault.wallet.core.common.model.Chain
import com.novavault.wallet.core.common.model.DataSource
import com.novavault.wallet.core.common.model.TxSummary
import com.novavault.wallet.core.common.settings.TronNetwork
import com.novavault.wallet.core.common.settings.UserPreferencesRepository
import com.novavault.wallet.core.common.settings.resolveNetwork
import com.novavault.wallet.core.database.data.DemoRepository
import com.novavault.wallet.core.database.data.TokenCatalogRepository
import com.novavault.wallet.core.database.data.WalletRepository
import com.novavault.wallet.core.database.model.DemoAssetDisplay
import com.novavault.wallet.core.network.model.CoinMarket
import com.novavault.wallet.core.network.repository.MarketsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AssetDetailUiState(
    val assetId: String,
    val symbol: String = "",
    val name: String = "",
    val glyph: String = "",
    val logoUrl: String? = null,
    val source: DataSource = DataSource.UNAVAILABLE,
    val isDemo: Boolean = false,
    val verifiedBalance: BalanceSnapshot? = null,
    val demoAsset: DemoAssetDisplay? = null,
    val address: String? = null,
    val priceRefUsd: Double? = null,
    val txs: List<TxSummary> = emptyList(),
    val txsError: String? = null,
    val loading: Boolean = true,
    val networkLabel: String = "Nile Testnet",
    val isMainnet: Boolean = false,
    // catalog identity metadata (mainnet catalog enrichment)
    val contractAddress: String? = null,
    val decimals: Int? = null,
    val isVerifiedToken: Boolean? = null,
    val isNative: Boolean = false,
)

@HiltViewModel
class AssetDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val walletRepository: WalletRepository,
    private val demoRepository: DemoRepository,
    private val chainRegistry: ChainRegistry,
    private val marketsRepository: MarketsRepository,
    private val preferences: UserPreferencesRepository,
    private val catalogRepository: TokenCatalogRepository,
) : ViewModel() {

    val assetId: String = savedStateHandle["assetId"] ?: "tron-native"

    private val _state = MutableStateFlow(AssetDetailUiState(assetId = assetId))
    val state: StateFlow<AssetDetailUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = preferences.preferences.first()
            val network = prefs.resolveNetwork()
            val wallet = walletRepository.activeWallet()
            val address = wallet?.accounts?.firstOrNull()?.address

            // demo lookup first (no network calls)
            val demo = demoRepository.activeProfileAssets().first()
                .firstOrNull {
                    it.contractAddress == assetId || it.symbol.uppercase() == assetId.uppercase()
                }
            val isNative = assetId == "tron-native"

            // ONE verified balances fetch for the whole screen
            val balances = if (!isNative || address != null) {
                chainRegistry.adapterFor(Chain.TRON)?.getBalances(address ?: "")?.getOrNull()
            } else {
                null
            }
            val verified = balances?.firstOrNull { it.asset.id == assetId }

            val source = when {
                verified != null -> DataSource.VERIFIED
                demo != null -> DataSource.SIMULATED
                else -> DataSource.UNAVAILABLE
            }

            var symbol = verified?.asset?.symbol ?: demo?.symbol ?: ""
            var name = verified?.asset?.name ?: demo?.name ?: ""
            var glyph = verified?.asset?.glyph ?: demo?.glyph ?: "?"
            if (isNative) {
                symbol = symbol.ifBlank { "TRX" }
                name = name.ifBlank { "TRON" }
                glyph = "TR"
            }

            // catalog identity enrichment (mainnet tokens): logo + verified flag
            val catalogToken = if (!isNative) {
                catalogRepository.byContract(assetId)
            } else {
                null
            }
            _state.update {
                it.copy(
                    symbol = symbol,
                    name = name,
                    glyph = glyph,
                    logoUrl = catalogToken?.logoUrl ?: demo?.logoUrl,
                    source = source,
                    isDemo = demo != null && verified == null,
                    verifiedBalance = verified,
                    demoAsset = demo,
                    address = address,
                    loading = false,
                    networkLabel = if (network.isMainnet) "TRON Mainnet (read-only)" else network.label,
                    isMainnet = network.isMainnet,
                    contractAddress = verified?.asset?.contractAddress ?: catalogToken?.contract,
                    decimals = verified?.asset?.decimals?.takeIf { verified.decimalsKnown }
                        ?: catalogToken?.decimals,
                    isVerifiedToken = if (isNative) true else catalogToken?.verified,
                    isNative = isNative,
                )
            }
            loadTxs(address, symbol, isDemo = demo != null && verified == null)
            loadPrice(symbol)
        }
    }

    private suspend fun loadTxs(address: String?, symbol: String, isDemo: Boolean) {
        if (address == null) return
        if (isDemo) return
        when (val result = chainRegistry.adapterFor(Chain.TRON)?.getTransactions(address, 30)) {
            is DataResult.Success -> _state.update {
                it.copy(
                    txs = result.data.filter { tx ->
                        tx.assetSymbol.equals(symbol, true) ||
                            (symbol.isEmpty() && tx.kindText == "Token transfer")
                    },
                )
            }
            is DataResult.Failure -> _state.update { it.copy(txsError = result.error.userMessage()) }
            null -> Unit
        }
    }

    private suspend fun loadPrice(symbol: String) {
        when (val result = marketsRepository.markets()) {
            is DataResult.Success -> _state.update {
                it.copy(priceRefUsd = result.data.firstOrNull { m -> m.symbol.equals(symbol, true) }?.priceUsd)
            }
            else -> Unit
        }
    }
}
