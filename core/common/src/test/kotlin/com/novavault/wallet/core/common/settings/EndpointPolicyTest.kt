package com.novavault.wallet.core.common.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EndpointPolicyTest {

    @Test
    fun `known mainnet host is rejected`() {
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
    fun `resolve endpoint falls back to nile for invalid custom`() {
        val prefs = UserPreferences(endpointId = TronEndpoint.CUSTOM_ID, customEndpointUrl = "http://bad")
        assertEquals(TronEndpoint.NILE.baseUrl, prefs.resolveEndpoint().baseUrl)

        val validCustom = UserPreferences(endpointId = TronEndpoint.CUSTOM_ID, customEndpointUrl = "https://my-node.example:8090/")
        assertEquals("https://my-node.example:8090", validCustom.resolveEndpoint().baseUrl)

        assertEquals(TronEndpoint.SHASTA.baseUrl, UserPreferences(endpointId = "shasta").resolveEndpoint().baseUrl)
    }
}
