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
import com.novavault.wallet.core.common.settings.resolveActiveChain
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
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
    /** Active chain shown on the dashboard. */
    val activeChainId: String = "tron",
    /** Stored watch-only public address for the active chain ("" = none). */
    val watchAddress: String = "",
    /** Draft of the watch address being typed. */
    val watchAddressDraft: String = "",
    val watchAddressError: String? = null,
    val watchSaved: Boolean = false,
)

/**
 * Network management. TRON keeps its existing preset/custom-endpoint logic;
 * the other connected chains are strictly read-only and take a PUBLIC
 * watch-only address. No key material is ever requested or stored.
 */
@HiltViewModel
class NetworkSettingsViewModel @Inject constructor(
    private val preferences: UserPreferencesRepository,
    private val chainRegistry: ChainRegistry,
) : ViewModel() {

    private val _state = MutableStateFlow(NetworkUiState())
    val state: StateFlow<NetworkUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            preferences.preferences.collectLatest { prefs ->
                val chain = prefs.resolveActiveChain()
                _state.update { current ->
                    current.copy(
                        selectedNetworkId = prefs.networkId,
                        customUrl = current.customUrl.ifEmpty { prefs.customEndpointUrl ?: "" },
                        activeChainId = chain.id,
                        watchAddress = prefs.watchAddresses[chain.id] ?: "",
                        watchAddressError = if (current.activeChainId != chain.id) null else current.watchAddressError,
                    )
                }
            }
        }
    }

    fun chainFor(chainId: String): Chain? = Chain.fromId(chainId)

    /** Selects the chain the dashboard displays. */
    fun selectChain(chainId: String) {
        if (Chain.fromId(chainId) == null) return
        if (!chainRegistry.supportedChains().any { it.id == chainId }) return
        viewModelScope.launch {
            preferences.setActiveChain(chainId)
            _state.update {
                it.copy(
                    activeChainId = chainId,
                    status = null,
                    statusError = null,
                    watchAddressError = null,
                    watchAddressDraft = "",
                    watchSaved = false,
                )
            }
        }
    }

    /** Selects one of the three TRON presets (Mainnet READ-ONLY / Nile / Shasta). */
    fun selectNetwork(id: String) {
        if (TronNetwork.byId(id) == null) return
        viewModelScope.launch {
            preferences.setNetwork(id, null)
            _state.update { it.copy(selectedNetworkId = id) }
        }
    }

    fun watchDraftChanged(text: String) {
        _state.update { it.copy(watchAddressDraft = text, watchAddressError = null, watchSaved = false) }
    }

    /** Validates the draft against the chain adapter and stores it as a PUBLIC watch address. */
    fun saveWatchAddress() {
        val chain = Chain.fromId(_state.value.activeChainId) ?: return
        val draft = _state.value.watchAddressDraft.trim()
        val valid = chainRegistry.adapterFor(chain)?.validateAddress(draft) ?: false
        if (draft.isNotEmpty() && !valid) {
            _state.update {
                it.copy(watchAddressError = "Not a valid ${chain.displayName} address.")
            }
            return
        }
        viewModelScope.launch {
            preferences.setWatchAddress(chain.id, draft.ifEmpty { null })
            _state.update { it.copy(watchAddress = draft, watchAddressDraft = "", watchSaved = draft.isNotEmpty()) }
        }
    }

    fun clearWatchAddress() {
        val chain = Chain.fromId(_state.value.activeChainId) ?: return
        viewModelScope.launch {
            preferences.setWatchAddress(chain.id, null)
            _state.update { it.copy(watchAddress = "", watchAddressDraft = "", watchSaved = false) }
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

    /** Live probe of the ACTIVE chain's adapter. */
    fun probe() {
        viewModelScope.launch {
            val chain = Chain.fromId(_state.value.activeChainId) ?: Chain.TRON
            _state.update { it.copy(probing = true, status = null, statusError = null) }
            when (val result = chainRegistry.adapterFor(chain)?.networkStatus()
                ?: DataResult.Failure(com.novavault.wallet.core.common.error.AppError.NotAvailable)) {
                is DataResult.Success -> _state.update { it.copy(probing = false, status = result.data) }
                is DataResult.Failure -> _state.update { it.copy(probing = false, statusError = result.error.userMessage()) }
            }
        }
    }
}
