package com.novavault.wallet.core.network.dto

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fixtures mirror live Nile testnet payloads captured during development. */
class TronDtoParseTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Test
    fun parseAccountEnvelope() {
        val payload = """
            {"data":[{"address":"4164df856060f4bd08e08130d52497cb1c1b24bf4c","balance":1000000,
            "create_time":1766464869000,"trc20":[{"TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t":"25000000"}],
            "frozenV2":[{},{"type":"ENERGY"}],"owner_permission":{"threshold":1}}],"success":true,
            "meta":{"at":1797458392411,"page_size":1}}
        """.trimIndent()
        val env = json.decodeFromString(TronAccountEnvelope.serializer(), payload)
        assertTrue(env.success)
        assertEquals(1, env.data.size)
        assertEquals(1_000_000L, env.data[0].balance)
        assertEquals(1, env.data[0].trc20.size)
        assertEquals("25000000", env.data[0].trc20[0]["TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t"])
    }

    @Test
    fun parseEmptyAccountEnvelope() {
        val env = json.decodeFromString(
            TronAccountEnvelope.serializer(),
            """{"data":[],"success":true,"meta":{"at":1,"page_size":0}}""",
        )
        assertTrue(env.success)
        assertEquals(0, env.data.size)
    }

    @Test
    fun parseErrorEnvelope() {
        val env = json.decodeFromString(
            TronAccountEnvelope.serializer(),
            """{"success":false,"error":"A valid account address is required.","statusCode":400}""",
        )
        assertTrue(!env.success)
        assertEquals("A valid account address is required.", env.error)
    }

    @Test
    fun parseTrc20Transfer() {
        val payload = """
            {"data":[{"transaction_id":"0xabc123","token_info":{"symbol":"USDT","name":"Tether USD",
            "decimals":6,"address":"TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t"},
            "block_timestamp":1766464872000,"from":"TRJsLMTpsAbvLSoM3Zkz7dYdiaz1qGjbcM",
            "to":"TKAaLkf6PEz2e4opn1pZcWHXUNBG14CLga","type":"Transfer","value":"1000000"}],
            "success":true}
        """.trimIndent()
        val env = json.decodeFromString(Trc20TransferEnvelope.serializer(), payload)
        val tx = env.data[0]
        assertEquals("USDT", tx.token_info.symbol)
        assertEquals(6, tx.token_info.decimals)
        assertEquals("1000000", tx.value)
        assertEquals("TKAaLkf6PEz2e4opn1pZcWHXUNBG14CLga", tx.to)
    }

    @Test
    fun parseNativeTransactionWithTransferContract() {
        val payload = """
            {"data":[{"txID":"b4c97fa3733cafac064e9ff5a88ea2217eca0f7666abccbf93bab39b936985f3",
            "blockNumber":63339868,"block_timestamp":1766464872000,
            "ret":[{"contractRet":"SUCCESS","fee":1100000}],
            "raw_data":{"contract":[{"parameter":{"value":{"amount":1000000,
            "owner_address":"410b9c94d4181e37535092aaa9d7f70afdbd1c499d",
            "to_address":"4164df856060f4bd08e08130d52497cb1c1b24bf4c"},
            "type_url":"type.googleapis.com/protocol.TransferContract"},"type":"TransferContract"}],
            "timestamp":1766464871000},"raw_data_hex":"0a02"}],"success":true}
        """.trimIndent()
        val env = json.decodeFromString(TronTxEnvelope.serializer(), payload)
        val tx = env.data[0]
        assertEquals("TransferContract", tx.raw_data.contract[0].type)
        assertEquals(1_000_000L, tx.raw_data.contract[0].parameter.value.amount)
        assertEquals("SUCCESS", tx.ret[0].contractRet)
        assertEquals(63339868L, tx.blockNumber)
    }

    @Test
    fun parseNowBlock() {
        val payload = """
            {"blockID":"000000000463993f5a2288d7ecaa4ea0222fdbb7897fb0175ba8be69c767246f",
            "block_header":{"raw_data":{"number":73636159,"timestamp":1797458334000,
            "version":41}}}
        """.trimIndent()
        val block = json.decodeFromString(NowBlock.serializer(), payload)
        assertEquals(73636159L, block.block_header?.raw_data?.number)
    }
}
