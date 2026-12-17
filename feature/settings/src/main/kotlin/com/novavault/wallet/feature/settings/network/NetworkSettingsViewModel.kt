package com.novavault.wallet.feature.settings.network

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novavault.wallet.core.blockchain.ChainRegistry
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.common.model.Chain
import com.novavault.wallet.core.common.model.NetworkStatus
import com.novavault.wallet.core.common.settings.EndpointPolicy
import com.novavault.wallet.core.common.settings.TronEndpoint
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
    val selectedEndpointId: String = TronEndpoint.NILE_ID,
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
                selectedEndpointId = prefs.endpointId,
                customUrl = prefs.customEndpointUrl ?: "",
            )
        }
    }

    fun selectEndpoint(id: String) {
        viewModelScope.launch {
            preferences.setEndpoint(id, if (id == TronEndpoint.CUSTOM_ID) validatedCustomUrlOrNull() else null)
            _state.update { it.copy(selectedEndpointId = id) }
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
                    EndpointPolicy.isKnownMainnet(url) -> "Mainnet endpoints are blocked in NovaVault v1.0 (testnet only)."
                    else -> null
                },
            )
        }
    }

    fun saveCustomEndpoint() {
        val url = validatedCustomUrlOrNull() ?: return
        viewModelScope.launch {
            preferences.setEndpoint(TronEndpoint.CUSTOM_ID, url)
            _state.update { it.copy(selectedEndpointId = TronEndpoint.CUSTOM_ID) }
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
