package com.novavault.wallet.feature.home

import com.novavault.wallet.core.common.model.AssetKind
import com.novavault.wallet.core.common.model.AssetRef
import com.novavault.wallet.core.common.model.BalanceSnapshot
import com.novavault.wallet.core.common.model.Chain
import com.novavault.wallet.core.common.model.DataSource
import com.novavault.wallet.core.database.model.DemoAssetDisplay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * Pure arithmetic for the combined Home headline:
 * verified reference value + user's Balance Studio portfolio value.
 */
class PortfolioAggregatorTest {

    private fun verified(symbol: String, amount: String, id: String = "$symbol-id") = BalanceSnapshot(
        asset = AssetRef(
            chain = Chain.TRON,
            id = id,
            symbol = symbol,
            name = symbol,
            decimals = 6,
            kind = if (id.endsWith("-native")) AssetKind.NATIVE else AssetKind.TOKEN,
            contractAddress = null,
            glyph = symbol.take(2),
        ),
        rawAmount = amount,
        normalizedAmount = BigDecimal(amount),
        decimalsKnown = true,
        source = DataSource.VERIFIED,
        fetchedAtMs = 0,
    )

    private fun demo(symbol: String, amount: String, price: String?, enabled: Boolean = true, sortOrder: Int = 0) =
        DemoAssetDisplay(
            id = 1,
            profileId = 1,
            symbol = symbol,
            name = symbol,
            amount = BigDecimal(amount),
            priceOverride = price?.let { BigDecimal(it) },
            glyph = symbol.take(2),
            chainId = "tron-mainnet",
            contractAddress = "T$symbol",
            enabled = enabled,
            sortOrder = sortOrder,
        )

    @Test
    fun combinedEqualsVerifiedPlusSimulated() {
        val agg = PortfolioAggregator.combine(
            verified = listOf(verified("TRX", "100")),
            demo = listOf(demo("USDT", "50", "1.0")),
            priceBySymbol = mapOf("TRX" to 0.10),
        )
        // 100 TRX x $0.10 = $10 verified; 50 USDT x $1.00 = $50 simulated
        assertEquals(0, BigDecimal("60.0000").compareTo(agg.combinedUsd))
        assertEquals(0, BigDecimal("10.0000").compareTo(agg.verifiedUsd))
        assertEquals(0, BigDecimal("50").compareTo(agg.simulatedUsd))
    }

    @Test
    fun multipleSimulatedAssetsSumIndependently() {
        val agg = PortfolioAggregator.combine(
            verified = emptyList(),
            demo = listOf(
                demo("AAA", "10", "2.50"),
                demo("BBB", "4", "0.50"),
            ),
            priceBySymbol = emptyMap(),
        )
        assertEquals(0, BigDecimal("27.000").compareTo(agg.simulatedUsd))
        assertTrue(agg.hasSimulatedContribution)
    }

    @Test
    fun unpricedEntriesContributeNothingAndNeverGetInventedValues() {
        val agg = PortfolioAggregator.combine(
            verified = listOf(verified("SOMETOKEN", "1000")),
            demo = listOf(demo("NOPRICE", "100", null)),
            priceBySymbol = emptyMap(),
        )
        assertEquals(0, BigDecimal.ZERO.compareTo(agg.verifiedUsd))
        assertEquals(0, BigDecimal.ZERO.compareTo(agg.simulatedUsd))
        assertFalse(agg.hasSimulatedContribution)
    }

    @Test
    fun orangeDotOnlyWhenSimulatedValueIsPositive() {
        val zeroValue = PortfolioAggregator.combine(
            verified = listOf(verified("TRX", "1")),
            demo = listOf(demo("USDT", "0", "1.0")),
            priceBySymbol = mapOf("TRX" to 0.1),
        )
        assertFalse(zeroValue.hasSimulatedContribution)

        val withValue = PortfolioAggregator.combine(
            verified = listOf(verified("TRX", "1")),
            demo = listOf(demo("USDT", "0.01", "1.0")),
            priceBySymbol = mapOf("TRX" to 0.1),
        )
        assertTrue(withValue.hasSimulatedContribution)
    }

    @Test
    fun hiddenAssetsAreExcludedFromListAndTotal() {
        val demoAssets = listOf(
            demo("VISIBLE", "10", "1.00", enabled = true, sortOrder = 0),
            demo("HIDDEN", "100", "9.99", enabled = false, sortOrder = 1),
        )
        val agg = PortfolioAggregator.combine(
            verified = emptyList(),
            demo = demoAssets,
            priceBySymbol = emptyMap(),
        )
        // only the enabled asset counts toward the headline
        assertEquals(0, BigDecimal("10.00").compareTo(agg.simulatedUsd))
        assertTrue(agg.hasSimulatedContribution)
        // and only the enabled asset forms the visible list
        assertEquals(listOf("VISIBLE"), PortfolioAggregator.visibleDemoAssets(demoAssets).map { it.symbol })
    }

    @Test
    fun visibleListFollowsTheManualOrder() {
        val demoAssets = listOf(
            demo("C", "1", null, sortOrder = 2),
            demo("A", "1", null, sortOrder = 0),
            demo("B", "1", null, enabled = false, sortOrder = 1),
        )
        assertEquals(
            listOf("A", "C"),
            PortfolioAggregator.visibleDemoAssets(demoAssets).map { it.symbol },
        )
    }

    @Test
    fun verifiedPriceLookupIsCaseInsensitive() {
        val agg = PortfolioAggregator.combine(
            verified = listOf(verified("trx", "10")),
            demo = emptyList(),
            priceBySymbol = mapOf("TRX" to 1.0),
        )
        assertEquals(0, BigDecimal("10.00").compareTo(agg.verifiedUsd))
    }
}
