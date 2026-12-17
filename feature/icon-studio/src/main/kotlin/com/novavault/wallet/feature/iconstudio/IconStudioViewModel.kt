package com.novavault.wallet.feature.iconstudio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novavault.wallet.core.common.settings.UserPreferencesRepository
import com.novavault.wallet.feature.iconstudio.logic.IconAliasRegistry
import com.novavault.wallet.feature.iconstudio.logic.IconOption
import com.novavault.wallet.feature.iconstudio.logic.LauncherIconSwitcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class IconStudioUiState(
    val selectedKey: String = IconAliasRegistry.DEFAULT_KEY,
    val applying: Boolean = false,
    val lastResult: Boolean? = null,
)

@HiltViewModel
class IconStudioViewModel @Inject constructor(
    private val switcher: LauncherIconSwitcher,
    private val preferences: UserPreferencesRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(IconStudioUiState())
    val state: StateFlow<IconStudioUiState> = _state.asStateFlow()

    val options: List<IconOption> = IconAliasRegistry.options

    init {
        viewModelScope.launch {
            preferences.preferences.collect { prefs ->
                _state.value = _state.value.copy(selectedKey = prefs.iconAliasKey)
            }
        }
    }

    fun apply(option: IconOption) {
        viewModelScope.launch {
            _state.value = _state.value.copy(applying = true, lastResult = null)
            val ok = switcher.apply(option.key)
            if (ok) {
                preferences.setIconAliasKey(option.key)
            }
            _state.value = _state.value.copy(applying = false, lastResult = ok, selectedKey = if (ok) option.key else _state.value.selectedKey)
        }
    }

    fun restoreDefault() {
        apply(IconAliasRegistry.optionFor(IconAliasRegistry.DEFAULT_KEY)!!)
    }

    fun consumeResult() {
        _state.value = _state.value.copy(lastResult = null)
    }
}
