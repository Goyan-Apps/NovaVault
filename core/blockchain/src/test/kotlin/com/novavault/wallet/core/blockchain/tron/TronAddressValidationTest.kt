package com.novavault.wallet.core.blockchain.tron

import com.novavault.wallet.core.security.crypto.Base58Check
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TronAddressValidationTest {

    private val adapter = TronChainAdapter(NoopTronApi, NoopMetadata)

    @Test
    fun acceptsValidBase58CheckAddress() {
        val addr = Base58Check.encode(byteArrayOf(0x41) + ByteArray(20) { it.toByte() })
        assertTrue(adapter.validateAddress(addr))
    }

    @Test
    fun acceptsKnownNileAddress() {
        // address derived from the canonical test-vector seed (verified on Nile testnet)
        assertTrue(adapter.validateAddress("TKAaLkf6PEz2e4opn1pZcWHXUNBG14CLga"))
    }

    @Test
    fun rejectsBrokenChecksum() {
        val addr = Base58Check.encode(byteArrayOf(0x41) + ByteArray(20) { it.toByte() })
        val broken = if (addr.endsWith("z")) addr.dropLast(1) + "y" else addr.dropLast(1) + "z"
        assertFalse(adapter.validateAddress(broken))
    }

    @Test
    fun rejectsWrongPrefixAndLength() {
        val payload = byteArrayOf(0x19.toByte()) + ByteArray(20) { it.toByte() }
        assertFalse(adapter.validateAddress(Base58Check.encode(payload)))
        assertFalse(adapter.validateAddress(""))
        assertFalse(adapter.validateAddress("TKAaLkf6PEz2e4opn1pZcWHXUNBG14CL")) // truncated
    }

    @Test
    fun hexBase58RoundTrip() {
        val hex = "4164df856060f4bd08e08130d52497cb1c1b24bf4c"
        val bytes = com.novavault.wallet.core.common.util.Format.hexToBytes(hex)!!
        val base58 = Base58Check.encode(bytes)
        assertEquals("TKAaLkf6PEz2e4opn1pZcWHXUNBG14CLga", base58)
        assertEquals(hex, com.novavault.wallet.core.common.util.Format.bytesToHex(Base58Check.decode(base58)))
    }
}

/** Stub API - never called by validateAddress. */
private object NoopTronApi : com.novavault.wallet.core.network.api.TronApi {
    override suspend fun account(base58Address: String) = error("unused in this test")
    override suspend fun trc20Transfers(base58Address: String, limit: Int) = error("unused in this test")
    override suspend fun transactions(base58Address: String, limit: Int) = error("unused in this test")
    override suspend fun nowBlock() = error("unused in this test")
    override suspend fun nodeInfo() = error("unused in this test")
}

/** Stub metadata - never called by validateAddress. */
private object NoopMetadata : TokenMetadataProvider {
    override suspend fun metadataForContract(contract: String): TokenMetadataProvider.TokenMetadata? = null
}
