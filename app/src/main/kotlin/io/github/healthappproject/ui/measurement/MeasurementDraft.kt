// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.measurement

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.healthappproject.ui.health.HealthMetric
import io.github.healthappproject.ui.health.MeasurementPoint
import java.time.LocalDate

internal class MeasurementDraft(
    val metric: HealthMetric,
    val original: MeasurementPoint?,
    initialDate: LocalDate,
    private val initialValue: String,
) {
    var date by mutableStateOf(initialDate)
    var text by mutableStateOf(initialValue)
    var error by mutableStateOf<Int?>(null)
    var saving by mutableStateOf(false)

    fun storedValue(parsed: Double): Double = original?.record?.value?.takeIf { text == initialValue } ?: parsed
}

internal data class AddedMeasurement(val metric: HealthMetric, val date: LocalDate)

internal data class RemovedMeasurement(val metric: HealthMetric, val original: MeasurementPoint)

internal class MeasurementActions(val save: (Double) -> Unit, val cancel: () -> Unit, val delete: () -> Unit)
