// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.today

import io.github.healthappproject.ui.health.HealthMetric

internal class TodayActions(
    val connect: (Set<String>) -> Unit,
    val openSettings: () -> Unit,
    val openHistory: (HealthMetric) -> Unit,
    val addMeasurement: (HealthMetric) -> Unit,
)
