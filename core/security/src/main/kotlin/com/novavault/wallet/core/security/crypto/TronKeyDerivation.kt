package com.novavault.wallet.core.security.crypto

import org.bouncycastle.asn1.sec.SECNamedCurves
import org.bouncycastle.crypto.macs.HMac
import org.bouncycastle.crypto.digests.SHA512Digest
import org.bouncycastle.crypto.params.ECDomainParameters
import java.math.BigInteger

/**
 * Deterministic TRON address derivation from a BIP39 seed.
 *
 * Path: m / 44' / 195' / account' / 0 / addressIndex
 *  - BIP32 master key + CKDpriv (hardened and non-hardened) per the BIP32 spec,
 *    using BouncyCastle HMAC-SHA512 and secp256k1 EC arithmetic.
 *  - Address = Base58Check(0x41 ++ Keccak256(pubkey)[12..32]).
 *
 * Every step is the published standard; primitives come from BouncyCastle.
 */
object TronKeyDerivation {

    private const val HARDENED = 0x80000000.toInt()
    private val CURVE = SECNamedCurves.getByName("secp256k1").let {
        ECDomainParameters(it.curve, it.g, it.n, it.h)
    }
    private val N: BigInteger = CURVE.n

    /** Returns the Base58 TRON address for the given seed and derivation indices. */
    fun addressFromSeed(
        seed: ByteArray,
        accountIndex: Int = 0,
        addressIndex: Int = 0,
    ): String = Base58Check.encode(payloadFromSeed(seed, accountIndex, addressIndex))

    /** Returns the 21-byte address payload (0x41 prefix + 20-byte hash). */
    fun addressBytesFromSeed(seed: ByteArray, accountIndex: Int = 0, addressIndex: Int = 0): ByteArray =
        payloadFromSeed(seed, accountIndex, addressIndex)

    /** Full derivation returning the 21-byte payload directly. */
    fun payloadFromSeed(seed: ByteArray, accountIndex: Int = 0, addressIndex: Int = 0): ByteArray {
        val (priv, _) = derivePrivate(seed, accountIndex, addressIndex)
        val pub = compressedPublicKey(priv)
        val hash = Keccak.digest256(pub.copyOfRange(1, pub.size))
        return byteArrayOf(0x41.toByte()) + hash.copyOfRange(hash.size - 20, hash.size)
    }

    fun derivePrivate(seed: ByteArray, accountIndex: Int, addressIndex: Int): Pair<ByteArray, ByteArray> {
        var (key, chain) = masterKey(seed)
        for (index in intArrayOf(44 or HARDENED, 195 or HARDENED, accountIndex or HARDENED, 0, addressIndex)) {
            val (k, c) = childKey(key, chain, index)
            key = k
            chain = c
        }
        return key to chain
    }

    fun masterKey(seed: ByteArray): Pair<ByteArray, ByteArray> {
        val mac = HMac(SHA512Digest())
        mac.init(org.bouncycastle.crypto.params.KeyParameter("Bitcoin seed".toByteArray()))
        mac.update(seed, 0, seed.size)
        val out = ByteArray(mac.macSize)
        mac.doFinal(out, 0)
        return out.copyOfRange(0, 32) to out.copyOfRange(32, 64)
    }

    fun childKey(parentKey: ByteArray, parentChain: ByteArray, index: Int): Pair<ByteArray, ByteArray> {
        val data = if ((index and HARDENED) != 0) {
            ByteArray(1) + parentKey + intToBytes(index)
        } else {
            compressedPublicKey(parentKey) + intToBytes(index)
        }
        val mac = HMac(SHA512Digest())
        mac.init(org.bouncycastle.crypto.params.KeyParameter(parentChain))
        mac.update(data, 0, data.size)
        val out = ByteArray(mac.macSize)
        mac.doFinal(out, 0)
        val il = BigInteger(1, out.copyOfRange(0, 32))
        require(il < N) { "Invalid child key (IL >= n)" }
        val k = il.add(BigInteger(1, parentKey)).mod(N)
        require(k.signum() != 0) { "Invalid child key (zero)" }
        return fixed32(k) to out.copyOfRange(32, 64)
    }

    fun compressedPublicKey(privateKey: ByteArray): ByteArray {
        val priv = BigInteger(1, privateKey)
        val point = CURVE.g.multiply(priv).normalize()
        return point.getEncoded(true)
    }

    private fun intToBytes(i: Int): ByteArray = byteArrayOf(
        (i ushr 24).toByte(), (i ushr 16).toByte(), (i ushr 8).toByte(), i.toByte(),
    )

    private fun fixed32(v: BigInteger): ByteArray = leftPad32(v.toByteArray())

    /** Strips a BigInteger sign byte if present and left-pads to 32 bytes. */
    fun leftPad32(raw: ByteArray): ByteArray {
        var body = raw
        if (body.size > 32 && body[0] == 0.toByte()) body = body.copyOfRange(1, body.size)
        require(body.size <= 32) { "Value too large for 32 bytes" }
        val out = ByteArray(32)
        body.copyInto(out, 32 - body.size)
        return out
    }
}
