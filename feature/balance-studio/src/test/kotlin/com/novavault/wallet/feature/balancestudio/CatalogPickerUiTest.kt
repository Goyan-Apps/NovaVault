package com.novavault.wallet.feature.balancestudio

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.novavault.wallet.core.database.model.CatalogToken
import com.novavault.wallet.core.ui.theme.NovaVaultTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Balance Studio catalog picker UI: real token identities with verified /
 * unverified pills, stablecoin category chips, and working selection.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class CatalogPickerUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val usdt = CatalogToken(
        contract = "TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t",
        symbol = "USDT",
        name = "Tether USD",
        decimals = 6,
        logoUrl = null,
        verified = true,
        stablecoin = true,
        holdersCount = 76_994_117,
        source = CatalogToken.Source.SEED,
    )

    private val mystery = CatalogToken(
        contract = "TLa2f6VPqDgRE67v1736s7bJ8Ray5wYjU7",
        symbol = "WIN",
        name = "WINkLink",
        decimals = 6,
        logoUrl = null,
        verified = false,
        stablecoin = false,
        holdersCount = 811_935,
        source = CatalogToken.Source.TRONSCAN,
    )

    private fun state(entries: List<CatalogToken>) = CatalogUiState(
        loading = false,
        entries = entries,
        canLoadMore = false,
        lastRefreshAtMs = null,
    )

    @Test
    fun rendersSearchCategoryChipsAndTokens() {
        composeRule.setContent {
            NovaVaultTheme {
                CatalogPickerDialog(
                    state = state(listOf(usdt, mystery)),
                    onDismiss = {},
                    onQueryChange = {},
                    onStablecoinsOnly = {},
                    onLoadMore = {},
                    onRefresh = {},
                    onPick = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("USDT").assertIsDisplayed()
        composeRule.onNodeWithText("Tether USD").assertIsDisplayed()
        composeRule.onNodeWithText("WIN").assertIsDisplayed()
        composeRule.onNodeWithText("Verified").assertIsDisplayed()
        composeRule.onNodeWithText("Unverified").assertIsDisplayed()
        composeRule.onNodeWithText("Stablecoin").assertIsDisplayed()
        composeRule.onNodeWithText("76M holders").assertIsDisplayed()
    }

    @Test
    fun pickingATokenReturnsIt() {
        val picked = mutableListOf<CatalogToken>()
        composeRule.setContent {
            NovaVaultTheme {
                CatalogPickerDialog(
                    state = state(listOf(usdt, mystery)),
                    onDismiss = {},
                    onQueryChange = {},
                    onStablecoinsOnly = {},
                    onLoadMore = {},
                    onRefresh = {},
                    onPick = { picked.add(it) },
                )
            }
        }
        composeRule.onNodeWithText("Tether USD").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(usdt), picked)
    }
}
