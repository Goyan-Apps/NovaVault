package com.novavault.wallet.core.blockchain.tron

import com.novavault.wallet.core.common.error.AppError
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.common.model.DataSource
import com.novavault.wallet.core.common.model.TxDirection
import com.novavault.wallet.core.network.api.TronApi
import com.novavault.wallet.core.network.dto.NowBlock
import com.novavault.wallet.core.network.dto.NowBlockHeader
import com.novavault.wallet.core.network.dto.NowBlockRaw
import com.novavault.wallet.core.network.dto.TronAccount
import com.novavault.wallet.core.network.dto.TronAccountEnvelope
import com.novavault.wallet.core.network.dto.TronContractEntry
import com.novavault.wallet.core.network.dto.TronContractParameter
import com.novavault.wallet.core.network.dto.TronContractValue
import com.novavault.wallet.core.network.dto.TronRawData
import com.novavault.wallet.core.network.dto.TronTx
import com.novavault.wallet.core.network.dto.TronTxEnvelope
import com.novavault.wallet.core.network.dto.TronTxRet
import com.novavault.wallet.core.network.dto.Trc20TokenInfo
import com.novavault.wallet.core.network.dto.Trc20Transfer
import com.novavault.wallet.core.network.dto.Trc20TransferEnvelope
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * Parser-level adapter tests with realistic fixtures. MockWebServer transport
 * tests live in core:network; here we validate business mapping precisely.
 */
class TronChainAdapterTest {

    private val api = FakeTronApi()
    private val metadata = MutableMetadataProvider()
    private val adapter = TronChainAdapter(api, metadata)

    private val addr = "TKAaLkf6PEz2e4opn1pZcWHXUNBG14CLga"
    private val addrHex = "4164df856060f4bd08e08130d52497cb1c1b24bf4c"
    private val otherHex = "410b9c94d4181e37535092aaa9d7f70afdbd1c499d"

    @Test
    fun networkStatusFromLiveBlock() = runTest {
        api.nowBlockResponse = NowBlock(
            blockID = "000000000463993f5a2288d7ecaa4ea0222fdbb7897fb0175ba8be69c767246f",
            block_header = NowBlockHeader(raw_data = NowBlockRaw(number = 73_636_159, timestamp = 1L)),
        )
        val status = (adapter.networkStatus() as DataResult.Success).data
        assertTrue(status.isReachable)
        assertEquals(73_636_159L, status.latestBlockHeight)
    }

    @Test
    fun networkStatusWhenUnreachable() = runTest {
        api.failNext = IOException("offline")
        val result = adapter.networkStatus()
        assertTrue(result is DataResult.Failure)
        assertTrue((result as DataResult.Failure).error.userMessage().isNotEmpty())
    }

    @Test
    fun balancesMapNativeAndTrc20() = runTest {
        api.accountResponse = TronAccountEnvelope(
            data = listOf(
                TronAccount(
                    address = addrHex,
                    balance = 5_123_456L,
                    trc20 = listOf(mapOf("TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t" to "25000000")),
                ),
            ),
            success = true,
        )
        // teach adapter the token decimals via a trc20 transfer
        api.trc20Response = Trc20TransferEnvelope(
            data = listOf(
                Trc20Transfer(
                    transaction_id = "t1",
                    token_info = Trc20TokenInfo(symbol = "USDT", name = "Tether USD", decimals = 6, address = "TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t"),
                    from = addr,
                    to = "TSYf6f6knsMdmvtk8jsXgnK147oDowNFPu",
                    value = "1000000",
                    block_timestamp = 1_766_464_872_000,
                ),
            ),
            success = true,
        )
        adapter.getTransactions(addr) // warms metadata cache

        val balances = (adapter.getBalances(addr) as DataResult.Success).data
        assertEquals(2, balances.size)
        val native = balances[0]
        assertEquals("TRX", native.asset.symbol)
        assertEquals(0, native.normalizedAmount.compareTo(java.math.BigDecimal("5.123456")))
        assertEquals(DataSource.VERIFIED, native.source)
        assertTrue(native.decimalsKnown)

        val usdt = balances[1]
        assertEquals("USDT", usdt.asset.symbol)
        assertEquals(0, usdt.normalizedAmount.compareTo(java.math.BigDecimal("25")))
        assertTrue(usdt.decimalsKnown)
    }

    @Test
    fun unknownTokenKeepsRawAmountWithoutInventingDecimals() = runTest {
        // A structurally valid TRON address that no metadata source knows.
        val unknownContract = com.novavault.wallet.core.security.crypto.Base58Check.encode(
            ByteArray(21) { i -> if (i == 0) 0x41 else (0x10 + i).toByte() },
        )
        api.accountResponse = TronAccountEnvelope(
            data = listOf(
                TronAccount(
                    address = addrHex,
                    balance = 0,
                    trc20 = listOf(mapOf(unknownContract to "123456")),
                ),
            ),
            success = true,
        )
        val balances = (adapter.getBalances(addr) as DataResult.Success).data
        assertEquals(2, balances.size)
        val token = balances[1]
        assertTrue(!token.decimalsKnown)
        assertEquals("123456", token.rawAmount)
        assertEquals("TRC-20", token.asset.symbol)
    }

    @Test
    fun catalogMetadataResolvesBalancesWithoutTransferHistory() = runTest {
        // USDT balance on-chain, but NO trc20 transfer history to learn decimals from.
        api.accountResponse = TronAccountEnvelope(
            data = listOf(
                TronAccount(
                    address = addrHex,
                    balance = 0,
                    trc20 = listOf(mapOf("TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t" to "25000000")),
                ),
            ),
            success = true,
        )
        metadata.map["TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t"] = TokenMetadataProvider.TokenMetadata(
            contract = "TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t",
            symbol = "USDT",
            name = "Tether USD",
            decimals = 6,
        )
        val balances = (adapter.getBalances(addr) as DataResult.Success).data
        val usdt = balances[1]
        assertEquals("USDT", usdt.asset.symbol)
        assertEquals("Tether USD", usdt.asset.name)
        assertTrue(usdt.decimalsKnown)
        assertEquals(0, usdt.normalizedAmount.compareTo(java.math.BigDecimal("25")))
    }

    @Test
    fun malformedContractEntriesAreDropped() = runTest {
        api.accountResponse = TronAccountEnvelope(
            data = listOf(
                TronAccount(
                    address = addrHex,
                    balance = 0,
                    trc20 = listOf(mapOf("not-a-valid-address" to "100")),
                ),
            ),
            success = true,
        )
        val balances = (adapter.getBalances(addr) as DataResult.Success).data
        assertEquals(1, balances.size) // native only
    }

    @Test
    fun transactionsMergeNativeAndTrc20SortedByTime() = runTest {
        api.accountResponse = TronAccountEnvelope(success = true)
        api.trc20Response = Trc20TransferEnvelope(
            data = listOf(
                Trc20Transfer(
                    transaction_id = "trc1",
                    token_info = Trc20TokenInfo(symbol = "USDT", decimals = 6, address = "TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t"),
                    from = "TSYf6f6knsMdmvtk8jsXgnK147oDowNFPu",
                    to = addr,
                    value = "5000000",
                    block_timestamp = 1_000,
                ),
            ),
            success = true,
        )
        api.txResponse = TronTxEnvelope(
            data = listOf(
                TronTx(
                    txID = "native1",
                    block_timestamp = 2_000,
                    ret = listOf(TronTxRet(contractRet = "SUCCESS")),
                    raw_data = TronRawData(
                        contract = listOf(
                            TronContractEntry(
                                type = "TransferContract",
                                parameter = TronContractParameter(
                                    value = TronContractValue(amount = 1_000_000, owner_address = addrHex, to_address = otherHex),
                                ),
                            ),
                        ),
                    ),
                ),
            ),
            success = true,
        )
        val txs = (adapter.getTransactions(addr) as DataResult.Success).data
        assertEquals(2, txs.size)
        assertEquals("native1", txs[0].id) // newest first
        assertEquals(TxDirection.OUT, txs[0].direction)
        assertEquals("1", txs[0].amountText)
        assertEquals("Confirmed", txs[0].statusText)
        assertEquals(TxDirection.IN, txs[1].direction)
        assertEquals("USDT", txs[1].assetSymbol)
        assertEquals("5", txs[1].amountText)
    }

    @Test
    fun failedContractShowsHonestStatus() = runTest {
        api.accountResponse = TronAccountEnvelope(success = true)
        api.trc20Response = Trc20TransferEnvelope(success = true)
        api.txResponse = TronTxEnvelope(
            data = listOf(
                TronTx(
                    txID = "fail1",
                    block_timestamp = 3_000,
                    ret = listOf(TronTxRet(contractRet = "FAILED")),
                    raw_data = TronRawData(
                        contract = listOf(
                            TronContractEntry(
                                type = "TransferContract",
                                parameter = TronContractParameter(
                                    value = TronContractValue(amount = 500, owner_address = addrHex, to_address = otherHex),
                                ),
                            ),
                        ),
                    ),
                ),
            ),
            success = true,
        )
        val txs = (adapter.getTransactions(addr) as DataResult.Success).data
        assertEquals("Failed", txs[0].statusText)
    }

    @Test
    fun http429SurfacesRateLimitMessage() = runTest {
        val response = Response.error<TronAccountEnvelope>(
            429,
            "{}".toResponseBody("application/json".toMediaType()),
        )
        api.failNext = HttpException(response)
        val result = adapter.getBalances(addr)
        assertTrue(result is DataResult.Failure)
        val msg = (result as DataResult.Failure).error.userMessage()
        assertTrue(msg.contains("Rate limited"))
    }

    @Test
    fun errorEnvelopeSurfacesProviderMessage() = runTest {
        api.accountResponse = TronAccountEnvelope(success = false, error = "A valid account address is required.")
        val result = adapter.getBalances(addr)
        assertTrue(result is DataResult.Failure)
        assertTrue((result as DataResult.Failure).error.userMessage().contains("valid account"))
    }

    /** Controllable fake of the TronApi surface. */
    private class FakeTronApi : TronApi {
        var accountResponse = TronAccountEnvelope(success = true)
        var trc20Response = Trc20TransferEnvelope(success = true)
        var txResponse = TronTxEnvelope(success = true)
        var nowBlockResponse = NowBlock()
        var failNext: Throwable? = null

        /** Throws once if a failure was staged, then clears it. Otherwise returns null (callers ignore it). */
        @Suppress("UNCHECKED_CAST")
        private fun throwIfStaged() {
            val f = failNext
            failNext = null
            if (f != null) throw f
        }

        override suspend fun account(base58Address: String): TronAccountEnvelope {
            throwIfStaged()
            return accountResponse
        }

        override suspend fun trc20Transfers(base58Address: String, limit: Int): Trc20TransferEnvelope {
            throwIfStaged()
            return trc20Response
        }

        override suspend fun transactions(base58Address: String, limit: Int): TronTxEnvelope {
            throwIfStaged()
            return txResponse
        }

        override suspend fun nowBlock(): NowBlock {
            throwIfStaged()
            return nowBlockResponse
        }

        override suspend fun nodeInfo(): com.novavault.wallet.core.network.dto.TronNodeInfo {
            throwIfStaged()
            return com.novavault.wallet.core.network.dto.TronNodeInfo()
        }
    }

    /** Metadata provider stub controllable per test. */
    private class MutableMetadataProvider : TokenMetadataProvider {
        val map = mutableMapOf<String, TokenMetadataProvider.TokenMetadata>()
        override suspend fun metadataForContract(contract: String): TokenMetadataProvider.TokenMetadata? = map[contract]
    }
}
