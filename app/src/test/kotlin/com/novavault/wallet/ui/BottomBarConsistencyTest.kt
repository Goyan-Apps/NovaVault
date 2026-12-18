package com.novavault.wallet.ui

import com.novavault.wallet.core.common.navigation.Routes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BottomBarConsistencyTest {

    @Test
    fun pillBarMatchesBottomBarRoutes() {
        assertEquals(Routes.bottomBarRoutes, BOTTOM_PILL_DESTINATIONS.map { it.route })
        // Activity and Settings are still top-level destinations, opened from
        // the home header instead of the pill (Trust-style navigation).
        assertEquals(Routes.topLevel, Routes.bottomBarRoutes + listOf(Routes.ACTIVITY, Routes.SETTINGS))
    }

    @Test
    fun searchOpensAssetsList() {
        assertEquals(Routes.ASSETS_LIST, BOTTOM_SEARCH_ROUTE)
    }

    @Test
    fun everyPillDestinationHasIconAndLabel() {
        assertTrue(BOTTOM_PILL_DESTINATIONS.all { it.iconRes != 0 && it.labelRes != 0 })
    }

    @Test
    fun routesAreUnique() {
        val all = BOTTOM_PILL_DESTINATIONS.map { it.route } + BOTTOM_SEARCH_ROUTE
        assertEquals(all.size, all.toSet().size)
    }
}
