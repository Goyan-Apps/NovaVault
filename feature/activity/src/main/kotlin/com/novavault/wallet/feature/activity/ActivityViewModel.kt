package com.novavault.wallet.feature.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novavault.wallet.core.blockchain.ChainRegistry
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.common.model.Chain
import com.novavault.wallet.core.common.model.TxSummary
import com.novavault.wallet.core.database.data.WalletRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ActivityUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val txs: List<TxSummary> = emptyList(),
    val filter: Filter = Filter.ALL,
    val error: String? = null,
) {
    enum class Filter { ALL, IN, OUT }
}

/**
 * Verified on-chain activity only. The app never fabricates pending
 * transactions, confirmations or demo history.
 */
@HiltViewModel
class ActivityViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
    private val chainRegistry: ChainRegistry,
) : ViewModel() {

    private val _state = MutableStateFlow(ActivityUiState())
    val state: StateFlow<ActivityUiState> = _state.asStateFlow()

    private var loaded: List<TxSummary> = emptyList()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(refreshing = true, loading = loaded.isEmpty()) }
            val address = walletRepository.activeWallet()?.accounts?.firstOrNull()?.address
            val result = if (address == null) {
                DataResult.Failure(com.novavault.wallet.core.common.error.AppError.Unknown("No active wallet account"))
            } else {
                chainRegistry.adapterFor(Chain.TRON)?.getTransactions(address, 50)
                    ?: DataResult.Failure(com.novavault.wallet.core.common.error.AppError.NotAvailable)
            }
            when (result) {
                is DataResult.Success -> {
                    loaded = result.data
                    _state.update { it.copy(loading = false, refreshing = false, txs = filtered(), error = null) }
                }
                is DataResult.Failure -> {
                    _state.update { it.copy(loading = false, refreshing = false, error = result.error.userMessage()) }
                }
            }
        }
    }

    fun setFilter(filter: ActivityUiState.Filter) {
        _state.update { it.copy(filter = filter, txs = filtered(filter)) }
    }

    private fun filtered(filter: ActivityUiState.Filter = _state.value.filter): List<TxSummary> =
        when (filter) {
            ActivityUiState.Filter.ALL -> loaded
            ActivityUiState.Filter.IN -> loaded.filter { it.direction == com.novavault.wallet.core.common.model.TxDirection.IN }
            ActivityUiState.Filter.OUT -> loaded.filter { it.direction == com.novavault.wallet.core.common.model.TxDirection.OUT }
        }
}
