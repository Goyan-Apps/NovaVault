package com.novavault.wallet.feature.assets.ui.receive

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novavault.wallet.core.database.data.WalletRepository
import com.novavault.wallet.core.common.settings.UserPreferencesRepository
import com.novavault.wallet.core.common.settings.TronNetwork
import com.novavault.wallet.core.common.settings.resolveNetwork
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReceiveUiState(
    val assetId: String,
    val address: String? = null,
    val walletName: String? = null,
    val networkLabel: String = "Nile Testnet",
    val isMainnet: Boolean = false,
    val symbol: String = "TRX",
)

@HiltViewModel
class ReceiveViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val walletRepository: WalletRepository,
    preferences: UserPreferencesRepository,
) : ViewModel() {

    val assetId: String = savedStateHandle["assetId"] ?: "tron-native"

    private val _state = MutableStateFlow(ReceiveUiState(assetId = assetId))
    val state: StateFlow<ReceiveUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val wallet = walletRepository.activeWallet()
            val prefs = preferences.preferences.first()
            val network = prefs.resolveNetwork()
            _state.value = ReceiveUiState(
                assetId = assetId,
                address = wallet?.accounts?.firstOrNull()?.address,
                walletName = wallet?.name,
                networkLabel = when {
                    network.isMainnet -> "TRON Mainnet (read-only)"
                    network.id == TronNetwork.SHASTA_ID -> "Shasta Testnet"
                    network.id == TronNetwork.CUSTOM_ID -> "Custom Testnet"
                    else -> network.label
                },
                isMainnet = network.isMainnet,
                symbol = if (assetId == "tron-native") "TRX" else assetId.take(6),
            )
        }
    }
}
