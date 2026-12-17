package com.novavault.wallet.core.security.crypto

import org.bouncycastle.crypto.digests.KeccakDigest

/** Keccak-256 (pre-standard SHA3 padding) as used by TRON/Ethereum. BouncyCastle primitive. */
object Keccak {
    fun digest256(data: ByteArray): ByteArray {
        val d = KeccakDigest(256)
        d.update(data, 0, data.size)
        val out = ByteArray(d.digestSize)
        d.doFinal(out, 0)
        return out
    }
}
