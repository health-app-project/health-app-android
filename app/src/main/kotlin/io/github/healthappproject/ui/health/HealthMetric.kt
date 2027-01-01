// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.health

import androidx.annotation.StringRes
import io.github.healthappproject.R
import uniffi.core_ffi.DailyMetric

internal const val UNITS_PER_KILO = 1000.0

internal enum class MetricUnit(@param:StringRes val label: Int?) {
    STEPS(null),
    KILOMETERS(R.string.today_kilometers),
    KILOCALORIES(R.string.today_kilocalories),
    BEATS_PER_MINUTE(R.string.today_bpm),
    KILOGRAMS(R.string.today_kilograms_weight),
    ;

    fun displayValue(value: Double): Double = if (this == KILOMETERS) value / UNITS_PER_KILO else value
}

internal enum class MetricGroup { MOVEMENT, HEART, BODY }

internal enum class HealthMetric(
    @param:StringRes val title: Int,
    val unit: MetricUnit,
    val group: MetricGroup,
    val dailyMetric: DailyMetric?,
    @param:StringRes val detail: Int? = null,
) {
    STEPS(R.string.today_steps, MetricUnit.STEPS, MetricGroup.MOVEMENT, DailyMetric.STEPS),
    WALK_RUN(
        R.string.today_walk_run,
        MetricUnit.KILOMETERS,
        MetricGroup.MOVEMENT,
        DailyMetric.NON_CYCLING_DISTANCE,
        R.string.today_walk_detail,
    ),
    CYCLING(
        R.string.today_cycling,
        MetricUnit.KILOMETERS,
        MetricGroup.MOVEMENT,
        DailyMetric.CYCLING_DISTANCE,
        R.string.today_cycling_detail,
    ),
    CALORIES(
        R.string.today_calories,
        MetricUnit.KILOCALORIES,
        MetricGroup.MOVEMENT,
        DailyMetric.ACTIVE_CALORIES,
        R.string.today_calories_detail,
    ),
    HEART(R.string.today_heart, MetricUnit.BEATS_PER_MINUTE, MetricGroup.HEART, DailyMetric.HEART_RATE_AVERAGE),
    WEIGHT(R.string.today_weight, MetricUnit.KILOGRAMS, MetricGroup.BODY, null),
}
