package com.novavault.wallet.core.security.crypto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Ground-truth derivation vectors produced by an independent Python
 * implementation (ecdsa + pycryptodome keccak), cross-checked against the
 * canonical BIP32 test vector 1 master/child chain codes.
 */
class TronDerivationVectorTest {

    @Test
    fun keccakKnownAnswers() {
        assertEquals(KECCAK_EMPTY, Keccak.digest256(ByteArray(0)).toHex())
        assertEquals(KECCAK_ABC, Keccak.digest256("abc".toByteArray()).toHex())
    }

    @Test
    fun base58CheckKnownAnswers() {
        assertEquals("3QJmnh", Base58Check.encode(ByteArray(0)))
        assertEquals("BXvDbH", Base58Check.encode(byteArrayOf(0x01)))
        assertEquals(SAMPLE41_ADDR, Base58Check.encode(SAMPLE41_HEX.fromHex()))
        val decoded = Base58Check.decode(SAMPLE41_ADDR)
        assertEquals(SAMPLE41_HEX, decoded.toHex())
        assertNotNull(Base58Check.decodeOrNull(SAMPLE41_ADDR))
        assertEquals(null, Base58Check.decodeOrNull(SAMPLE41_ADDR.dropLast(1)))
    }

    @Test
    fun bip32Vector1MasterKeyAndChainCode() {
        val seed = "000102030405060708090a0b0c0d0e0f".fromHex()
        val (key, chain) = TronKeyDerivation.masterKey(seed)
        assertEquals("e8f32e723decf4051aefac8e2c93c9c5b214313817cdb01a1494b917c8436b35", key.toHex())
        assertEquals("873dff81c02f525623fd1fe5167eac3a55a049de3d314bb42ee227ffed37d508", chain.toHex())

        val (k0, c0) = TronKeyDerivation.childKey(key, chain, 0x80000000.toInt())
        assertEquals("edb2e14f9ee77d26dd93b4ecede8d16ed408ce149b6cd80b0715a2d911a0afea", k0.toHex())
        assertEquals("47fdacbd0f1097043b78c63c20c34ef4ed9a111d980047ad16282c7ae6236141", c0.toHex())
    }

    @Test
    fun zeroEntropySeedDerivesCanonicalAddress() {
        val seed = SEED_ZERO_HEX.fromHex()
        val address = TronKeyDerivation.addressFromSeed(seed)
        assertEquals(ADDR_ZERO, address)
        assertTrue(address.startsWith("T"))
        assertEquals(34, address.length)
        // hex payload is 0x41-prefixed and 21 bytes
        val payload = Base58Check.decode(address)
        assertEquals(21, payload.size)
        assertEquals(0x41, payload[0].toInt() and 0xFF)
        assertEquals(ADDR_ZERO_HEX, payload.toHex())
    }

    @Test
    fun fixedEntropySeedDerivesReferenceAddresses() {
        val seed = SEED_FIXED_HEX.fromHex()
        assertEquals(ADDR_FIXED_0, TronKeyDerivation.addressFromSeed(seed, accountIndex = 0, addressIndex = 0))
        assertEquals(ADDR_FIXED_1, TronKeyDerivation.addressFromSeed(seed, accountIndex = 0, addressIndex = 1))
    }

    @Test
    fun twentyFourWordSeedAccount1DerivesReferenceAddress() {
        val seed = SEED_24_HEX.fromHex()
        assertEquals(ADDR_24_ACCT1, TronKeyDerivation.addressFromSeed(seed, accountIndex = 1, addressIndex = 0))
    }

    @Test
    fun derivationIsDeterministic() {
        val seed = SEED_FIXED_HEX.fromHex()
        val a = TronKeyDerivation.addressFromSeed(seed)
        val b = TronKeyDerivation.addressFromSeed(seed)
        assertEquals(a, b)
    }

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
    private fun String.fromHex() = chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    private companion object {
        const val KECCAK_EMPTY = "c5d2460186f7233c927e7db2dcc703c0e500b653ca82273b7bfad8045d85a470"
        const val KECCAK_ABC = "4e03657aea45a94fc7d47ba826c8d667c0d1e6e33a64a036ec44f58fa12d6c45"
        const val SAMPLE41_HEX = "410102030405060708090a0b0c0d0e0f1011121314"
        const val SAMPLE41_ADDR = "TA4Y62o6YC2Zsck9rZVGTvqW1AQ7X9zTnj"
        const val SEED_ZERO_HEX =
            "5eb00bbddcf069084889a8ab9155568165f5c453ccb85e70811aaed6f6da5fc19a5ac40b389cd370d086206dec8aa6c43daea6690f20ad3d8d48b2d2ce9e38e4"
        const val ADDR_ZERO = "TKAaLkf6PEz2e4opn1pZcWHXUNBG14CLga"
        const val ADDR_ZERO_HEX = "4164df856060f4bd08e08130d52497cb1c1b24bf4c"
        const val SEED_FIXED_HEX =
            "da75d12be7dcd561b4fd2863db1bfbbd94dbe5173265c6101919b70e04e697cbece5caf0f7e254f0f565084bf753a3cf71cf3ccb9dea73f19f95211a6d599372"
        const val ADDR_FIXED_0 = "TT9dcb79ut1yh1oWQrSfGKcRzKjFw1PXQR"
        const val ADDR_FIXED_1 = "TSYf6f6knsMdmvtk8jsXgnK147oDowNFPu"
        const val SEED_24_HEX =
            "c5f0dc41dc9cdca962c9660008140327d8a7cb07deee76ecaa27e936b9837629bb8bc77b0c4f0eb272ec28a945c216bb0c112b55fc9c6719e0fd7bdc8281b302"
        const val ADDR_24_ACCT1 = "TSbyXeqbPzo3PCQt2GK2UnqYbDStMbaYDr"
    }
}
