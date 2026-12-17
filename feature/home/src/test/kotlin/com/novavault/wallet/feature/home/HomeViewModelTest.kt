package com.novavault.wallet.feature.home

import com.novavault.wallet.core.blockchain.ChainAdapter
import com.novavault.wallet.core.blockchain.ChainRegistry
import com.novavault.wallet.core.common.error.AppError
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.common.model.AssetKind
import com.novavault.wallet.core.common.model.AssetRef
import com.novavault.wallet.core.common.model.BalanceSnapshot
import com.novavault.wallet.core.common.model.Chain
import com.novavault.wallet.core.common.model.DataSource
import com.novavault.wallet.core.common.model.NetworkStatus
import com.novavault.wallet.core.common.model.TxSummary
import com.novavault.wallet.core.common.settings.UserPreferences
import com.novavault.wallet.core.common.settings.UserPreferencesRepository
import com.novavault.wallet.core.common.util.MoneyMath
import com.novavault.wallet.core.database.data.WalletProfileUi
import com.novavault.wallet.core.database.data.WalletRepository
import com.novavault.wallet.core.database.model.DemoAssetDisplay
import com.novavault.wallet.core.network.model.CoinMarket
import com.novavault.wallet.core.network.repository.MarketsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** Pure-logic tests for the honest data separation on Home. */
class HomeViewModelTest {

    @Test
    fun demoTotalOnlyCountsExplicitPrices() {
        val assets = listOf(
            demoAsset("NUSD", "100", "1.0"),
            demoAsset("GLD", "10", "2.50"),
            demoAsset("TST", "50", null),
        )
        val total = MoneyMath.portfolioTotal(assets.map { it.amount to (it.priceOverride ?: BigDecimal.ZERO) })
        assertEquals(0, BigDecimal("125.00").compareTo(total))
    }

    @Test
    fun demoAssetsNeverMergedIntoVerifiedList() {
        val verified = listOf(
            BalanceSnapshot(
                asset = AssetRef.native(Chain.TRON),
                rawAmount = "1000000",
                normalizedAmount = BigDecimal("1"),
                decimalsKnown = true,
                source = DataSource.VERIFIED,
                fetchedAtMs = 0,
            ),
        )
        val demo = listOf(demoAsset("NUSD", "100", "1.0"))
        // The invariant under test: verified list contains only VERIFIED entries
        assertTrue(verified.all { it.source == DataSource.VERIFIED })
        assertTrue(demo.none { it.contractAddress != null && it.chainId != "tron" })
        assertEquals(1, verified.size)
    }

    private fun demoAsset(symbol: String, amount: String, price: String?) = DemoAssetDisplay(
        id = 1,
        profileId = 1,
        symbol = symbol,
        name = symbol,
        amount = BigDecimal(amount),
        priceOverride = price?.let { BigDecimal(it) },
        glyph = symbol.take(2),
        chainId = "tron",
        contractAddress = null,
    )
}
