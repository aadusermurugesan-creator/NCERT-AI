package com.ncertpathshala.ai.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class TopLevelDestinationTest {
    @Test
    fun bottomBarShowsFiveTabsInTheSpecifiedOrder() {
        assertEquals(
            listOf("home", "learn", "listen", "practice", "profile"),
            TopLevelDestination.entries.map { it.route },
        )
    }
}
