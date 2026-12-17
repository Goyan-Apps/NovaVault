package com.novavault.wallet.feature.wallet.ui.wallets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novavault.wallet.core.database.data.AccountUi
import com.novavault.wallet.core.database.data.WalletRepository
import com.novavault.wallet.core.database.data.WalletProfileUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WalletsViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
) : ViewModel() {

    val wallets: StateFlow<List<WalletProfileUi>> = walletRepository.wallets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun activate(walletId: Long) = viewModelScope.launch { walletRepository.setActive(walletId) }

    fun rename(walletId: Long, name: String) = viewModelScope.launch { walletRepository.renameWallet(walletId, name) }

    fun delete(walletId: Long) = viewModelScope.launch { walletRepository.deleteWallet(walletId) }

    fun addAccount(walletId: Long, onResult: (AccountUi?) -> Unit = {}) = viewModelScope.launch {
        val result = walletRepository.addAccount(walletId)
        onResult((result as? com.novavault.wallet.core.common.error.DataResult.Success)?.data)
    }
}
