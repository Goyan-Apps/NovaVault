package com.novavault.wallet.feature.wallet.ui.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.database.data.CreatedWallet
import com.novavault.wallet.core.database.data.WalletRepository
import com.novavault.wallet.core.security.crypto.MnemonicService
import com.novavault.wallet.core.security.wordlist.Wordlist
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface CreateUiState {
    data object Idle : CreateUiState
    data object Generating : CreateUiState
    data class WordsReady(val words: List<String>, val savedOffline: Boolean = false) : CreateUiState
    data class Quiz(
        val words: List<String>,
        val step: Int,
        val checkIndex: Int,
        val options: List<String>,
        val selected: String? = null,
        val solved: Boolean = false,
    ) : CreateUiState
    data class Naming(val words: List<String>, val name: String = "") : CreateUiState
    data class Done(val wallet: CreatedWallet) : CreateUiState
    data class Error(val message: String) : CreateUiState
}

/**
 * Create-wallet flow: generate -> back up -> verify -> name.
 * The mnemonic lives only in this ViewModel (RAM) and in the encrypted store.
 */
@HiltViewModel
class CreateWalletViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
    private val mnemonicService: MnemonicService,
    private val wordlist: Wordlist,
) : ViewModel() {

    private val _state = MutableStateFlow<CreateUiState>(CreateUiState.Idle)
    val state: StateFlow<CreateUiState> = _state.asStateFlow()

    private val quizIndices = listOf(2, 7)

    fun begin() {
        if (_state.value != CreateUiState.Idle) return
        _state.value = CreateUiState.Generating
        viewModelScope.launch {
            val mnemonic = mnemonicService.generate(strengthBits = 128)
            _state.value = CreateUiState.WordsReady(mnemonic.split(" "))
        }
    }

    fun setSavedOffline(saved: Boolean) {
        val current = _state.value as? CreateUiState.WordsReady ?: return
        _state.value = current.copy(savedOffline = saved)
    }

    fun startQuiz() {
        val words = (_state.value as? CreateUiState.WordsReady)?.words ?: return
        _state.value = buildQuiz(words, 0)
    }

    private fun buildQuiz(words: List<String>, step: Int): CreateUiState.Quiz {
        val checkIndex = quizIndices[step]
        val correct = words[checkIndex]
        val distractors = wordlist.all
            .filter { it != correct }
            .shuffled()
            .take(3)
        return CreateUiState.Quiz(
            words = words,
            step = step,
            checkIndex = checkIndex,
            options = (distractors + correct).shuffled(),
        )
    }

    fun selectOption(option: String) {
        val quiz = _state.value as? CreateUiState.Quiz ?: return
        if (quiz.solved) return
        _state.value = quiz.copy(selected = option, solved = option == quiz.words[quiz.checkIndex])
    }

    fun nextQuizStep() {
        val quiz = _state.value as? CreateUiState.Quiz ?: return
        if (!quiz.solved) return
        if (quiz.step + 1 < quizIndices.size) {
            _state.value = buildQuiz(quiz.words, quiz.step + 1)
        } else {
            _state.value = CreateUiState.Naming(quiz.words)
        }
    }

    fun setName(name: String) {
        val naming = _state.value as? CreateUiState.Naming ?: return
        _state.value = naming.copy(name = name)
    }

    fun confirm() {
        val naming = _state.value as? CreateUiState.Naming ?: return
        viewModelScope.launch {
            when (val result = walletRepository.createWallet(naming.name.ifBlank { "My Wallet" })) {
                is DataResult.Success -> _state.value = CreateUiState.Done(result.data)
                is DataResult.Failure -> _state.value = CreateUiState.Error(result.error.userMessage())
            }
        }
    }

    fun consumeError() {
        if (_state.value is CreateUiState.Error) _state.value = CreateUiState.Naming(emptyList())
    }
}
