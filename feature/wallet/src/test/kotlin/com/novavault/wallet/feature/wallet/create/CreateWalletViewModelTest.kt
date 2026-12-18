package com.novavault.wallet.feature.wallet.create

import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.database.data.CreatedWallet
import com.novavault.wallet.core.database.data.WalletRepository
import com.novavault.wallet.core.security.crypto.MnemonicService
import com.novavault.wallet.core.security.wordlist.Wordlist
import com.novavault.wallet.feature.wallet.ui.create.CreateUiState
import com.novavault.wallet.feature.wallet.ui.create.CreateWalletViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pure JVM ViewModel tests: the repository is a real WalletRepository over
 * no-op fakes, and the mnemonic service runs on a small sorted test wordlist.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CreateWalletViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** Official BIP39 wordlist from the test classpath (2048 words). */
    private class TestWordlist : Wordlist {
        override val all: List<String> =
            javaClass.getResourceAsStream("/bip39_english.txt")!!
                .bufferedReader().readLines().filter { it.isNotBlank() }
        override fun contains(word: String): Boolean = all.binarySearch(word) >= 0
        override fun indexOf(word: String): Int = all.binarySearch(word)
    }

    private class NoopWalletDao : com.novavault.wallet.core.database.dao.WalletDao {
        override suspend fun insertWallet(wallet: com.novavault.wallet.core.database.entity.WalletEntity) = 0L
        override suspend fun insertAccount(account: com.novavault.wallet.core.database.entity.AccountEntity) = 0L
        override suspend fun insertSeed(seed: com.novavault.wallet.core.database.entity.SeedVaultEntity) = Unit
        override fun wallets() = flowOf(emptyList<com.novavault.wallet.core.database.dao.WalletWithAccounts>())
        override suspend fun walletById(walletId: Long) = null
        override suspend fun accountsFor(walletId: Long) = emptyList<com.novavault.wallet.core.database.entity.AccountEntity>()
        override suspend fun maxAccountIndex(walletId: Long, chainId: String): Int? = null
        override suspend fun renameWallet(walletId: Long, name: String) = Unit
        override suspend fun setBackedUp(walletId: Long, backedUp: Boolean) = Unit
        override suspend fun deleteAccountsFor(walletId: Long) = Unit
        override suspend fun deleteSeedFor(walletId: Long) = Unit
        override suspend fun getSeed(walletId: Long): com.novavault.wallet.core.database.entity.SeedVaultEntity? = null
        override suspend fun deleteWallet(walletId: Long) = Unit
    }

    private class FakeCipher : com.novavault.wallet.core.security.crypto.TextCipher {
        override fun encrypt(alias: String, plaintext: String) =
            com.novavault.wallet.core.security.crypto.EncryptedPayload("iv", "ct")
        override fun decrypt(alias: String, payload: com.novavault.wallet.core.security.crypto.EncryptedPayload) = "secret"
    }

    private class FakePrefs : com.novavault.wallet.core.common.settings.UserPreferencesRepository {
        private val state = MutableStateFlow(com.novavault.wallet.core.common.settings.UserPreferences())
        override val preferences = state
        override val current = state.value
        override suspend fun setThemeMode(mode: com.novavault.wallet.core.common.settings.ThemeMode) = Unit
        override suspend fun setLanguage(language: com.novavault.wallet.core.common.settings.LanguageOption) = Unit
        override suspend fun setHideBalances(hidden: Boolean) = Unit
        override suspend fun setNetwork(id: String, customUrl: String?) = Unit
        override suspend fun setIconAliasKey(key: String) = Unit
        override suspend fun setAppName(name: String?) = Unit
        override suspend fun setActiveChain(chainId: String) = Unit
        override suspend fun setWatchAddress(chainId: String, address: String?) = Unit
        override suspend fun setActiveWalletId(walletId: Long?) = Unit
    }

    private class FakeWalletRepository(
        mnemonicService: MnemonicService,
        testDispatcher: CoroutineDispatcher,
    ) : WalletRepository(NoopWalletDao(), FakeCipher(), mnemonicService, FakePrefs(), testDispatcher) {
        val created = mutableListOf<String>()
        var failCreate: Boolean = false

        override suspend fun createWallet(name: String, strengthBits: Int): DataResult<CreatedWallet> =
            if (failCreate) {
                DataResult.Failure(com.novavault.wallet.core.common.error.AppError.Unknown("disk full"))
            } else {
                created.add(name)
                DataResult.Success(CreatedWallet(walletId = created.size.toLong(), name = name, tronAddress = "TRXADDR", mnemonic = "unused"))
            }
    }

    private val service = MnemonicService(TestWordlist())

    private fun newViewModel(repo: FakeWalletRepository): CreateWalletViewModel =
        CreateWalletViewModel(repo, service, TestWordlist())

    @Test
    fun generatesTwelveWordsThenBuildsQuiz() = runTest(dispatcher) {
        val vm = newViewModel(FakeWalletRepository(service, dispatcher))
        vm.begin()
        dispatcher.scheduler.advanceUntilIdle()
        val ready = vm.state.value as CreateUiState.WordsReady
        assertEquals(12, ready.words.size)

        vm.setSavedOffline(true)
        vm.startQuiz()
        val quiz = vm.state.value as CreateUiState.Quiz
        assertEquals(4, quiz.options.size)
        assertTrue(quiz.words[quiz.checkIndex] in quiz.options)
    }

    @Test
    fun quizRequiresCorrectWordThenAdvancesToNaming() = runTest(dispatcher) {
        val vm = newViewModel(FakeWalletRepository(service, dispatcher))
        vm.begin()
        dispatcher.scheduler.advanceUntilIdle()
        vm.setSavedOffline(true)
        vm.startQuiz()

        var quiz = vm.state.value as CreateUiState.Quiz
        vm.selectOption(quiz.words[quiz.checkIndex])
        quiz = vm.state.value as CreateUiState.Quiz
        assertTrue(quiz.solved)
        vm.nextQuizStep()

        quiz = vm.state.value as CreateUiState.Quiz
        assertEquals(1, quiz.step)
        vm.selectOption(quiz.words[quiz.checkIndex])
        vm.nextQuizStep()
        assertTrue(vm.state.value is CreateUiState.Naming)
    }

    @Test
    fun wrongOptionDoesNotAdvance() = runTest(dispatcher) {
        val vm = newViewModel(FakeWalletRepository(service, dispatcher))
        vm.begin()
        dispatcher.scheduler.advanceUntilIdle()
        vm.setSavedOffline(true)
        vm.startQuiz()
        val quiz = vm.state.value as CreateUiState.Quiz
        val wrong = quiz.options.first { it != quiz.words[quiz.checkIndex] }
        vm.selectOption(wrong)
        val after = vm.state.value as CreateUiState.Quiz
        assertTrue(!after.solved)
        vm.nextQuizStep()
        assertTrue(vm.state.value is CreateUiState.Quiz)
    }

    @Test
    fun confirmCreatesWalletAndReportsDone() = runTest(dispatcher) {
        val repo = FakeWalletRepository(service, dispatcher)
        val vm = newViewModel(repo)
        vm.begin()
        dispatcher.scheduler.advanceUntilIdle()
        vm.setSavedOffline(true)
        vm.startQuiz()
        var quiz = vm.state.value as CreateUiState.Quiz
        repeat(2) {
            vm.selectOption(quiz.words[quiz.checkIndex])
            vm.nextQuizStep()
            quiz = vm.state.value as? CreateUiState.Quiz ?: return@repeat
        }
        vm.setName("Test Wallet")
        vm.confirm()
        dispatcher.scheduler.advanceUntilIdle()
        val done = vm.state.value as CreateUiState.Done
        assertEquals("Test Wallet", done.wallet.name)
        assertEquals(listOf("Test Wallet"), repo.created)
    }

    @Test
    fun repositoryFailureSurfacesErrorState() = runTest(dispatcher) {
        val repo = FakeWalletRepository(service, dispatcher).apply { failCreate = true }
        val vm = newViewModel(repo)
        vm.begin()
        dispatcher.scheduler.advanceUntilIdle()
        vm.setSavedOffline(true)
        vm.startQuiz()
        repeat(2) {
            val q = vm.state.value as CreateUiState.Quiz
            vm.selectOption(q.words[q.checkIndex])
            vm.nextQuizStep()
        }
        vm.confirm()
        dispatcher.scheduler.advanceUntilIdle()
        val error = vm.state.value as CreateUiState.Error
        assertTrue(error.message.isNotEmpty())
    }
}
