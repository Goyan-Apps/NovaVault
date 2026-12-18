package com.novavault.wallet.ui

import com.novavault.wallet.core.common.navigation.Routes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BottomBarConsistencyTest {

    @Test
    fun barMatchesBottomBarRoutes() {
        assertEquals(Routes.bottomBarRoutes, BOTTOM_DESTINATIONS.map { it.route })
        // all five top-level destinations are reachable from the bar
        assertEquals(Routes.topLevel, Routes.bottomBarRoutes)
    }

    @Test
    fun exactlyFiveTopLevelTabs() {
        assertEquals(5, BOTTOM_DESTINATIONS.size)
        assertEquals(
            listOf(Routes.HOME, Routes.DISCOVER, Routes.SWAP, Routes.ACTIVITY, Routes.SETTINGS),
            BOTTOM_DESTINATIONS.map { it.route },
        )
    }

    @Test
    fun everyDestinationHasIconAndLabel() {
        assertTrue(BOTTOM_DESTINATIONS.all { it.iconRes != 0 && it.labelRes != 0 })
    }

    @Test
    fun routesAreUnique() {
        val all = BOTTOM_DESTINATIONS.map { it.route }
        assertEquals(all.size, all.toSet().size)
    }
}
