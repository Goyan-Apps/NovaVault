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
import com.novavault.wallet.core.database.data.DemoRepository
import com.novavault.wallet.core.database.data.WalletRepository
import com.novavault.wallet.core.database.model.DemoAssetDisplay
import com.novavault.wallet.core.network.repository.MarketsRepository
import com.novavault.wallet.core.network.model.CoinMarket
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

data class AssetDetailUiState(
    val assetId: String,
    val symbol: String = "",
    val name: String = "",
    val glyph: String = "",
    val source: DataSource = DataSource.UNAVAILABLE,
    val isDemo: Boolean = false,
    val verifiedBalance: BalanceSnapshot? = null,
    val demoAsset: DemoAssetDisplay? = null,
    val address: String? = null,
    val priceRefUsd: Double? = null,
    val txs: List<TxSummary> = emptyList(),
    val txsError: String? = null,
    val loading: Boolean = true,
)

@HiltViewModel
class AssetDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val walletRepository: WalletRepository,
    private val demoRepository: DemoRepository,
    private val chainRegistry: ChainRegistry,
    private val marketsRepository: MarketsRepository,
) : ViewModel() {

    val assetId: String = savedStateHandle["assetId"] ?: "tron-native"

    private val _state = MutableStateFlow(AssetDetailUiState(assetId = assetId))
    val state: StateFlow<AssetDetailUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val demo = demoRepository.activeProfileAssets().first()
                .firstOrNull { it.symbol.uppercase() == assetId.uppercase() }
            val isDemo = demo != null && assetId != "tron-native" &&
                (chainRegistry.adapterFor(Chain.TRON)?.getBalances(walletRepository.activeWallet()?.accounts?.firstOrNull()?.address ?: "")
                    ?.getOrNull()?.none { it.asset.id == assetId } ?: true)

            val wallet = walletRepository.activeWallet()
            val address = wallet?.accounts?.firstOrNull()?.address
            var verified: BalanceSnapshot? = null
            if (!isDemo && address != null) {
                verified = chainRegistry.adapterFor(Chain.TRON)?.getBalances(address)
                    ?.getOrNull()?.firstOrNull { it.asset.id == assetId }
            }

            var symbol = verified?.asset?.symbol ?: demo?.symbol ?: ""
            var name = verified?.asset?.name ?: demo?.name ?: ""
            var glyph = verified?.asset?.glyph ?: demo?.glyph ?: "?"
            var source = when {
                verified != null -> DataSource.VERIFIED
                demo != null -> DataSource.SIMULATED
                else -> DataSource.UNAVAILABLE
            }
            if (assetId == "tron-native") {
                symbol = symbol.ifBlank { "TRX" }
                name = name.ifBlank { "TRON" }
            }
            _state.update {
                it.copy(
                    symbol = symbol,
                    name = name,
                    glyph = glyph,
                    source = source,
                    isDemo = isDemo,
                    verifiedBalance = verified,
                    demoAsset = demo,
                    address = address,
                    loading = false,
                )
            }
            loadTxs(address, symbol, isDemo)
            loadPrice(symbol)
        }
    }

    private suspend fun loadTxs(address: String?, symbol: String, isDemo: Boolean) {
        if (isDemo || address == null) return
        when (val result = chainRegistry.adapterFor(Chain.TRON)?.getTransactions(address, 30)) {
            is DataResult.Success -> _state.update {
                it.copy(txs = result.data.filter { tx -> tx.assetSymbol.equals(symbol, true) })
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
