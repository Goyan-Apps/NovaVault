package com.novavault.wallet.core.blockchain.evm

import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.common.model.Chain
import com.novavault.wallet.core.blockchain.rpc.JsonRpcClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Adapter behaviour against scripted JSON-RPC responses (offline, deterministic). */
class EvmChainAdapterTest {

    private lateinit var server: MockWebServer
    private lateinit var adapter: EvmChainAdapter

    private val json = Json { ignoreUnknownKeys = true; isLenient = true; explicitNulls = false }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val rpc = JsonRpcClient(OkHttpClient(), json, Dispatchers.IO)
        adapter = EvmChainAdapter(
            chain = Chain.ETHEREUM,
            expectedChainIdHex = "0x1",
            rpcUrl = server.url("/rpc").toString(),
            fallbackRpcUrl = null,
            rpc = rpc,
            tokenContracts = listOf("0xdAC17F958D2ee523a2206206994597C13D831ec7"), // USDT
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun rpcBody(result: String): String =
        """{"jsonrpc":"2.0","id":1,"result":$result}"""

    /** 64-character ABI head/length word. */
    private fun word(value: Int): String =
        Integer.toHexString(value).padStart(64, '0')

    @Test
    fun networkStatusChecksChainIdentityAndHeight() = runTest {
        server.enqueue(MockResponse().setBody(rpcBody("\"0x1\"")))
        server.enqueue(MockResponse().setBody(rpcBody("\"0xf4240\""))) // 1_000_000

        val result = adapter.networkStatus()
        assertTrue(result is DataResult.Success)
        val status = (result as DataResult.Success).data
        assertTrue(status.isReachable)
        assertEquals(1_000_000L, status.latestBlockHeight)
    }

    @Test
    fun networkStatusRejectsWrongChainId() = runTest {
        // endpoint claims a different chain: identity check must fail loudly
        server.enqueue(MockResponse().setBody(rpcBody("\"0x5\"")))
        val result = adapter.networkStatus()
        assertTrue(result is DataResult.Failure)
    }

    @Test
    fun getBalancesScalesNativeAndTokenRows() = runTest {
        // 1) eth_getBalance: 2.5 ETH = 2.5e18 wei
        server.enqueue(MockResponse().setBody(rpcBody("\"0x22b1c8c1227a0000\"")))
        // 2) balanceOf(USDT): 12_500_000 raw / 6 decimals = 12.5
        server.enqueue(MockResponse().setBody(rpcBody("\"0xbebc200\"")))
        // 3) decimals() = 6
        server.enqueue(MockResponse().setBody(rpcBody("\"0x06\"")))
        // 4) symbol() = "USDT"
        val symbolData = "USDT".toByteArray(Charsets.US_ASCII).joinToString("") { Integer.toHexString(it.toInt()).padStart(2, '0') }
        val symbolHex = "0x" + word(0x20) + word(4) + symbolData
        server.enqueue(MockResponse().setBody(rpcBody("\"$symbolHex\"")))
        // 5) name() = "Tether USD"
        val nameData = "Tether USD".toByteArray(Charsets.US_ASCII).joinToString("") { Integer.toHexString(it.toInt()).padStart(2, '0') }
        val nameHex = "0x" + word(0x20) + word(10) + nameData
        server.enqueue(MockResponse().setBody(rpcBody("\"$nameHex\"")))

        val result = adapter.getBalances("0xd8dA6BF26964aF9D7eEd9e03E53415D37aA96045")
        assertTrue(result is DataResult.Success)
        val rows = (result as DataResult.Success).data
        assertEquals(2, rows.size)

        val native = rows[0]
        assertEquals("ETH", native.asset.symbol)
        assertEquals(0, "2.5".toBigDecimal().compareTo(native.normalizedAmount))

        val token = rows[1]
        assertEquals("USDT", token.asset.symbol)
        assertEquals(6, token.asset.decimals)
        assertEquals("0xdAC17F958D2ee523a2206206994597C13D831ec7", token.asset.contractAddress)
        assertEquals(0, "200".toBigDecimal().compareTo(token.normalizedAmount))
    }

    @Test
    fun getBalancesSkipsZeroTokenHoldings() = runTest {
        server.enqueue(MockResponse().setBody(rpcBody("\"0x0\""))) // 0 ETH
        server.enqueue(MockResponse().setBody(rpcBody("\"0x0\""))) // 0 USDT
        val result = adapter.getBalances("0xd8dA6BF26964aF9D7eEd9e03E53415D37aA96045")
        val rows = (result as DataResult.Success).data
        // empty wallet handling: the native row still reports 0, but zero-balance
        // token rows are not fabricated
        assertEquals(1, rows.size)
        assertEquals(0, "0".toBigDecimal().compareTo(rows[0].normalizedAmount))
    }

    @Test
    fun getBalancesRejectsInvalidAddressBeforeAnyCall() = runTest {
        val result = adapter.getBalances("not-an-address")
        assertTrue(result is DataResult.Failure)
        assertEquals(0, server.requestCount) // no network traffic for a bad address
    }

    @Test
    fun rateLimitedResponsesSurfaceAsErrors() = runTest {
        server.enqueue(MockResponse().setResponseCode(429))
        val result = adapter.networkStatus()
        assertTrue(result is DataResult.Failure)
    }

    @Test
    fun jsonRpcErrorObjectsSurfaceAsErrors() = runTest {
        server.enqueue(
            MockResponse().setBody("""{"jsonrpc":"2.0","id":1,"error":{"code":-32000,"message":"execution reverted"}}"""),
        )
        val result = adapter.getBalances("0xd8dA6BF26964aF9D7eEd9e03E53415D37aA96045")
        assertTrue(result is DataResult.Failure)
    }

    @Test
    fun fallbackEndpointIsUsedWhenPrimaryFails() = runTest {
        // primary returns 500 -> client must try the fallback once
        val fallback = MockWebServer()
        fallback.start()
        val rpc = JsonRpcClient(OkHttpClient(), json, Dispatchers.IO)
        val resilient = EvmChainAdapter(
            chain = Chain.ETHEREUM,
            expectedChainIdHex = "0x1",
            rpcUrl = server.url("/rpc").toString(),
            fallbackRpcUrl = fallback.url("/rpc").toString(),
            rpc = rpc,
            tokenContracts = emptyList(),
        )
        server.enqueue(MockResponse().setResponseCode(500))
        fallback.enqueue(MockResponse().setBody(rpcBody("\"0x1\"")))
        fallback.enqueue(MockResponse().setBody(rpcBody("\"0x10\"")))

        val result = resilient.networkStatus()
        assertTrue(result is DataResult.Success)
        assertEquals(16L, (result as DataResult.Success).data.latestBlockHeight)
        fallback.shutdown()
    }
}
