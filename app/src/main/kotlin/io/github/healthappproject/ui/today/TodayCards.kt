// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.healthappproject.R
import io.github.healthappproject.ui.health.DailyBarChart
import io.github.healthappproject.ui.health.HealthFormat
import io.github.healthappproject.ui.health.HealthMetric
import io.github.healthappproject.ui.health.HealthSnapshot
import io.github.healthappproject.ui.health.HistoryPeriod
import io.github.healthappproject.ui.health.MetricCard
import io.github.healthappproject.ui.health.MetricHero
import io.github.healthappproject.ui.health.MetricReading
import io.github.healthappproject.ui.health.cardDescription
import io.github.healthappproject.ui.theme.AppDimens
import uniffi.core_ffi.DailyMetric

@Composable
internal fun TodayCards(
    data: HealthSnapshot,
    format: HealthFormat,
    singleColumn: Boolean,
    onHistory: (HealthMetric) -> Unit,
) {
    val steps = data.days(DailyMetric.STEPS, HistoryPeriod.WEEK)
    val reading = data.reading(HealthMetric.STEPS, format)
    val noData = stringResource(R.string.today_no_data)
    val days = steps.joinToString(", ") { day -> "${format.day(day.date)} ${day.value?.let(format::whole) ?: noData}" }
    val chartSummary = stringResource(R.string.today_steps_chart, days)

    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.space3)) {
        MetricHero(
            reading,
            Modifier.cardDescription("${reading.description()}. $chartSummary") { onHistory(HealthMetric.STEPS) },
            showLabel = true,
        ) {
            DailyBarChart(steps, format, HistoryPeriod.WEEK)
        }
        MetricPair(data, format, singleColumn, onHistory, HealthMetric.WALK_RUN, HealthMetric.CYCLING)
        MetricPair(data, format, singleColumn, onHistory, HealthMetric.CALORIES, HealthMetric.HEART)
        MetricCard(
            data.reading(HealthMetric.WEIGHT, format),
            Modifier.fillMaxWidth(),
        ) { onHistory(HealthMetric.WEIGHT) }
    }
}

@Composable
private fun HealthSnapshot.reading(metric: HealthMetric, format: HealthFormat): MetricReading {
    val value = if (metric == HealthMetric.WEIGHT) weight?.kilograms else metric.dailyMetric?.let(::amount)
    val detail = when (metric) {
        HealthMetric.WEIGHT -> weight?.let {
            stringResource(R.string.today_weight_detail, format.measurementDay(it.date, date))
        }

        HealthMetric.HEART -> heartDetail(format)

        else -> metric.detail?.let { stringResource(it) }
    }
    return MetricReading(metric, value?.let { format.number(it, metric.unit) }, detail)
}

@Composable
private fun HealthSnapshot.heartDetail(format: HealthFormat): String? {
    val minimum = amount(DailyMetric.HEART_RATE_MIN)?.let(format::whole)
    val maximum = amount(DailyMetric.HEART_RATE_MAX)?.let(format::whole)
    if (minimum == null && maximum == null) return null
    val noData = stringResource(R.string.today_no_data)
    return stringResource(R.string.today_heart_detail, minimum ?: noData, maximum ?: noData)
}

@Composable
private fun MetricPair(
    data: HealthSnapshot,
    format: HealthFormat,
    singleColumn: Boolean,
    onHistory: (HealthMetric) -> Unit,
    vararg metrics: HealthMetric,
) {
    if (singleColumn) {
        metrics.forEach { metric -> TodayMetricCard(data, format, metric, Modifier.fillMaxWidth(), onHistory) }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(AppDimens.space3),
        ) {
            metrics.forEach { metric ->
                TodayMetricCard(data, format, metric, Modifier.weight(1f).fillMaxHeight(), onHistory)
            }
        }
    }
}

@Composable
private fun TodayMetricCard(
    data: HealthSnapshot,
    format: HealthFormat,
    metric: HealthMetric,
    modifier: Modifier,
    onHistory: (HealthMetric) -> Unit,
) {
    val onOpen: (() -> Unit)? = if (metric == HealthMetric.HEART) {
        null
    } else {
        { onHistory(metric) }
    }
    MetricCard(data.reading(metric, format), modifier, onOpen)
}
