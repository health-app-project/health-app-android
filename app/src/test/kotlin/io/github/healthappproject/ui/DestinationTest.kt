// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui

import io.github.healthappproject.ui.health.HealthMetric
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DestinationTest {
    @Test
    fun opensHistoryWithItsOriginSelectedAndReturnsToThatTab() {
        for (origin in HealthTab.entries) {
            val history = Destination.History(HealthMetric.WEIGHT, origin)
            assertEquals(origin, history.activeTab)
            assertEquals(Destination.Home(origin), history.back())
        }
    }

    @Test
    fun returnsFromBrowseToToday() {
        assertEquals(Destination.Home(HealthTab.TODAY), Destination.Home(HealthTab.BROWSE).back())
    }

    @Test
    fun keepsTheNavigationBarOffSettingsAndAboutAndPreservesBackOrder() {
        assertNull(Destination.Settings.activeTab)
        assertNull(Destination.About.activeTab)
        assertEquals(Destination.Settings, Destination.About.back())
        assertEquals(Destination.Home(HealthTab.TODAY), Destination.Settings.back())
    }
}
