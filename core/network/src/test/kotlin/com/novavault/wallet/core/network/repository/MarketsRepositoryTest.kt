package com.novavault.wallet.core.network.repository

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import com.novavault.wallet.core.common.error.AppError
import com.novavault.wallet.core.common.error.DataResult
import com.novavault.wallet.core.network.api.MarketDataApi

/** Exercises MarketsRepository end-to-end over a local HTTP server. */
class MarketsRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: MarketsRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val json = Json { ignoreUnknownKeys = true }
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(MarketDataApi::class.java)
        repository = MarketsRepository(api)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private val marketsBody = """
        [{"id":"tron","symbol":"trx","name":"TRON","image":"https://coin-images.coingecko.com/coins/1/large/tron.png",
        "current_price":0.24,"market_cap_rank":15,"price_change_percentage_24h":1.23,
        "sparkline_in_7d":{"price":[0.20,0.21,0.22]}},
        {"id":"bitcoin","symbol":"btc","name":"Bitcoin","current_price":43987.0,
        "market_cap_rank":1,"price_change_percentage_24h":-2.63,"sparkline_in_7d":{"price":[1.0,2.0]}}]
    """.trimIndent()

    @Test
    fun parsesMarketsAndCaches() = runTest {
        server.enqueue(MockResponse().setBody(marketsBody).setResponseCode(200))

        val first = repository.markets() as DataResult.Success
        assertEquals(2, first.data.size)
        assertEquals("TRX", first.data[0].symbol)
        assertEquals(0.24, first.data[0].priceUsd!!, 1e-9)
        assertEquals(listOf(0.20, 0.21, 0.22), first.data[0].sparkline)

        // second call hits the in-memory cache: still only the first request
        val second = repository.markets()
        assertTrue(second is DataResult.Success)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun rateLimitSurfacesAsNetworkError() = runTest {
        server.enqueue(MockResponse().setBody("""{"status":{"error_code":429}}""").setResponseCode(429))
        val result = repository.markets()
        assertTrue(result is DataResult.Failure)
        val error = (result as DataResult.Failure).error
        assertTrue(error is AppError.Network)
        assertTrue(error.userMessage().contains("Rate limited"))
    }

    @Test
    fun malformedBodyIsParsingError() = runTest {
        server.enqueue(MockResponse().setBody("not json at all").setResponseCode(200))
        val result = repository.markets()
        assertTrue(result is DataResult.Failure)
        assertTrue((result as DataResult.Failure).error is AppError.Parsing)
    }

    @Test
    fun marketChartExtractsPrices() = runTest {
        server.enqueue(MockResponse().setBody("""{"prices":[[1700000000000,0.24],[1700003600000,0.25]]}""").setResponseCode(200))
        val result = repository.marketChart("tron") as DataResult.Success
        assertEquals(listOf(0.24, 0.25), result.data)
    }
}
