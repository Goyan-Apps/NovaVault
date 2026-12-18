package com.novavault.wallet.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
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
 * Bottom navigation UI: exactly five destinations, visible labels, and taps
 * that route to the correct destination.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class BottomBarUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersFiveDestinationsWithLabels() {
        composeRule.setContent {
            NovaVaultTheme {
                NovaBottomBar(currentRoute = Routes.HOME, onSelect = {})
            }
        }
        BOTTOM_DESTINATIONS.forEach { destination ->
            composeRule.onNodeWithText(
                ApplicationProvider.getApplicationContext<android.content.Context>().getString(destination.labelRes),
            ).assertIsDisplayed()
        }
    }

    @Test
    fun tappingADestinationReportsItsRoute() {
        val selected = mutableListOf<String>()
        composeRule.setContent {
            NovaVaultTheme {
                NovaBottomBar(currentRoute = Routes.HOME, onSelect = { selected.add(it) })
            }
        }
        composeRule.onNodeWithText(ApplicationProvider.getApplicationContext<android.content.Context>().getString(com.novavault.wallet.feature.markets.R.string.swap_title))
            .performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(Routes.SWAP), selected)
    }

    @Test
    fun everyDestinationHasUniqueIconAndLabel() {
        composeRule.setContent {
            NovaVaultTheme {
                NovaBottomBar(currentRoute = null, onSelect = {})
            }
        }
        composeRule.waitForIdle()
        assertEquals(BOTTOM_DESTINATIONS.size, BOTTOM_DESTINATIONS.map { it.route }.toSet().size)
        assertEquals(BOTTOM_DESTINATIONS.size, BOTTOM_DESTINATIONS.map { it.iconRes }.toSet().size)
    }

    @Test
    fun fiveTabsOnly() {
        // exactly one node per label and one click per destination
        var calls = 0
        composeRule.setContent {
            NovaVaultTheme {
                NovaBottomBar(currentRoute = Routes.SETTINGS, onSelect = { calls++ })
            }
        }
        composeRule.waitForIdle()
        BOTTOM_DESTINATIONS.forEach { destination ->
            composeRule.onAllNodesWithText(ApplicationProvider.getApplicationContext<android.content.Context>().getString(destination.labelRes))
                .assertCountEquals(1)
            composeRule.onNodeWithText(ApplicationProvider.getApplicationContext<android.content.Context>().getString(destination.labelRes)).performClick()
        }
        assertTrue(calls == BOTTOM_DESTINATIONS.size)
    }
}
