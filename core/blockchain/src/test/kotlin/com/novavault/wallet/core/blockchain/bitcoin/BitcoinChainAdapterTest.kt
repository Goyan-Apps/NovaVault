package com.novavault.wallet.core.blockchain.bitcoin

import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.network.api.EsploraApi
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
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** Esplora-backed Bitcoin adapter: balance math, tx mapping, error paths. */
class BitcoinChainAdapterTest {

    private lateinit var server: MockWebServer
    private lateinit var adapter: BitcoinChainAdapter
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/api/"))
            .client(OkHttpClient())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(EsploraApi::class.java)
        adapter = BitcoinChainAdapter(api)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun balanceIsConfirmedFundedMinusSpent() = runTest {
        // from the real live probe of 1BvBMSEYstWetqTFn5Au4m4GFg7xJaNVN2
        server.enqueue(
            MockResponse().setBody(
                """{"address":"1BvBMSEYstWetqTFn5Au4m4GFg7xJaNVN2",
                    "chain_stats":{"funded_txo_sum":23643446701,"spent_txo_sum":23643445519,"tx_count":5448},
                    "mempool_stats":{"funded_txo_sum":0,"spent_txo_sum":0,"tx_count":0}}""",
            ),
        )
        val result = adapter.getBalances("1BvBMSEYstWetqTFn5Au4m4GFg7xJaNVN2")
        assertTrue(result is DataResult.Success)
        val rows = (result as DataResult.Success).data
        assertEquals(1, rows.size)
        val balance = rows[0].normalizedAmount
        // 1182 satoshis = 0.00001182 BTC
        assertEquals(0, "0.00001182".toBigDecimal().compareTo(balance))
    }

    @Test
    fun invalidAddressFailsWithoutNetworkCall() = runTest {
        val result = adapter.getBalances("bc1qinvalid")
        assertTrue(result is DataResult.Failure)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun statusParsesTipHeight() = runTest {
        server.enqueue(MockResponse().setBody("878_000".replace("_", "")))
        val result = adapter.networkStatus()
        assertTrue(result is DataResult.Success)
        assertEquals(878000L, (result as DataResult.Success).data.latestBlockHeight)
    }

    @Test
    fun transactionsMapToInOutSummaries() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """[{
                    "txid":"abc123",
                    "status":{"confirmed":true,"block_height":879000},
                    "block_time":1730000000,
                    "fee":1000,
                    "vin":[{"is_coinbase":false,"prevout":{"scriptpubkey_address":"3OtherAddr","value":50000}}],
                    "vout":[{"scriptpubkey_address":"1BvBMSEYstWetqTFn5Au4m4GFg7xJaNVN2","value":49000},
                            {"scriptpubkey_address":"3ChangeAddr","value":0}]
                }]""",
            ),
        )
        val result = adapter.getTransactions("1BvBMSEYstWetqTFn5Au4m4GFg7xJaNVN2", 10)
        val rows = (result as DataResult.Success).data
        assertEquals(1, rows.size)
        val tx = rows[0]
        assertEquals("IN", tx.direction.name)
        // received vout = 49000 sats (fee paid by the sender, not the receiver)
        assertEquals(0, "0.00049".toBigDecimal().compareTo(tx.amountText!!.toBigDecimal()))
        assertEquals("Confirmed", tx.statusText)
    }

    @Test
    fun httpFailuresSurfaceAsErrors() = runTest {
        server.enqueue(MockResponse().setResponseCode(500))
        val result = adapter.networkStatus()
        assertTrue(result is DataResult.Failure)
    }
}
