package com.novavault.wallet.core.common.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EndpointPolicyTest {

    @Test
    fun `known mainnet host is detected`() {
        assertTrue(EndpointPolicy.isKnownMainnet("https://api.trongrid.io/v1/accounts"))
        assertFalse(EndpointPolicy.isKnownMainnet("https://nile.trongrid.io/v1/accounts"))
        assertFalse(EndpointPolicy.isKnownMainnet("https://api.shasta.trongrid.io"))
    }

    @Test
    fun `valid endpoints are https with host`() {
        assertTrue(EndpointPolicy.looksValid("https://nile.trongrid.io"))
        assertTrue(EndpointPolicy.looksValid("https://127.0.0.1:8090"))
        assertFalse(EndpointPolicy.looksValid("http://nile.trongrid.io"))
        assertFalse(EndpointPolicy.looksValid("nile.trongrid.io"))
        assertFalse(EndpointPolicy.looksValid("https://"))
    }

    @Test
    fun `normalize strips trailing slash`() {
        assertEquals("https://nile.trongrid.io", EndpointPolicy.normalize("https://nile.trongrid.io/"))
        assertEquals("https://nile.trongrid.io", EndpointPolicy.normalize("  https://nile.trongrid.io///"))
    }

    @Test
    fun `presets cover mainnet and both testnets`() {
        assertEquals(
            listOf(TronNetwork.MAINNET_ID, TronNetwork.NILE_ID, TronNetwork.SHASTA_ID),
            TronNetwork.presets.map { it.id },
        )
    }

    @Test
    fun `mainnet preset is strictly read only`() {
        assertTrue(TronNetwork.MAINNET.readOnly)
        assertTrue(TronNetwork.MAINNET.isMainnet)
        assertFalse(TronNetwork.NILE.readOnly)
        assertFalse(TronNetwork.SHASTA.readOnly)
    }

    @Test
    fun `resolve network falls back to nile for invalid custom`() {
        val prefs = UserPreferences(networkId = TronNetwork.CUSTOM_ID, customEndpointUrl = "http://bad")
        assertEquals(TronNetwork.NILE.baseUrl, prefs.resolveNetwork().baseUrl)

        val validCustom = UserPreferences(networkId = TronNetwork.CUSTOM_ID, customEndpointUrl = "https://my-node.example:8090/")
        assertEquals("https://my-node.example:8090", validCustom.resolveNetwork().baseUrl)
        assertFalse(validCustom.resolveNetwork().isMainnet)

        assertEquals(TronNetwork.SHASTA.baseUrl, UserPreferences(networkId = "shasta").resolveNetwork().baseUrl)
    }

    @Test
    fun `mainnet host cannot be smuggled in as custom endpoint`() {
        val prefs = UserPreferences(
            networkId = TronNetwork.CUSTOM_ID,
            customEndpointUrl = "https://api.trongrid.io",
        )
        // resolveNetwork must refuse and fall back to the safe testnet default
        assertEquals(TronNetwork.NILE.baseUrl, prefs.resolveNetwork().baseUrl)
    }

    @Test
    fun `legacy endpoint ids still resolve`() {
        // installs from v1 stored "nile"/"shasta" in the same key
        assertEquals(TronNetwork.NILE.baseUrl, UserPreferences(networkId = "nile").resolveNetwork().baseUrl)
    }
}
