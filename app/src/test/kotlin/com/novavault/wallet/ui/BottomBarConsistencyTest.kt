package com.novavault.wallet.ui

import com.novavault.wallet.core.common.navigation.Routes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BottomBarConsistencyTest {

    @Test
    fun bottomBarMatchesTopLevelRoutes() {
        assertEquals(Routes.topLevel.size, BOTTOM_DESTINATIONS.size)
        assertEquals(Routes.topLevel, BOTTOM_DESTINATIONS.map { it.route })
    }

    @Test
    fun everyDestinationHasIconAndLabel() {
        assertTrue(BOTTOM_DESTINATIONS.all { it.iconRes != 0 && it.labelRes != 0 })
    }

    @Test
    fun routesAreUnique() {
        assertEquals(BOTTOM_DESTINATIONS.size, BOTTOM_DESTINATIONS.map { it.route }.toSet().size)
    }
}
