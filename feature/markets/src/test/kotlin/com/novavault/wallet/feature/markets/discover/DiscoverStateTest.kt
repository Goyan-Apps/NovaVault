package com.novavault.wallet.feature.markets.discover

import com.novavault.wallet.core.network.model.CoinMarket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoverStateTest {

    private fun market(id: String, symbol: String, name: String) = CoinMarket(
        id = id, symbol = symbol, name = name, priceUsd = 1.0, change24hPercent = 0.0,
        marketCapRank = 1, marketCap = 100.0, sparkline = emptyList(), imageUrl = null,
    )

    @Test
    fun filteringMatchesSymbolOrNameCaseInsensitive() {
        val markets = listOf(market("tron", "TRX", "TRON"), market("bitcoin", "BTC", "Bitcoin"))
        val query = "bit"
        val filtered = markets.filter { it.name.contains(query, true) || it.symbol.contains(query, true) }
        assertEquals(listOf("bitcoin"), filtered.map { it.id })
    }

    @Test
    fun dataStateKeepsQueryAcrossRefresh() {
        val data = MarketsState.Data(markets = emptyList(), query = "trx", cachedAtMs = 42)
        val refreshed = data.copy(refreshing = true)
        assertEquals("trx", refreshed.query)
        assertTrue(refreshed.refreshing)
    }
}
