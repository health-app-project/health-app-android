// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.history

import io.github.healthappproject.ui.health.HistoryPeriod
import io.github.healthappproject.ui.health.MeasurementPoint

internal class HistoryActions(
    val goBack: () -> Unit,
    val selectPeriod: (HistoryPeriod) -> Unit,
    val add: () -> Unit,
    val edit: (MeasurementPoint) -> Unit,
)
