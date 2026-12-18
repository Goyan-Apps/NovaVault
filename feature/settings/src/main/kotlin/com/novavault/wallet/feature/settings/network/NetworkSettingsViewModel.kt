package com.novavault.wallet.feature.settings.network

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novavault.wallet.core.blockchain.ChainRegistry
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.common.model.Chain
import com.novavault.wallet.core.common.model.NetworkStatus
import com.novavault.wallet.core.common.settings.EndpointPolicy
import com.novavault.wallet.core.common.settings.TronNetwork
import com.novavault.wallet.core.common.settings.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NetworkUiState(
    val selectedNetworkId: String = TronNetwork.NILE_ID,
    val customUrl: String = "",
    val customUrlError: String? = null,
    val probing: Boolean = false,
    val status: NetworkStatus? = null,
    val statusError: String? = null,
)

@HiltViewModel
class NetworkSettingsViewModel @Inject constructor(
    private val preferences: UserPreferencesRepository,
    private val chainRegistry: ChainRegistry,
) : ViewModel() {

    private val _state = MutableStateFlow(NetworkUiState())
    val state: StateFlow<NetworkUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = preferences.preferences.first()
            _state.value = NetworkUiState(
                selectedNetworkId = prefs.networkId,
                customUrl = prefs.customEndpointUrl ?: "",
            )
        }
    }

    /** Selects one of the three presets (Mainnet READ-ONLY / Nile / Shasta). */
    fun selectNetwork(id: String) {
        if (TronNetwork.byId(id) == null) return
        viewModelScope.launch {
            preferences.setNetwork(id, null)
            _state.update { it.copy(selectedNetworkId = id) }
        }
    }

    fun setCustomUrl(url: String) {
        _state.update {
            it.copy(
                customUrl = url,
                customUrlError = when {
                    url.isBlank() -> null
                    !EndpointPolicy.isHttps(url) -> "Endpoint must use https."
                    !EndpointPolicy.looksValid(url) -> "Not a valid https URL."
                    EndpointPolicy.isKnownMainnet(url) -> "Mainnet hosts cannot be set as a custom endpoint. Use the TRON Mainnet (READ ONLY) preset."
                    else -> null
                },
            )
        }
    }

    fun saveCustomEndpoint() {
        val url = validatedCustomUrlOrNull() ?: return
        viewModelScope.launch {
            preferences.setNetwork(TronNetwork.CUSTOM_ID, url)
            _state.update { it.copy(selectedNetworkId = TronNetwork.CUSTOM_ID) }
        }
    }

    private fun validatedCustomUrlOrNull(): String? {
        val url = _state.value.customUrl.trim()
        val valid = EndpointPolicy.looksValid(url) && !EndpointPolicy.isKnownMainnet(url)
        if (!valid) {
            _state.update { it.copy(customUrlError = it.customUrlError ?: "Fix the URL before saving.") }
            return null
        }
        return EndpointPolicy.normalize(url)
    }

    fun probe() {
        viewModelScope.launch {
            _state.update { it.copy(probing = true, status = null, statusError = null) }
            when (val result = chainRegistry.adapterFor(Chain.TRON)?.networkStatus()
                ?: DataResult.Failure(com.novavault.wallet.core.common.error.AppError.NotAvailable)) {
                is DataResult.Success -> _state.update { it.copy(probing = false, status = result.data) }
                is DataResult.Failure -> _state.update { it.copy(probing = false, statusError = result.error.userMessage()) }
            }
        }
    }
}
