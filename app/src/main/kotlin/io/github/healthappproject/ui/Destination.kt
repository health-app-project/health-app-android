// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.healthappproject.R
import io.github.healthappproject.ui.health.HealthMetric
import io.github.healthappproject.ui.health.HistoryPeriod
import java.io.Serializable

internal enum class HealthTab(@param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    TODAY(R.string.today_title, R.drawable.ic_today),
    BROWSE(R.string.browse_title, R.drawable.ic_browse),
}

internal sealed interface Destination : Serializable {
    data class Home(val tab: HealthTab) : Destination
    data class History(
        val metric: HealthMetric,
        val origin: HealthTab,
        val period: HistoryPeriod = HistoryPeriod.WEEK,
    ) : Destination
    data object Settings : Destination
    data object About : Destination

    val activeTab: HealthTab?
        get() = when (this) {
            is Home -> tab
            is History -> origin
            Settings, About -> null
        }

    fun back(): Destination = when (this) {
        is History -> Home(origin)
        Home(HealthTab.TODAY) -> this
        is Home, Settings -> Home(HealthTab.TODAY)
        About -> Settings
    }
}
