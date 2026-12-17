package com.novavault.wallet.core.security.crypto

/** Symmetric encryption abstraction so repositories stay testable without a device. */
interface TextCipher {
    fun encrypt(alias: String, plaintext: String): EncryptedPayload
    fun decrypt(alias: String, payload: EncryptedPayload): String
}

data class EncryptedPayload(val ivBase64: String, val ciphertextBase64: String)
