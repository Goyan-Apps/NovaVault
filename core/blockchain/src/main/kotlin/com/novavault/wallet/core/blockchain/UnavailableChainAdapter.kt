package com.novavault.wallet.core.blockchain

import com.novavault.wallet.core.common.error.AppError
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.common.model.BalanceSnapshot
import com.novavault.wallet.core.common.model.Chain
import com.novavault.wallet.core.common.model.NetworkStatus
import com.novavault.wallet.core.common.model.TxSummary

/**
 * Placeholder adapter for chains that are declared but not implemented yet.
 * It always reports an honest NotAvailable error instead of pretending to work.
 */
class UnavailableChainAdapter(
    override val chain: Chain,
) : ChainAdapter {

    override suspend fun networkStatus(): DataResult<NetworkStatus> =
        DataResult.Failure(AppError.NotAvailable)

    override suspend fun getBalances(address: String): DataResult<List<BalanceSnapshot>> =
        DataResult.Failure(AppError.NotAvailable)

    override suspend fun getTransactions(address: String, limit: Int): DataResult<List<TxSummary>> =
        DataResult.Failure(AppError.NotAvailable)

    override fun validateAddress(address: String): Boolean = false
}
