package com.novavault.wallet.feature.settings

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.novavault.wallet.core.common.model.AppInfo
import com.novavault.wallet.core.common.settings.LanguageOption
import com.novavault.wallet.core.common.settings.ThemeMode
import com.novavault.wallet.core.common.settings.UserPreferences
import com.novavault.wallet.core.common.settings.UserPreferencesRepository
import com.novavault.wallet.core.ui.theme.NovaVaultTheme
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Preferences screen UI: Theme / Language / Hide balances each live on their
 * own clearly labelled row, and changes must stick.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class SettingsScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val mainDispatcher = UnconfinedTestDispatcher()

    private class FakePrefs : UserPreferencesRepository {
        val state = MutableStateFlow(UserPreferences())
        override val preferences: Flow<UserPreferences> = state
        override val current: UserPreferences get() = state.value
        override suspend fun setThemeMode(mode: ThemeMode) { state.value = state.value.copy(themeMode = mode) }
        override suspend fun setLanguage(language: LanguageOption) { state.value = state.value.copy(language = language) }
        override suspend fun setHideBalances(hidden: Boolean) { state.value = state.value.copy(hideBalances = hidden) }
        override suspend fun setNetwork(id: String, customUrl: String?) { state.value = state.value.copy(networkId = id, customEndpointUrl = customUrl) }
        override suspend fun setIconAliasKey(key: String) { state.value = state.value.copy(iconAliasKey = key) }
        override suspend fun setAppName(name: String?) = Unit
        override suspend fun setActiveChain(chainId: String) = Unit
        override suspend fun setWatchAddress(chainId: String, address: String?) = Unit
        override suspend fun setActiveWalletId(walletId: Long?) { state.value = state.value.copy(activeWalletId = walletId) }
    }

    private val prefs = FakePrefs()

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun setContent() {
        composeRule.setContent {
            NovaVaultTheme {
                PreferencesScreen(
                    onBack = {},
                    onOpenNetwork = {},
                    viewModel = SettingsViewModel(prefs, AppInfo("2.0.0", "debug")),
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun res() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun preferenceRowsAreSeparateAndLabelled() {
        setContent()
        val res = res()
        listOf(
            R.string.settings_theme,
            R.string.settings_language,
            R.string.settings_hide_balances,
        ).forEach { key ->
            composeRule.onNodeWithText(res.getString(key)).assertIsDisplayed()
        }
    }

    @Test
    fun selectingDarkThemePersists() {
        setContent()
        val res = res()
        // open the theme dialog, then choose Dark
        composeRule.onNodeWithText(res.getString(R.string.settings_theme)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(res.getString(R.string.settings_theme_dark)).performClick()
        composeRule.waitForIdle()
        assertEquals(ThemeMode.DARK, prefs.state.value.themeMode)
    }

    @Test
    fun selectingLanguagePersists() {
        setContent()
        val res = res()
        composeRule.onNodeWithText(res.getString(R.string.settings_language)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(res.getString(R.string.settings_lang_english)).performClick()
        composeRule.waitForIdle()
        assertEquals(LanguageOption.ENGLISH, prefs.state.value.language)
    }

    @Test
    fun hideBalancesTogglePersists() {
        setContent()
        val res = res()
        composeRule.onNodeWithText(res.getString(R.string.settings_hide_balances)).performClick()
        composeRule.waitForIdle()
        assertEquals(true, prefs.state.value.hideBalances)
        composeRule.onNodeWithText(res.getString(R.string.settings_hide_balances)).performClick()
        composeRule.waitForIdle()
        assertEquals(false, prefs.state.value.hideBalances)
    }

    @Test
    fun eachRowTitleAppearsExactlyOnce() {
        setContent()
        val res = res()
        listOf(
            res.getString(R.string.settings_theme) to 1,
            res.getString(R.string.settings_language) to 1,
            res.getString(R.string.settings_hide_balances) to 1,
            res.getString(R.string.preferences_title) to 1,
        ).forEach { (text, expected) ->
            composeRule.onAllNodesWithText(text).assertCountEquals(expected)
        }
    }
}
