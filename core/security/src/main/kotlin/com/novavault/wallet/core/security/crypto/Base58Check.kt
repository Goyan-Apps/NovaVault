package com.novavault.wallet.core.security.crypto

import java.security.MessageDigest

/**
 * Base58 + double-SHA256 checksum encoding (Bitcoin/TRON style).
 * Pure encoding; checksum is standard SHA-256d from the platform JCA.
 */
object Base58Check {

    private const val ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"

    fun encode(payload: ByteArray): String {
        val checksum = sha256d(payload).copyOfRange(0, 4)
        val bytes = payload + checksum
        var n = java.math.BigInteger(1, bytes)
        val out = StringBuilder()
        while (n.signum() > 0) {
            val rem = n.divideAndRemainder(java.math.BigInteger.valueOf(58))
            n = rem[0]
            out.append(ALPHABET[rem[1].toInt()])
        }
        val encoded = out.reverse().toString()
        var prefix = ""
        for (b in bytes) {
            if (b.toInt() == 0) prefix += "1" else break
        }
        return prefix + encoded
    }

    fun decodeOrNull(encoded: String): ByteArray? = runCatching {
        decode(encoded)
    }.getOrNull()

    /**
     * Raw base58 decode WITHOUT checksum validation - used by chains whose
     * addresses carry no checksum (Solana ed25519 pubkeys). Returns null when
     * the string contains characters outside the base58 alphabet.
     */
    fun decodeRawOrNull(encoded: String): ByteArray? {
        if (encoded.isEmpty()) return null
        for (c in encoded) {
            if (ALPHABET.indexOf(c) < 0) return null
        }
        var n = java.math.BigInteger.ZERO
        for (c in encoded) {
            n = n.multiply(java.math.BigInteger.valueOf(58)).add(java.math.BigInteger.valueOf(ALPHABET.indexOf(c).toLong()))
        }
        val bytes = n.toByteArray()
        // BigInteger.toByteArray() adds a leading 0 sign byte; strip it
        val stripped = when {
            n.signum() == 0 -> ByteArray(0)
            bytes[0].toInt() == 0 -> bytes.copyOfRange(1, bytes.size)
            else -> bytes
        }
        val leadingZeros = encoded.takeWhile { it == '1' }.length
        val result = ByteArray(leadingZeros + stripped.size)
        stripped.copyInto(result, leadingZeros)
        return result
    }

    fun decode(encoded: String): ByteArray {
        var n = java.math.BigInteger.ZERO
        for (c in encoded) {
            val idx = ALPHABET.indexOf(c)
            require(idx >= 0) { "Invalid base58 character: '$c'" }
            n = n.multiply(java.math.BigInteger.valueOf(58)).add(java.math.BigInteger.valueOf(idx.toLong()))
        }
        val leadingZeros = encoded.takeWhile { it == '1' }.length
        var raw = n.toByteArray()
        raw = if (raw.size > 1 && raw[0].toInt() == 0) raw.copyOfRange(1, raw.size) else raw
        val bytes = ByteArray(leadingZeros + raw.size)
        raw.copyInto(bytes, leadingZeros)
        require(bytes.size > 4) { "Too short" }
        val body = bytes.copyOfRange(0, bytes.size - 4)
        val checksum = bytes.copyOfRange(bytes.size - 4, bytes.size)
        require(checksum.contentEquals(sha256d(body).copyOfRange(0, 4))) { "Base58 checksum mismatch" }
        return body
    }

    private fun sha256d(data: ByteArray): ByteArray {
        val d = MessageDigest.getInstance("SHA-256")
        return d.digest(d.digest(data))
    }
}
