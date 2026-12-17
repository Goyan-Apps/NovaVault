package com.novavault.wallet.core.security.crypto

import com.novavault.wallet.core.security.wordlist.Wordlist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verified against the canonical BIP-0039 test vectors and an independent
 * Python reference implementation (hashlib/pbkdf2 + ecdsa). The expected values
 * below are ground truth, not snapshots of the implementation.
 *
 * Pure JVM: the official wordlist is loaded from the test classpath.
 */
class MnemonicServiceVectorTest {

    private class ClasspathWordlist : Wordlist {
        override val all: List<String> =
            javaClass.getResourceAsStream("/bip39_english.txt")!!
                .bufferedReader().readLines().filter { it.isNotBlank() }
        override fun contains(word: String): Boolean = all.binarySearch(word) >= 0
        override fun indexOf(word: String): Int = all.binarySearch(word)
    }

    private val service = MnemonicService(ClasspathWordlist())

    @Test
    fun wordlistHas2048WordsInCanonicalOrder() {
        val words = service.let { it }.wordlist.all
        assertEquals(2048, words.size)
        assertEquals("abandon", words[0])
        assertEquals("zoo", words[2047])
        assertEquals("ability", words[1])
        assertTrue(words.zipWithNext().all { (a, b) -> a < b })
    }

    @Test
    fun canonicalZeroEntropyMnemonic() {
        val mnemonic = service.fromEntropy(ByteArray(16))
        assertEquals(MNEMONIC_ZERO, mnemonic)
    }

    @Test
    fun bip39SeedVectorForCanonicalMnemonic() {
        val seed = service.toSeed(MNEMONIC_ZERO)
        assertEquals(SEED_ZERO_HEX, seed.toHex())
    }

    @Test
    fun fixedEntropyMnemonicAndSeedMatchReference() {
        val entropy = ENTROPY_FIXED.fromHex()
        val mnemonic = service.fromEntropy(entropy)
        assertEquals(MNEMONIC_FIXED, mnemonic)
        assertEquals(SEED_FIXED_HEX, service.toSeed(mnemonic).toHex())
    }

    @Test
    fun twentyFourWordMnemonicAndSeedMatchReference() {
        val entropy = ENTROPY_24.fromHex()
        val mnemonic = service.fromEntropy(entropy)
        assertEquals(24, mnemonic.split(" ").size)
        assertEquals(MNEMONIC_24, mnemonic)
        assertEquals(SEED_24_HEX, service.toSeed(mnemonic).toHex())
    }

    @Test
    fun generatedMnemonicsValidate() {
        repeat(8) {
            val m = service.generate(128)
            assertTrue(service.validate(m).valid)
        }
        repeat(4) {
            val m = service.generate(256)
            assertEquals(24, m.split(" ").size)
            assertTrue(service.validate(m).valid)
        }
    }

    @Test
    fun validationAcceptsCanonicalMnemonics() {
        assertTrue(service.validate(MNEMONIC_ZERO).valid)
        assertTrue(service.validate(MNEMONIC_FIXED).valid)
        assertTrue(service.validate(MNEMONIC_24).valid)
    }

    @Test
    fun validationRejectsBadInputs() {
        assertEquals(
            MnemonicErrorKind.TOO_FEW_WORDS,
            service.validate("abandon abandon").errorKind,
        )
        assertEquals(
            MnemonicErrorKind.UNKNOWN_WORD,
            service.validate(MNEMONIC_ZERO.replace("about", "notaWord")).errorKind,
        )
        // reorder words (last word moved to front) -> checksum fails
        val swapped = MNEMONIC_ZERO.split(" ").toTypedArray()
        val last = swapped[swapped.size - 1]
        System.arraycopy(swapped, 0, swapped, 1, swapped.size - 1)
        swapped[0] = last
        assertEquals(
            MnemonicErrorKind.BAD_CHECKSUM,
            service.validate(swapped.joinToString(" ")).errorKind,
        )
        assertFalse(service.validate("").valid)
    }

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
    private fun String.fromHex() = chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    private companion object {
        const val MNEMONIC_ZERO =
            "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about"
        const val SEED_ZERO_HEX =
            "5eb00bbddcf069084889a8ab9155568165f5c453ccb85e70811aaed6f6da5fc19a5ac40b389cd370d086206dec8aa6c43daea6690f20ad3d8d48b2d2ce9e38e4"
        const val ENTROPY_FIXED = "3094ab290294f61d8baef4697e262b97"
        const val MNEMONIC_FIXED = "correct pipe ski ahead exhaust attract concert teach harvest van memory congress"
        const val SEED_FIXED_HEX =
            "da75d12be7dcd561b4fd2863db1bfbbd94dbe5173265c6101919b70e04e697cbece5caf0f7e254f0f565084bf753a3cf71cf3ccb9dea73f19f95211a6d599372"
        const val ENTROPY_24 =
            "afc4e52aa30f7e0680625249c9461edf486e2bdd5d0f59e33f37924f9e71f73e"
        const val MNEMONIC_24 =
            "quit cheese enjoy ecology wave addict account engage endorse enforce marble salon manage bicycle install peanut fly boring social cause wheat decline table shoe"
        const val SEED_24_HEX =
            "c5f0dc41dc9cdca962c9660008140327d8a7cb07deee76ecaa27e936b9837629bb8bc77b0c4f0eb272ec28a945c216bb0c112b55fc9c6719e0fd7bdc8281b302"
    }
}
