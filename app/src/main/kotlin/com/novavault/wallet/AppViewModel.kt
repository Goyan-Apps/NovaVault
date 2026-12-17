package com.novavault.wallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novavault.wallet.core.common.settings.LanguageOption
import com.novavault.wallet.core.common.settings.ThemeMode
import com.novavault.wallet.core.common.settings.UserPreferencesRepository
import com.novavault.wallet.core.database.data.WalletRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    preferences: UserPreferencesRepository,
    walletRepository: WalletRepository,
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = preferences.preferences
        .map { it.themeMode }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    val language: StateFlow<LanguageOption> = preferences.preferences
        .map { it.language }
        .stateIn(viewModelScope, SharingStarted.Eagerly, LanguageOption.SYSTEM)

    val hasWallets: StateFlow<Boolean> = walletRepository.hasWallets()
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
}
