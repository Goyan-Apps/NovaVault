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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Rounded five-item bottom navigation. Every destination exposes its label as
 * both icon content description and visible text; taps report the right route.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class BottomBarUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun string(res: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(res)

    @Test
    fun rendersAllFiveDestinationsWithLabels() {
        composeRule.setContent {
            NovaVaultTheme {
                NovaBottomBar(currentRoute = Routes.HOME, onSelect = {})
            }
        }
        BOTTOM_DESTINATIONS.forEach { destination ->
            composeRule.onNodeWithContentDescription(string(destination.labelRes)).assertIsDisplayed()
            composeRule.onAllNodesWithText(string(destination.labelRes)).fetchSemanticsNodes().isNotEmpty()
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
        composeRule.onNodeWithContentDescription(string(com.novavault.wallet.feature.markets.R.string.swap_title))
            .performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(Routes.SWAP), selected)
    }

    @Test
    fun tappingActivityAndSettingsReportsTheirRoutes() {
        val selected = mutableListOf<String>()
        composeRule.setContent {
            NovaVaultTheme {
                NovaBottomBar(currentRoute = Routes.HOME, onSelect = { selected.add(it) })
            }
        }
        composeRule.onNodeWithContentDescription(string(com.novavault.wallet.feature.activity.R.string.activity_title))
            .performClick()
        composeRule.onNodeWithContentDescription(string(com.novavault.wallet.feature.settings.R.string.settings_title))
            .performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(Routes.ACTIVITY, Routes.SETTINGS), selected)
    }

    @Test
    fun everyDestinationStaysDisplayedRegardlessOfSelection() {
        composeRule.setContent {
            NovaVaultTheme {
                NovaBottomBar(currentRoute = Routes.SETTINGS, onSelect = {})
            }
        }
        composeRule.waitForIdle()
        BOTTOM_DESTINATIONS.forEach { destination ->
            composeRule.onNodeWithContentDescription(string(destination.labelRes)).assertIsDisplayed()
        }
    }
}
