package com.novavault.wallet.feature.balancestudio.catalog

import com.novavault.wallet.feature.balancestudio.logic.DemoAssetCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoAssetCatalogTest {

    @Test
    fun allPresetsAreMarkedFictional() {
        assertTrue(DemoAssetCatalog.presets.all { it.name.contains("fictional") })
    }

    @Test
    fun presetsHaveUniqueSymbols() {
        assertEquals(DemoAssetCatalog.presets.size, DemoAssetCatalog.presets.map { it.symbol }.toSet().size)
    }

    @Test
    fun conversionProducesZeroAmountDemoAsset() {
        val asset = DemoAssetCatalog.toDemoAsset(profileId = 7, preset = DemoAssetCatalog.presets.first())
        assertEquals(7, asset.profileId)
        assertEquals(0, java.math.BigDecimal.ZERO.compareTo(asset.amount))
        assertEquals("demo", asset.chainId)
        assertEquals(null, asset.contractAddress)
    }
}
