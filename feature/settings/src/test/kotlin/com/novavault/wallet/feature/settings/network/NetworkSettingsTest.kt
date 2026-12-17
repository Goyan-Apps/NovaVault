package com.novavault.wallet.feature.settings.network

import com.novavault.wallet.core.common.settings.EndpointPolicy
import com.novavault.wallet.core.common.settings.TronEndpoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkSettingsTest {

    @Test
    fun presetsAreTestnetOnly() {
        TronEndpoint.presets.forEach { endpoint ->
            assertFalse(EndpointPolicy.isKnownMainnet(endpoint.baseUrl))
            assertTrue(EndpointPolicy.looksValid(endpoint.baseUrl))
        }
    }

    @Test
    fun mainnetBlocked() {
        val url = "https://api.trongrid.io"
        assertTrue(EndpointPolicy.isKnownMainnet(url))
        val allowed = EndpointPolicy.looksValid(url) && !EndpointPolicy.isKnownMainnet(url)
        assertFalse(allowed)
    }

    @Test
    fun customUrlValidationRules() {
        assertTrue(EndpointPolicy.looksValid("https://192.168.1.10:8090"))
        assertFalse(EndpointPolicy.looksValid("ftp://node"))
        assertFalse(EndpointPolicy.looksValid("https://"))
    }
}
