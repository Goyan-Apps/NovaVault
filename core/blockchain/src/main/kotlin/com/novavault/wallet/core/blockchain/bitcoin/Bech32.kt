package com.novavault.wallet.core.blockchain.bitcoin

/**
 * BIP-173 bech32/bech32m decoding and validation (self-contained). Used to
 * validate Bitcoin native segwit addresses (bc1q... / bc1p...). Pure functions.
 */
object Bech32 {

    private const val CHARSET = "qpzry9x8gf2tvdw0s3jn54khce6mua7l"
    private const val BECH32M_CONST = 0x2bc830a3

    private data class Decoded(val hrp: String, val data: List<Int>, val encodingVersion: Int)

    /** True for a valid mainnet bc1 native segwit address (P2WPKH/P2WSH/P2TR). */
    fun isValidMainnet(address: String): Boolean {
        if (!address.lowercase().startsWith("bc1")) return false // BIP-173 allows all-upper too
        val decoded = decode(address) ?: return false
        if (decoded.hrp != "bc") return false
        val witnessVersion = decoded.data.firstOrNull() ?: return false
        // only witness v0 (bech32) and v1 (bech32m, taproot) exist today
        if (witnessVersion !in 0..1) return false
        if (witnessVersion == 0 && decoded.encodingVersion != 0) return false
        if (witnessVersion == 1 && decoded.encodingVersion != 1) return false
        val program = convertBits(decoded.data.subList(1, decoded.data.size), 5, 8, false)
            ?: return false
        return when (witnessVersion) {
            0 -> program.size == 20 || program.size == 32
            else -> program.size == 32
        }
    }

    /** Decodes and checksum-verifies; returns witness data or null. */
    private fun decode(address: String): Decoded? {
        if (address.length !in 6..90) return null
        val lower = address.lowercase()
        val upper = address.uppercase()
        if (address != lower && address != upper) return null // mixed case not allowed
        val pos = lower.lastIndexOf('1')
        if (pos < 1 || pos + 7 > lower.length) return null
        val hrp = lower.substring(0, pos)
        if (hrp.any { it !in 'a'..'z' }) return null
        val dataChars = lower.substring(pos + 1)
        if (dataChars.any { CHARSET.indexOf(it) < 0 }) return null
        val data = dataChars.map { CHARSET.indexOf(it) }
        val checksumBech32 = verifyChecksum(hrp, data, 0)
        val checksumBech32m = verifyChecksum(hrp, data, 1)
        if (!checksumBech32 && !checksumBech32m) return null
        return Decoded(
            hrp = hrp,
            data = data.subList(0, data.size - 6),
            encodingVersion = if (checksumBech32m) 1 else 0,
        )
    }

    private fun polymod(values: List<Int>): Int {
        val GEN = intArrayOf(0x3b6a57b2, 0x26508e6d, 0x1ea119fa, 0x3d4233dd, 0x2a1462b3)
        var chk = 1
        for (v in values) {
            val b = chk shr 25
            chk = ((chk and 0x1ffffff) shl 5) xor v
            for (i in 0..4) {
                if ((b shr i) and 1 == 1) chk = chk xor GEN[i]
            }
        }
        return chk
    }

    private fun hrpExpand(hrp: String): List<Int> =
        hrp.map { it.code shr 5 } + listOf(0) + hrp.map { it.code and 31 }

    private fun verifyChecksum(hrp: String, data: List<Int>, encoding: Int): Boolean {
        val values = hrpExpand(hrp) + data
        val expected = if (encoding == 1) BECH32M_CONST else 1
        return polymod(values) == expected
    }

    private fun convertBits(data: List<Int>, fromBits: Int, toBits: Int, pad: Boolean): List<Int>? {
        var acc = 0
        var bits = 0
        val out = mutableListOf<Int>()
        val maxv = (1 shl toBits) - 1
        for (value in data) {
            if (value < 0 || (value shr fromBits) != 0) return null
            acc = (acc shl fromBits) or value
            bits += fromBits
            while (bits >= toBits) {
                bits -= toBits
                out.add((acc shr bits) and maxv)
            }
        }
        if (pad) {
            if (bits != 0) out.add((acc shl (toBits - bits)) and maxv)
        } else if (bits >= fromBits || ((acc shl (toBits - bits)) and maxv) != 0) {
            return null
        }
        return out
    }
}
