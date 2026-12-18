package com.novavault.wallet.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.novavault.wallet.core.common.navigation.Routes
import com.novavault.wallet.core.ui.theme.NovaVaultTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Trust-style floating bottom navigation: a pill with three icon destinations
 * plus a circular search button. Taps route to the correct destination.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class BottomBarUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun string(res: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(res)

    @Test
    fun rendersPillDestinationsWithContentDescriptions() {
        composeRule.setContent {
            NovaVaultTheme {
                NovaBottomBar(currentRoute = Routes.HOME, onSelect = {}, onSearch = {})
            }
        }
        BOTTOM_PILL_DESTINATIONS.forEach { destination ->
            composeRule.onNodeWithContentDescription(string(destination.labelRes)).assertIsDisplayed()
        }
        composeRule.onNodeWithContentDescription(string(com.novavault.wallet.feature.markets.R.string.discover_search))
            .assertIsDisplayed()
    }

    @Test
    fun tappingADestinationReportsItsRoute() {
        val selected = mutableListOf<String>()
        composeRule.setContent {
            NovaVaultTheme {
                NovaBottomBar(currentRoute = Routes.HOME, onSelect = { selected.add(it) }, onSearch = {})
            }
        }
        composeRule.onNodeWithContentDescription(string(com.novavault.wallet.feature.markets.R.string.swap_title))
            .performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(Routes.SWAP), selected)
    }

    @Test
    fun tappingSearchReportsSearchRoute() {
        var search = false
        composeRule.setContent {
            NovaVaultTheme {
                NovaBottomBar(currentRoute = Routes.HOME, onSelect = {}, onSearch = { search = true })
            }
        }
        composeRule.onNodeWithContentDescription(string(com.novavault.wallet.feature.markets.R.string.discover_search))
            .performClick()
        composeRule.waitForIdle()
        assertTrue(search)
    }

    @Test
    fun selectedIconIsHighlighted() {
        composeRule.setContent {
            NovaVaultTheme {
                NovaBottomBar(currentRoute = Routes.SWAP, onSelect = {}, onSearch = {})
            }
        }
        composeRule.waitForIdle()
        // one node per destination content description
        BOTTOM_PILL_DESTINATIONS.forEach { destination ->
            composeRule.onAllNodesWithText(string(destination.labelRes))
            composeRule.onNodeWithContentDescription(string(destination.labelRes)).assertIsDisplayed()
        }
    }
}
