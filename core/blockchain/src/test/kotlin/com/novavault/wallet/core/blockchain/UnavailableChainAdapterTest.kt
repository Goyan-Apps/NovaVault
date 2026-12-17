package com.novavault.wallet.core.blockchain

import com.novavault.wallet.core.common.error.AppError
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.common.model.Chain
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnavailableChainAdapterTest {

    @Test
    fun ethereumReportsNotAvailableHonestly() = runTest {
        val adapter = UnavailableChainAdapter(Chain.ETHEREUM)
        assertTrue(adapter.networkStatus() is DataResult.Failure)
        val balances = adapter.getBalances("0xabc") as DataResult.Failure
        assertEquals(AppError.NotAvailable, balances.error)
        assertEquals(
            "This network is not available in this version yet.",
            balances.error.userMessage(),
        )
        assertTrue(!adapter.validateAddress("0xabc"))
    }
}
