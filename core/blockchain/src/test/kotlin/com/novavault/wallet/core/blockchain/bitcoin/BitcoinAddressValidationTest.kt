package com.novavault.wallet.core.blockchain.bitcoin

import com.novavault.wallet.core.network.api.EsploraApi
import com.novavault.wallet.core.security.crypto.Base58Check
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** Bitcoin address validation: base58check (P2PKH/P2SH) + BIP-173 bech32/bech32m. */
class BitcoinAddressValidationTest {

    // Retrofit stub never called by validation tests; adapter needs no mock framework
    private val adapter = BitcoinChainAdapter(
        api = Retrofit.Builder()
            .baseUrl("http://localhost:1/")
            .client(OkHttpClient())
            .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(EsploraApi::class.java),
    )

    @Test
    fun acceptsMainnetBase58Addresses() {
        assertTrue(adapter.validateAddress("1BvBMSEYstWetqTFn5Au4m4GFg7xJaNVN2")) // P2PKH
        assertTrue(adapter.validateAddress("3J98t1WpEZ73CNmQviecrnyiWrnqRhWNLy")) // P2SH
    }

    @Test
    fun acceptsNativeSegwit() {
        assertTrue(adapter.validateAddress("bc1qw508d6qejxtdg4y5r3zarvary0c5xw7kv8f3t4")) // P2WPKH
        assertTrue(adapter.validateAddress("bc1qrp33g0q5c5txsp9arysrx4k6zdkfs4nce4xj0gdcccefvpysxf3qccfmv3")) // P2WSH
        assertTrue(adapter.validateAddress("BC1QW508D6QEJXTDG4Y5R3ZARVARY0C5XW7KV8F3T4")) // uppercase legal
    }

    @Test
    fun rejectsBrokenChecksumsAndStructures() {
        assertFalse(adapter.validateAddress("bc1qw508d6qejxtdg4y5r3zarvary0c5xw7kv8f3t5")) // bad checksum
        assertFalse(adapter.validateAddress("bc1pw508d6qejxtdg4y5r3zarvary0c5xw7km50xks5")) // witness v1 with 20-byte program (BIP-173 invalid vector)
        assertFalse(adapter.validateAddress("1BvBMSEYstWetqTFn5Au4m4GFg7xJaNVN3")) // bad base58 checksum
        assertFalse(adapter.validateAddress("2N1SP7r92ZZJvYKG2oNtzPwYnzwWTup7Fue")) // testnet P2SH prefix
        assertFalse(adapter.validateAddress("tb1qw508d6qejxtdg4y5r3zarvary0c5xw7kxpjzsx")) // testnet bech32 hrp
        assertFalse(adapter.validateAddress("12ib7dApVFvg82TXKycWBNpN8kFyiAN1d")) // truncated, checksum broken
    }

    @Test
    fun base58RawDecodeSupportsSolanaStylePubkeys() {
        // 32 x '1' = 32 zero bytes (Solana system program id)
        val zeros = Base58Check.decodeRawOrNull("11111111111111111111111111111111")
        assertEquals(32, zeros?.size)
        assertTrue(zeros?.all { it.toInt() == 0 } == true)
        assertNull(Base58Check.decodeRawOrNull("0OIl-invalid"))
        assertEquals(31, Base58Check.decodeRawOrNull("1111111111111111111111111111111")?.size) // 31 ones = 31 bytes (length is the caller's concern)
    }
}
