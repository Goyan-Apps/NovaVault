package com.novavault.wallet.core.security.crypto

import com.novavault.wallet.core.security.wordlist.Wordlist
import org.bouncycastle.crypto.digests.SHA512Digest
import org.bouncycastle.crypto.generators.PKCS5S2ParametersGenerator
import org.bouncycastle.crypto.params.KeyParameter
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton

enum class MnemonicErrorKind { TOO_FEW_WORDS, TOO_MANY_WORDS, UNKNOWN_WORD, BAD_CHECKSUM }

data class MnemonicValidation(
    val valid: Boolean,
    val errorKind: MnemonicErrorKind? = null,
    val detail: String? = null,
)

/**
 * BIP-0039 mnemonic generation and validation built on BouncyCastle primitives
 * (SHA-256/SHA-512, PBKDF2-HMAC-SHA512) and a platform [SecureRandom].
 * No cryptography is hand-rolled; the standard word list and checksum rules are applied.
 */
@Singleton
class MnemonicService @Inject constructor(
    val wordlist: Wordlist,
) {

    private val secureRandom = SecureRandom()

    /** Generates a BIP39 mnemonic of 12 (128 bits) or 24 (256 bits) words. */
    fun generate(strengthBits: Int = 128): String {
        require(strengthBits in listOf(128, 256)) { "Only 128/256-bit mnemonics are supported" }
        val entropy = ByteArray(strengthBits / 8)
        secureRandom.nextBytes(entropy)
        return fromEntropy(entropy)
    }

    fun fromEntropy(entropy: ByteArray): String {
        val words = wordlist.all
        val bits = entropy.toBits()
        val hashBits = sha256(entropy).toBits().take(entropy.size * 8 / 32)
        val allBits = bits + hashBits
        val count = allBits.length / 11
        return (0 until count).joinToString(" ") { i ->
            words[allBits.substring(i * 11, (i + 1) * 11).toInt(2)]
        }
    }

    fun validate(mnemonic: String): MnemonicValidation {
        val words = mnemonic.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.size < 12) {
            return MnemonicValidation(false, MnemonicErrorKind.TOO_FEW_WORDS, "${words.size} words")
        }
        if (words.size !in listOf(12, 15, 18, 21, 24)) {
            return MnemonicValidation(false, MnemonicErrorKind.TOO_MANY_WORDS, "${words.size} words")
        }
        val list = wordlist.all
        val indices = IntArray(words.size)
        for ((i, w) in words.withIndex()) {
            val idx = list.binarySearch(w)
            if (idx < 0) {
                return MnemonicValidation(false, MnemonicErrorKind.UNKNOWN_WORD, w)
            }
            indices[i] = idx
        }
        val bits = indices.joinToString("") { Integer.toBinaryString(it).padStart(11, '0') }
        val entBits = bits.length * 32 / 33
        val entropy = run {
            val buf = ByteArray(entBits / 8)
            var raw = java.math.BigInteger(bits.substring(0, entBits), 2).toByteArray()
            if (raw.size > buf.size && raw[0] == 0.toByte()) raw = raw.copyOfRange(1, raw.size)
            raw.copyInto(buf, buf.size - raw.size)
            buf
        }
        val expected = sha256(entropy).toBits().take(bits.length - entBits)
        return if (bits.substring(entBits) == expected) {
            MnemonicValidation(true)
        } else {
            MnemonicValidation(false, MnemonicErrorKind.BAD_CHECKSUM)
        }
    }

    /** BIP39 seed: PBKDF2-HMAC-SHA512, 2048 iterations, salt "mnemonic"+passphrase. */
    fun toSeed(mnemonic: String, passphrase: String = ""): ByteArray {
        val norm = mnemonic.trim().lowercase().split(Regex("\\s+")).joinToString(" ")
        val gen = PKCS5S2ParametersGenerator(SHA512Digest())
        gen.init(norm.toByteArray(Charsets.UTF_8), ("mnemonic" + passphrase).toByteArray(Charsets.UTF_8), 2048)
        return (gen.generateDerivedMacParameters(512) as KeyParameter).key
    }

    private fun ByteArray.toBits(): String =
        joinToString("") { Integer.toBinaryString(it.toInt() and 0xFF).padStart(8, '0') }

    private fun sha256(data: ByteArray): ByteArray =
        java.security.MessageDigest.getInstance("SHA-256").digest(data)
}
