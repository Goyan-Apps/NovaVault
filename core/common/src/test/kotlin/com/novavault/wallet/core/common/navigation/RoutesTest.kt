package com.novavault.wallet.core.common.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutesTest {

    @Test
    fun `five top level destinations exist in order`() {
        assertEquals(5, Routes.topLevel.size)
        assertEquals(
            listOf(Routes.HOME, Routes.DISCOVER, Routes.SWAP, Routes.ACTIVITY, Routes.SETTINGS),
            Routes.topLevel,
        )
    }

    @Test
    fun `route builders are round-trip safe with url safe ids`() {
        val id = "TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t"
        assertEquals("main/assets/detail/$id", Routes.assetDetail(id))
        assertEquals("main/receive/$id", Routes.receive(id))
        assertEquals("main/send/$id", Routes.send(id))
        assertTrue(Routes.assetDetail(id).startsWith(Routes.ASSET_DETAIL.substringBefore("{")))
    }

    @Test
    fun `top level routes are unique`() {
        assertEquals(Routes.topLevel.size, Routes.topLevel.toSet().size)
    }
}
