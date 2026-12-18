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
import kotlinx.coroutines.flow.StateFlow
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
 * Settings screen UI: the Appearance section must show three clearly separated
 * controls (Theme / Language / Hide balances) and changes must stick.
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
                SettingsScreen(
                    onOpenWallets = {},
                    onOpenNetwork = {},
                    onOpenSecurity = {},
                    onOpenAbout = {},
                    onOpenBalanceStudio = {},
                    onOpenIconStudio = {},
                    viewModel = SettingsViewModel(prefs, AppInfo("2.0.0", "debug")),
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun appearanceSectionsAreSeparateAndLabelled() {
        setContent()
        val res = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        listOf(
            R.string.settings_theme,
            R.string.settings_language,
            R.string.settings_hide_balances,
        ).forEach { key ->
            composeRule.onNodeWithText(res.getString(key)).assertExists()
        }
    }

    @Test
    fun selectingDarkThemePersists() {
        setContent()
        val res = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        composeRule.onNodeWithText(res.getString(R.string.settings_theme_dark)).performClick()
        composeRule.waitForIdle()
        assertEquals(ThemeMode.DARK, prefs.state.value.themeMode)
    }

    @Test
    fun selectingLanguagePersists() {
        setContent()
        val res = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        composeRule.onNodeWithText(res.getString(R.string.settings_lang_english)).performClick()
        composeRule.waitForIdle()
        assertEquals(LanguageOption.ENGLISH, prefs.state.value.language)
    }

    @Test
    fun eachControlAppearsExactlyOnceInItsOwnSection() {
        setContent()
        val res = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        // One chip per option, one label per section - the old design crammed
        // everything into one card and rendered selected chips invisible.
        // "System" legitimately appears twice: once for theme, once for language.
        listOf(
            res.getString(R.string.settings_theme_system) to 2, // theme + language
            res.getString(R.string.settings_theme_light) to 1,
            res.getString(R.string.settings_theme_dark) to 1,
            res.getString(R.string.settings_lang_english) to 1,
            res.getString(R.string.settings_theme) to 1,
            res.getString(R.string.settings_language) to 1,
            res.getString(R.string.settings_hide_balances) to 1,
        ).forEach { (text, expected) ->
            composeRule.onAllNodesWithText(text).assertCountEquals(expected)
        }
    }
}
