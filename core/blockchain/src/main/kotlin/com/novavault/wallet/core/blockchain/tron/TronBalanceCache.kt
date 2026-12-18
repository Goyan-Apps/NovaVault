package com.novavault.wallet.core.blockchain.tron

import com.novavault.wallet.core.common.model.BalanceSnapshot
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * In-memory balance cache, strictly scoped by network id. Entries from one
 * network can never be served for another network, and a network switch
 * invalidates everything. Verified blockchain data only - demo data never
 * enters this cache.
 */
@Singleton
class TronBalanceCache @Inject constructor() {

    data class Entry(
        val networkId: String,
        val address: String,
        val balances: List<BalanceSnapshot>,
        val fetchedAtMs: Long,
    )

    private val entries = ConcurrentHashMap<String, Entry>()

    private fun key(networkId: String, address: String) = "$networkId|$address"

    fun put(networkId: String, address: String, balances: List<BalanceSnapshot>, nowMs: Long) {
        entries[key(networkId, address)] = Entry(networkId, address, balances, nowMs)
    }

    /** Returns the cached entry only if it belongs to [networkId] and is younger than [ttlMs]. */
    fun get(networkId: String, address: String, ttlMs: Long, nowMs: Long): Entry? {
        val entry = entries[key(networkId, address)] ?: return null
        if (entry.networkId != networkId) return null
        if (nowMs - entry.fetchedAtMs > ttlMs) return null
        return entry
    }

    /** Cache age (ms) for a network-scoped entry, or null. Used for honest labels. */
    fun ageOf(networkId: String, address: String, nowMs: Long): Long? {
        val entry = entries[key(networkId, address)] ?: return null
        if (entry.networkId != networkId) return null
        return nowMs - entry.fetchedAtMs
    }

    fun clearNetwork(networkId: String) {
        entries.keys.removeAll { it.startsWith("$networkId|") }
    }

    fun clearAll() {
        entries.clear()
    }
}
