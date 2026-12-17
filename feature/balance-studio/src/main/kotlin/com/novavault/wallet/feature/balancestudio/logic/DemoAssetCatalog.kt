package com.novavault.wallet.feature.balancestudio.logic

import com.novavault.wallet.core.database.model.DemoAssetDisplay
import java.math.BigDecimal

/**
 * Fictional demo assets. These tokens do not exist on any chain - they exist
 * purely to make the demo portfolio meaningful, and they carry no contract
 * address on purpose.
 */
object DemoAssetCatalog {

    data class Preset(val symbol: String, val name: String, val glyph: String)

    val presets = listOf(
        Preset("NUSD", "NovaUSD (fictional)", "NU"),
        Preset("TST", "TestCoin (fictional)", "TS"),
        Preset("GLD", "GoldToken (fictional)", "GL"),
        Preset("DVPN", "DemoVPN (fictional)", "DV"),
        Preset("NOVA", "NovaToken (fictional)", "NO"),
    )

    fun toDemoAsset(profileId: Long, preset: Preset): DemoAssetDisplay = DemoAssetDisplay(
        id = 0,
        profileId = profileId,
        symbol = preset.symbol,
        name = preset.name,
        amount = BigDecimal.ZERO,
        priceOverride = null,
        glyph = preset.glyph,
        chainId = "demo",
        contractAddress = null,
    )
}
