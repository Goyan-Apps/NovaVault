package com.novavault.wallet.feature.wallet.ui.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.database.data.WalletProfileUi
import com.novavault.wallet.core.database.data.WalletRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
) : ViewModel() {

    val wallets: StateFlow<List<WalletProfileUi>> = walletRepository.wallets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeWallet: WalletProfileUi?
        get() = wallets.value.firstOrNull { it.isActive } ?: wallets.value.firstOrNull()

    private val _revealed = kotlinx.coroutines.flow.MutableStateFlow<List<String>?>(null)
    val revealed: StateFlow<List<String>?> = _revealed

    fun reveal() {
        val wallet = activeWallet ?: return
        viewModelScope.launch {
            when (val result = walletRepository.revealMnemonic(wallet.id)) {
                is DataResult.Success -> _revealed.value = result.data.split(" ")
                else -> _revealed.value = null
            }
        }
    }

    fun hide() {
        _revealed.value = null
    }

    fun markBackedUp() {
        val wallet = activeWallet ?: return
        viewModelScope.launch { walletRepository.setBackedUp(wallet.id, true) }
    }
}
