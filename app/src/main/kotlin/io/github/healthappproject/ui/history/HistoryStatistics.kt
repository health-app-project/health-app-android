// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.history

import io.github.healthappproject.ui.today.MetricDay
import io.github.healthappproject.ui.today.WeightPoint

private const val MINIMUM_WEIGHT_SPAN = 2.0

internal data class DailyMean(val value: Double, val count: Int)

internal fun completedDayMean(days: List<MetricDay>): DailyMean? {
    val values = days.dropLast(1).mapNotNull(MetricDay::value)
    return if (values.isEmpty()) null else DailyMean(values.average(), values.size)
}

internal data class WeightRange(val minimum: Double, val maximum: Double)

internal fun weightRange(points: List<WeightPoint>): WeightRange? {
    val lowest = points.minOfOrNull(WeightPoint::kilograms) ?: return null
    val highest = points.maxOf(WeightPoint::kilograms)
    return if (highest - lowest >= MINIMUM_WEIGHT_SPAN) {
        WeightRange(lowest, highest)
    } else {
        val paddedMinimum = ((highest + lowest - MINIMUM_WEIGHT_SPAN) / 2).coerceAtLeast(0.0)
        WeightRange(paddedMinimum, paddedMinimum + MINIMUM_WEIGHT_SPAN)
    }
}
