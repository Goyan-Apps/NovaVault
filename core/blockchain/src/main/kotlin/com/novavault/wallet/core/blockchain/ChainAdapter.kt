package com.novavault.wallet.core.blockchain

import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.common.model.BalanceSnapshot
import com.novavault.wallet.core.common.model.Chain
import com.novavault.wallet.core.common.model.NetworkStatus
import com.novavault.wallet.core.common.model.TxSummary

/**
 * Provider-independent blockchain abstraction. Implementations fetch verified
 * data only; adapters for new chains (Ethereum, BNB Chain, Polygon, Solana) plug
 * in here without touching feature modules.
 */
interface ChainAdapter {
    val chain: Chain

    /** Live reachability probe against the configured endpoint. */
    suspend fun networkStatus(): DataResult<NetworkStatus>

    /** Native + token balances for a base58/hex address on this chain. */
    suspend fun getBalances(address: String): DataResult<List<BalanceSnapshot>>

    /** Recent confirmed transactions. No pending state is ever fabricated. */
    suspend fun getTransactions(address: String, limit: Int = 20): DataResult<List<TxSummary>>

    /** Structural address validation (checksum etc). */
    fun validateAddress(address: String): Boolean
}
