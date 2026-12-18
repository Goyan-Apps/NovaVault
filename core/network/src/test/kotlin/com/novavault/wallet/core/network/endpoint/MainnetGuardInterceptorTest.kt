package com.novavault.wallet.core.network.endpoint

import com.novavault.wallet.core.network.error.toAppError
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The mainnet guard must allow read endpoints and block anything write-capable.
 * This is the last line of defense behind NovaVault's read-only mainnet policy.
 */
class MainnetGuardInterceptorTest {

    private lateinit var server: MockWebServer
    private val body = "{}".toRequestBody("application/json".toMediaType())

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        server.enqueue(MockResponse().setBody("{}"))
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun client(isMainnet: Boolean): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(MainnetGuardInterceptor { isMainnet })
        .build()

    private fun url(path: String): String = server.url(path).toString()

    @Test
    fun `GET requests pass on mainnet`() {
        client(isMainnet = true).newCall(
            Request.Builder().url(url("v1/accounts/TKAaLkf6PEz2e4opn1pZcWHXUNBG14CLga")).build(),
        ).execute().use { assertEquals(200, it.code) }
    }

    @Test
    fun `read-only POST probes pass on mainnet`() {
        client(isMainnet = true).newCall(
            Request.Builder().url(url("wallet/getnowblock")).post(body).build(),
        ).execute().use { assertEquals(200, it.code) }
    }

    @Test
    fun `broadcast POST is blocked on mainnet`() {
        val thrown = runCatching {
            client(isMainnet = true).newCall(
                Request.Builder().url(url("wallet/broadcasttransaction")).post(body).build(),
            ).execute()
        }.exceptionOrNull()
        assertTrue("expected MainnetWriteBlockedException, got $thrown", thrown is MainnetWriteBlockedException)
        assertEquals(0, server.requestCount) // request never reached the wire
    }

    @Test
    fun `trigger smart contract is blocked on mainnet`() {
        val thrown = runCatching {
            client(isMainnet = true).newCall(
                Request.Builder().url(url("wallet/triggersmartcontract")).post(body).build(),
            ).execute()
        }.exceptionOrNull()
        assertTrue(thrown is MainnetWriteBlockedException)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `same requests pass on testnet`() {
        client(isMainnet = false).newCall(
            Request.Builder().url(url("wallet/broadcasttransaction")).post(body).build(),
        ).execute().use { assertEquals(200, it.code) }
    }

    @Test
    fun `blocked exception maps to a clear read-only message`() {
        val message = MainnetWriteBlockedException("blocked").toAppError().userMessage()
        assertTrue(message.contains("read-only"))
    }
}
