package com.novavault.wallet.feature.markets.swap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.database.data.DemoRepository
import com.novavault.wallet.core.network.model.CoinMarket
import com.novavault.wallet.core.network.repository.MarketsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

data class SwapToken(
    val id: String,
    val symbol: String,
    val priceUsd: BigDecimal?,
    val isDemo: Boolean,
)

data class SwapUiState(
    val tokens: List<SwapToken> = emptyList(),
    val from: SwapToken? = null,
    val to: SwapToken? = null,
    val amountText: String = "",
    val quoteText: String? = null,
    val rateText: String? = null,
    val error: String? = null,
    val quoteReady: Boolean = false,
)

/**
 * Swap is a UI demonstration ONLY. Quotes are computed from public reference
 * prices; nothing is ever signed or broadcast. The result is clearly labelled.
 */
@HiltViewModel
class SwapViewModel @Inject constructor(
    private val marketsRepository: MarketsRepository,
    private val demoRepository: DemoRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SwapUiState())
    val state: StateFlow<SwapUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val demoTokens = demoRepository.activeProfileAssets().first().map {
                SwapToken(id = "demo-" + it.symbol.uppercase(), symbol = it.symbol, priceUsd = it.priceOverride, isDemo = true)
            }
            val marketTokens = when (val result = marketsRepository.markets()) {
                is DataResult.Success -> result.data.take(12).map {
                    SwapToken(id = "market-" + it.symbol.uppercase(), symbol = it.symbol, priceUsd = it.priceUsd?.let { p -> BigDecimal.valueOf(p) }, isDemo = false)
                }
                else -> emptyList()
            }
            val native = SwapToken(id = "tron-native", symbol = "TRX", priceUsd = null, isDemo = false)
            val tokens = (listOf(native) + demoTokens + marketTokens).distinctBy { it.id }
            _state.value = SwapUiState(
                tokens = tokens,
                from = tokens.firstOrNull(),
                to = tokens.getOrNull(1),
            )
            recalcQuote()
        }
    }

    fun setFrom(token: SwapToken) {
        val to = _state.value.to
        _state.value = _state.value.copy(
            from = token,
            to = if (to?.id == token.id) _state.value.from else to,
        )
        recalcQuote()
    }

    fun setTo(token: SwapToken) {
        val from = _state.value.from
        _state.value = _state.value.copy(
            to = token,
            from = if (from?.id == token.id) _state.value.to else from,
        )
        recalcQuote()
    }

    fun setAmount(text: String) {
        _state.value = _state.value.copy(amountText = text)
        recalcQuote()
    }

    private fun recalcQuote() {
        val s = _state.value
        val amount = runCatching { BigDecimal(s.amountText.trim()) }.getOrNull()
        val fromPrice = s.from?.priceUsd
        val toPrice = s.to?.priceUsd
        when {
            s.from == null || s.to == null -> _state.update { it.copy(error = null, quoteText = null, rateText = null, quoteReady = false) }
            amount == null || amount <= BigDecimal.ZERO -> _state.update {
                it.copy(quoteText = null, rateText = null, quoteReady = false, error = null)
            }
            fromPrice == null || toPrice == null -> _state.update {
                it.copy(quoteText = null, rateText = null, quoteReady = false, error = "Reference price for one of the tokens is unavailable - no quote is shown rather than an invented one.")
            }
            else -> {
                val rate = fromPrice.divide(toPrice, 12, java.math.RoundingMode.HALF_DOWN)
                val quote = amount.multiply(rate).setScale(8, java.math.RoundingMode.HALF_DOWN).stripTrailingZeros()
                _state.update {
                    it.copy(
                        quoteText = com.novavault.wallet.core.common.util.Format.amount(quote),
                        rateText = com.novavault.wallet.core.common.util.Format.amount(rate.setScale(8, java.math.RoundingMode.HALF_DOWN)),
                        quoteReady = true,
                        error = null,
                    )
                }
            }
        }
    }

    private inline fun MutableStateFlow<SwapUiState>.update(block: (SwapUiState) -> SwapUiState) {
        value = block(value)
    }
}
