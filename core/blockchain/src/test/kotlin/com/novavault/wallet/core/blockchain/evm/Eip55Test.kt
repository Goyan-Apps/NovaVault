package com.novavault.wallet.core.blockchain.evm

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** EIP-55 checksum vectors from the EIP itself. */
class Eip55Test {

    @Test
    fun acceptsEip55Vectors() {
        assertTrue(Eip55.isValid("0x5aAeb6053F3E94C9b9A09f33669435E7Ef1BeAed"))
        assertTrue(Eip55.isValid("0xfB6916095ca1df60bb79ce92CE3EA74c37c5D356"))
        assertTrue(Eip55.isValid("0xdbF03B407c01E7cD3CBea99509d93f8DDDC8C6FB"))
        assertTrue(Eip55.isValid("0xD1220A0cf47c7B9Be7A2E6BA89F429762e7b9aDb"))
    }

    @Test
    fun acceptsAllLowerOrAllUpper() {
        assertTrue(Eip55.isValid("0x5aaeb6053f3e94c9b9a09f33669435e7ef1beaed"))
        assertTrue(Eip55.isValid("0x5AAEB6053F3E94C9B9A09F33669435E7EF1BEAED"))
    }

    @Test
    fun rejectsBrokenChecksum() {
        // one wrong-case character breaks the checksum (was: eAed -> e4ed class of error)
        assertFalse(Eip55.isValid("0x5aaeb6053F3E94C9b9A09f33669435E7Ef1BeAed"))
    }

    @Test
    fun rejectsStructurallyWrongAddresses() {
        assertFalse(Eip55.isValid("0x123")) // too short
        assertFalse(Eip55.isValid("5aAeb6053F3E94C9b9A09f33669435E7Ef1BeAed")) // no 0x
        assertFalse(Eip55.isValid("0x5aAeb6053F3E94C9b9A09f33669435E7Ef1BeAeZ")) // non-hex
        assertFalse(Eip55.isValid("0x0000000000000000000000000000000000000000g"))
    }

    @Test
    fun padsAddressForCallData() {
        val padded = Eip55.padAddressTo32Bytes("0xd8dA6BF26964aF9D7eEd9e03E53415D37aA96045")
        assertTrue(padded.length == 64)
        assertTrue(padded.endsWith("d8da6bf26964af9d7eed9e03e53415d37aa96045"))
        assertTrue(padded.startsWith("000000000000000000000000"))
    }
}
