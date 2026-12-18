package com.novavault.wallet.core.network.dto

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fixtures mirror live Tronscan mainnet payloads captured during development. */
class TronscanDtoParseTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Test
    fun parseTokenList() {
        val payload = """
            {"total":10000,"rangeTotal":219819,"trc20_tokens":[
              {"contract_address":"TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t","symbol":"USDT","name":"Tether USD",
               "decimals":6,"holders_count":76994117,"icon_url":"https://example.com/usdt.png",
               "market_cap_usd":112000000000,"price":"0.9987","tokenType":"trc20"},
              {"contract_address":"TWr4qR84ARRVT2s2ccExEzhy1AbvUg5JUo","symbol":"BOTU","name":"???",
               "decimals":4,"holders_count":9,"icon_url":"","market_cap_usd":0,"price":""}
            ]}
        """.trimIndent()
        val list = json.decodeFromString(TronscanTokenListDto.serializer(), payload)
        assertEquals(10000L, list.total)
        assertEquals(2, list.trc20_tokens.size)
        val usdt = list.trc20_tokens[0]
        assertEquals("USDT", usdt.symbol)
        assertEquals("Tether USD", usdt.name)
        assertEquals(6, usdt.decimals)
        assertEquals(76_994_117L, usdt.holders_count)
        assertEquals("https://example.com/usdt.png", usdt.icon_url)
        val botu = list.trc20_tokens[1]
        assertEquals(9L, botu.holders_count)
        assertNull(botu.icon_url?.takeIf { it.isNotBlank() })
    }

    @Test
    fun parseUnknownFieldsAreIgnored() {
        val payload = """
            {"contract_address":"TLa2f6VPqDgRE67v1736s7bJ8Ray5wYjU7","symbol":"WIN","name":"WINkLink",
             "decimals":6,"holders_count":811935,"issue_ts":1610557077,"greyTag":"","redTag":"",
             "publicTag":"","vip":false,"inTvcToken":false,"social_media_list":[]}
        """.trimIndent()
        val token = json.decodeFromString(TronscanTokenDto.serializer(), payload)
        assertEquals("WIN", token.symbol)
        assertEquals("WINkLink", token.name)
        assertEquals(811935L, token.holders_count)
    }

    @Test
    fun missingOptionalFieldsDefaultSafely() {
        val token = json.decodeFromString(
            TronscanTokenDto.serializer(),
            """{"contract_address":"TLa2f6VPqDgRE67v1736s7bJ8Ray5wYjU7","symbol":"WIN","name":"WINkLink","decimals":6}""",
        )
        assertNull(token.holders_count)
        assertNull(token.icon_url)
        assertEquals(6, token.decimals)
        assertEquals("WIN", token.symbol)
    }

    @Test
    fun coinCatalogRowParses() {
        val rows = json.decodeFromString(
            kotlinx.serialization.builtins.ListSerializer(CoinCatalogRowDto.serializer()),
            """[{"id":"tether","symbol":"usdt","name":"Tether","current_price":0.998,
                 "image":"https://example.com/t.png","market_cap_rank":3}]""",
        )
        assertEquals(1, rows.size)
        assertEquals("USDT", rows[0].symbol.uppercase())
        val price = rows[0].current_price
        assertTrue(price != null && price > 0.99)
    }
}
