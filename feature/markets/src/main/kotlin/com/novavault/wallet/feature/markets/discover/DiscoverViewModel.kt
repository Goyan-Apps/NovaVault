package com.novavault.wallet.feature.markets.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.network.model.CoinMarket
import com.novavault.wallet.core.network.repository.MarketsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface MarketsState {
    data object Loading : MarketsState
    data class Data(
        val markets: List<CoinMarket>,
        val query: String = "",
        val cachedAtMs: Long? = null,
        val refreshing: Boolean = false,
    ) : MarketsState
    data class Error(val message: String) : MarketsState
}

@HiltViewModel
class DiscoverViewModel @Inject constructor(
    private val marketsRepository: MarketsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<MarketsState>(MarketsState.Loading)
    val state: StateFlow<MarketsState> = _state.asStateFlow()

    init {
        load(forceRefresh = false)
    }

    fun retry() = load(forceRefresh = false)

    fun pullToRefresh() = load(forceRefresh = true)

    fun setQuery(query: String) {
        val current = _state.value as? MarketsState.Data ?: return
        _state.value = current.copy(query = query)
    }

    fun visibleMarkets(): List<CoinMarket> {
        val data = _state.value as? MarketsState.Data ?: return emptyList()
        return if (data.query.isBlank()) data.markets
        else data.markets.filter {
            it.name.contains(data.query, true) || it.symbol.contains(data.query, true)
        }
    }

    private fun load(forceRefresh: Boolean) {
        _state.update { current ->
            when (current) {
                is MarketsState.Data -> current.copy(refreshing = true)
                else -> MarketsState.Loading
            }
        }
        viewModelScope.launch {
            when (val result = marketsRepository.markets(forceRefresh)) {
                is DataResult.Success -> _state.value = MarketsState.Data(
                    markets = result.data,
                    query = (_state.value as? MarketsState.Data)?.query ?: "",
                    cachedAtMs = marketsRepository.lastKnownAt,
                )
                is DataResult.Failure -> _state.value = MarketsState.Error(result.error.userMessage())
            }
        }
    }
}
