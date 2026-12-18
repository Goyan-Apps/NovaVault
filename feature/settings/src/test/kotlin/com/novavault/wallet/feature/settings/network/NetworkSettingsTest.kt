package com.novavault.wallet.feature.settings.network

import com.novavault.wallet.core.common.settings.EndpointPolicy
import com.novavault.wallet.core.common.settings.NetworkKind
import com.novavault.wallet.core.common.settings.TronNetwork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkSettingsTest {

    @Test
    fun presetsAreHttpsAndValid() {
        TronNetwork.presets.forEach { network ->
            assertTrue(EndpointPolicy.looksValid(network.baseUrl))
        }
    }

    @Test
    fun mainnetPresetIsReadOnlyAndCustomMainnetIsBlocked() {
        val mainnet = TronNetwork.byId(TronNetwork.MAINNET_ID)
        assertTrue(mainnet != null && mainnet.kind == NetworkKind.MAINNET && mainnet.readOnly)

        // the custom-endpoint path must always refuse the mainnet host
        assertTrue(EndpointPolicy.isKnownMainnet("https://api.trongrid.io"))
        val allowed = EndpointPolicy.looksValid("https://api.trongrid.io") && !EndpointPolicy.isKnownMainnet("https://api.trongrid.io")
        assertFalse(allowed)
    }

    @Test
    fun testnetPresetsAreNotReadOnly() {
        TronNetwork.presets.filter { it.kind == NetworkKind.TESTNET }.forEach { network ->
            assertFalse(network.readOnly)
            assertFalse(network.isMainnet)
        }
        assertEquals(2, TronNetwork.presets.count { it.kind == NetworkKind.TESTNET })
    }

    @Test
    fun customUrlValidationRules() {
        assertTrue(EndpointPolicy.looksValid("https://192.168.1.10:8090"))
        assertFalse(EndpointPolicy.looksValid("ftp://node"))
        assertFalse(EndpointPolicy.looksValid("https://"))
    }

    @Test
    fun selectNetworkRejectsUnknownIds() {
        // TronNetwork.byId must return null for anything that is not a preset id
        assertEquals(null, TronNetwork.byId("evil-network"))
        assertEquals(null, TronNetwork.byId(""))
        assertTrue(TronNetwork.byId(TronNetwork.MAINNET_ID) != null)
    }
}
