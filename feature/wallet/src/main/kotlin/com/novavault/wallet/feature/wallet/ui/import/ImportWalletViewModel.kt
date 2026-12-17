package com.novavault.wallet.feature.wallet.ui.importhand

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.database.data.CreatedWallet
import com.novavault.wallet.core.database.data.WalletRepository
import com.novavault.wallet.core.security.crypto.MnemonicService
import com.novavault.wallet.feature.wallet.validation.MnemonicInputValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ImportUiState(
    val text: String = "",
    val name: String = "",
    val dangerAcknowledged: Boolean = false,
    val validationMessage: String? = null,
    val importing: Boolean = false,
    val done: CreatedWallet? = null,
)

/**
 * Import flow. This app is testnet-only: the UI refuses to proceed until the
 * user explicitly acknowledges they must NOT paste a real mainnet phrase.
 */
@HiltViewModel
class ImportWalletViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
    private val mnemonicService: MnemonicService,
) : ViewModel() {

    private val _state = MutableStateFlow(ImportUiState())
    val state: StateFlow<ImportUiState> = _state.asStateFlow()

    fun updateText(text: String) = _state.update { it.copy(text = text, validationMessage = null) }
    fun updateName(name: String) = _state.update { it.copy(name = name) }
    fun setDangerAcknowledged(ack: Boolean) = _state.update { it.copy(dangerAcknowledged = ack) }

    fun validateCurrent(): Boolean {
        val normalized = MnemonicInputValidator.normalize(_state.value.text)
        val validation = mnemonicService.validate(normalized)
        return if (validation.valid) {
            _state.update { it.copy(validationMessage = null) }
            true
        } else {
            _state.update {
                it.copy(
                    validationMessage = when (validation.errorKind) {
                        com.novavault.wallet.core.security.crypto.MnemonicErrorKind.TOO_FEW_WORDS ->
                            "A recovery phrase needs at least 12 words (found ${MnemonicInputValidator.wordCount(it.text)})."
                        com.novavault.wallet.core.security.crypto.MnemonicErrorKind.TOO_MANY_WORDS ->
                            "Too many words (found ${MnemonicInputValidator.wordCount(it.text)})."
                        com.novavault.wallet.core.security.crypto.MnemonicErrorKind.UNKNOWN_WORD ->
                            "The word \"${validation.detail}\" is not in the BIP39 word list."
                        else -> "The phrase checksum does not match. Please check each word."
                    },
                )
            }
            false
        }
    }

    fun submit() {
        val current = _state.value
        if (!current.dangerAcknowledged) {
            _state.update { it.copy(validationMessage = "Please confirm you are not importing a real wallet.") }
            return
        }
        if (!validateCurrent()) return
        _state.update { it.copy(importing = true) }
        viewModelScope.launch {
            when (val result = walletRepository.importWallet(current.name.ifBlank { "Imported Wallet" }, current.text)) {
                is DataResult.Success -> _state.update { it.copy(importing = false, done = result.data) }
                is DataResult.Failure -> _state.update {
                    it.copy(importing = false, validationMessage = result.error.userMessage())
                }
            }
        }
    }

    private inline fun MutableStateFlow<ImportUiState>.update(block: (ImportUiState) -> ImportUiState) {
        value = block(value)
    }
}
