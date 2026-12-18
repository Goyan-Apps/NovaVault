package com.novavault.wallet.feature.balancestudio.catalog

import com.novavault.wallet.core.database.model.TronSeedCatalog
import com.novavault.wallet.core.security.crypto.Base58Check
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The seed catalog must contain REAL, verified token identities only.
 * Every contract is structurally validated; key ecosystem tokens must exist;
 * stablecoins must be identified.
 */
class TronSeedCatalogTest {

    @Test
    fun allSeedContractsAreValidTronAddresses() {
        TronSeedCatalog.entries.forEach { token ->
            val payload = Base58Check.decodeOrNull(token.contract)
            assertTrue("invalid contract ${token.contract}", payload != null && payload.size == 21 && (payload[0].toInt() and 0xFF) == 0x41)
        }
    }

    @Test
    fun contractsAreUnique() {
        assertEquals(TronSeedCatalog.entries.size, TronSeedCatalog.entries.map { it.contract }.toSet().size)
    }

    @Test
    fun keyEcosystemTokensArePresent() {
        val symbols = TronSeedCatalog.entries.map { it.symbol }.toSet()
        listOf("USDT", "USDD", "JST", "SUN", "BTT", "WIN", "USDC", "TUSD").forEach { required ->
            assertTrue("missing $required", symbols.contains(required))
        }
    }

    @Test
    fun usdtUsesTheRealMainnetContractWithSixDecimals() {
        val usdt = TronSeedCatalog.entries.first { it.symbol == "USDT" }
        assertEquals("TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t", usdt.contract)
        assertEquals(6, usdt.decimals)
        assertTrue(usdt.stablecoin)
    }

    @Test
    fun stablecoinsAreFlagged() {
        val stablecoins = TronSeedCatalog.entries.filter { it.stablecoin }.map { it.symbol }.toSet()
        assertTrue(stablecoins.containsAll(setOf("USDT", "USDD", "USDC", "TUSD", "USDJ", "USD1")))
    }

    @Test
    fun decimalsAreSaneAndMetadataPresent() {
        TronSeedCatalog.entries.forEach { token ->
            assertTrue("decimals out of range for ${token.symbol}", token.decimals in 0..30)
            assertTrue("blank symbol", token.symbol.isNotBlank())
            assertTrue("blank name for ${token.symbol}", token.name.isNotBlank())
        }
    }

    @Test
    fun seedEntitiesAreAlwaysVerified() {
        TronSeedCatalog.entries.forEach { token ->
            val entity = token.toEntity()
            assertTrue(entity.verified)
            assertEquals("seed", entity.source)
        }
    }
}
