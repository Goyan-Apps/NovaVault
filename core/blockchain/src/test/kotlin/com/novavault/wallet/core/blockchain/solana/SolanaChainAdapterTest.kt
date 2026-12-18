package com.novavault.wallet.core.blockchain.solana

import com.novavault.wallet.core.blockchain.rpc.JsonRpcClient
import com.novavault.wallet.core.common.error.DataResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Solana adapter against scripted JSON-RPC responses (offline). */
class SolanaChainAdapterTest {

    private lateinit var server: MockWebServer
    private lateinit var adapter: SolanaChainAdapter
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        adapter = SolanaChainAdapter(
            rpc = JsonRpcClient(OkHttpClient(), json, Dispatchers.IO),
            rpcUrl = server.url("/rpc").toString(),
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun rpcBody(result: String): String =
        """{"jsonrpc":"2.0","id":1,"result":$result}"""

    @Test
    fun statusNeedsVersionAndBlockHeight() = runTest {
        server.enqueue(MockResponse().setBody("""{"jsonrpc":"2.0","id":1,"result":{"solana-core":"2.0.15"}}"""))
        server.enqueue(MockResponse().setBody(rpcBody("298000000")))
        val result = adapter.networkStatus()
        assertTrue(result is DataResult.Success)
        val status = (result as DataResult.Success).data
        assertTrue(status.isReachable)
        assertEquals(298000000L, status.latestBlockHeight)
    }

    @Test
    fun nativeBalanceScalesLamports() = runTest {
        // getBalance for the system program id: 0 lamports; then token accounts: none
        server.enqueue(
            MockResponse().setBody(rpcBody("""{"context":{"slot":1},"value":350000000}""")),
        )
        server.enqueue(MockResponse().setBody(rpcBody("[]")))
        val result = adapter.getBalances("11111111111111111111111111111111")
        val rows = (result as DataResult.Success).data
        assertEquals(1, rows.size)
        assertEquals(0, "0.35".toBigDecimal().compareTo(rows[0].normalizedAmount))
    }

    @Test
    fun tokenAccountsAreParsedAndDeduplicated() = runTest {
        server.enqueue(
            MockResponse().setBody(rpcBody("""{"context":{"slot":1},"value":0}""")),
        )
        server.enqueue(
            MockResponse().setBody(
                rpcBody(
                    """{"context":{"slot":2},"value":[
                        {"pubkey":"Ata1","account":{"data":{"parsed":{"info":{"mint":"Mint11111111111111111111111111111111111111","owner":"11111111111111111111111111111111","tokenAmount":{"amount":"5000000","decimals":6,"uiAmount":5}}}},"type":"account"}},
                        {"pubkey":"Ata2","account":{"data":{"parsed":{"info":{"mint":"Mint11111111111111111111111111111111111111","owner":"11111111111111111111111111111111","tokenAmount":{"amount":"1000000","decimals":6,"uiAmount":1}}}},"type":"account"}}
                    ]}""",
                ),
            ),
        )
        val result = adapter.getBalances("11111111111111111111111111111111")
        val rows = (result as DataResult.Success).data
        assertEquals(2, rows.size) // native + one deduplicated token row
        val token = rows[1]
        assertEquals("Mint11111111111111111111111111111111111111", token.asset.contractAddress)
        assertEquals(6, token.asset.decimals)
        // 5 + 1 = 6.0 tokens across the two accounts
        assertEquals(0, "6".toBigDecimal().compareTo(token.normalizedAmount))
        // symbol is honestly "SPL" - the RPC payload carries no token metadata
        assertEquals("SPL", token.asset.symbol)
    }

    @Test
    fun invalidAddressFailsWithoutNetworkCall() = runTest {
        val result = adapter.getBalances("not-a-solana-address")
        assertTrue(result is DataResult.Failure)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun rateLimitSurfacesAsError() = runTest {
        server.enqueue(MockResponse().setResponseCode(429))
        val result = adapter.networkStatus()
        assertTrue(result is DataResult.Failure)
    }
}
