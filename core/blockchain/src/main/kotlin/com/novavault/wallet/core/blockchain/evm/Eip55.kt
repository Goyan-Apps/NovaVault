package com.novavault.wallet.core.blockchain.evm

import com.novavault.wallet.core.security.crypto.Keccak

/**
 * EIP-55 mixed-case checksum validation for Ethereum-style addresses, plus
 * structural checks. Pure functions; no network access.
 */
object Eip55 {

    private val HEX = "0123456789abcdef".toCharArray()

    /** True for a valid 0x-prefixed 20-byte address; checksum enforced when present. */
    fun isValid(address: String): Boolean {
        if (!address.startsWith("0x") && !address.startsWith("0X")) return false
        val hex = address.substring(2)
        if (hex.length != 40) return false
        if (hex.any { Character.digit(it, 16) < 0 }) return false
        val lower = hex.lowercase()
        if (lower == hex) return true // all lowercase: no checksum to verify
        if (hex.uppercase() == hex) return true // all uppercase: also legal
        val hash = Keccak.digest256(lower.toByteArray(Charsets.US_ASCII))
        for (i in hex.indices) {
            val c = hex[i]
            val nibble = (hash[i / 2].toInt() shr (if (i % 2 == 0) 4 else 0)) and 0x0F
            val shouldBeUpper = nibble >= 8
            if (c.isLetter()) {
                if (shouldBeUpper != c.isUpperCase()) return false
            }
        }
        return true
    }

    /** Pads a 20-byte address array into a 32-byte word (left aligned for eth_call data). */
    fun padAddressTo32Bytes(address: String): String {
        val hex = address.removePrefix("0x").removePrefix("0X").lowercase()
        return hex.padStart(64, '0')
    }
}
