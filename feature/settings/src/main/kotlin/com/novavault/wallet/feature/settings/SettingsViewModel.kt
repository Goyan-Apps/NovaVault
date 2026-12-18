package com.novavault.wallet.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novavault.wallet.core.common.model.AppInfo
import com.novavault.wallet.core.common.settings.LanguageOption
import com.novavault.wallet.core.common.settings.ThemeMode
import com.novavault.wallet.core.common.settings.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: UserPreferencesRepository,
    val appInfo: AppInfo,
) : ViewModel() {

    val prefs: StateFlow<com.novavault.wallet.core.common.settings.UserPreferences> =
        preferences.preferences.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), com.novavault.wallet.core.common.settings.UserPreferences())

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { preferences.setThemeMode(mode) }
    fun setLanguage(language: LanguageOption) = viewModelScope.launch { preferences.setLanguage(language) }
    fun setHideBalances(hidden: Boolean) = viewModelScope.launch { preferences.setHideBalances(hidden) }

    /** Stores the user-defined branding name; blank/null restores the default. */
    fun setAppName(name: String?) = viewModelScope.launch { preferences.setAppName(name) }
}
