// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import io.github.healthappproject.R
import io.github.healthappproject.ui.ScrollablePage
import io.github.healthappproject.ui.health.DailyBarChart
import io.github.healthappproject.ui.health.HealthFormat
import io.github.healthappproject.ui.health.HealthMetric
import io.github.healthappproject.ui.health.HistoryPeriod
import io.github.healthappproject.ui.health.MetricHero
import io.github.healthappproject.ui.health.MetricReading
import io.github.healthappproject.ui.health.rememberHealthFormat
import io.github.healthappproject.ui.theme.AppDimens
import io.github.healthappproject.ui.theme.AppTheme
import io.github.healthappproject.ui.today.TodayData
import java.time.LocalDate

@Composable
internal fun HistoryScreen(metric: HealthMetric, data: TodayData?, onBack: () -> Unit) {
    var period by rememberSaveable { mutableStateOf(HistoryPeriod.WEEK) }
    val format = rememberHealthFormat()
    ScrollablePage(stringResource(metric.title), onBack) {
        PeriodPicker(period) { period = it }
        if (data != null) HistoryContent(metric, data, format, period)
    }
}

@Composable
private fun PeriodPicker(period: HistoryPeriod, onSelect: (HistoryPeriod) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        HistoryPeriod.entries.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == period,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index, HistoryPeriod.entries.size),
                icon = {},
                label = { Text(stringResource(option.label)) },
            )
        }
    }
}

@Composable
private fun HistoryContent(metric: HealthMetric, data: TodayData, format: HealthFormat, period: HistoryPeriod) {
    val days = metric.dailyMetric?.let { data.days(it, period) }.orEmpty()
    val weights = if (metric == HealthMetric.WEIGHT) data.weights(period) else emptyList()
    val average = completedDayMean(days)
    val weight = weights.lastOrNull()
    val value = weight?.kilograms ?: average?.value
    val detail = when {
        weight != null -> stringResource(R.string.today_weight_detail, format.measurementDay(weight.date, data.date))
        average != null -> pluralStringResource(R.plurals.history_mean, average.count, format.whole(average.count))
        else -> null
    }
    MetricHero(MetricReading(metric, value?.let { format.number(it, metric.unit) }, detail)) {
        if (weights.isNotEmpty() || days.any { it.value != null }) {
            Box(Modifier.clearAndSetSemantics { hideFromAccessibility() }) {
                if (weights.isNotEmpty()) {
                    WeightChart(weights, format, period.dates(data.date), data.zone, period)
                } else {
                    DailyBarChart(days, format, period, showRecordedZero = true)
                }
            }
        }
    }
    val rows = if (metric == HealthMetric.WEIGHT) {
        weights.map { it.date to it.kilograms }
    } else {
        days.map { it.date to it.value }
    }
    HistoryRows(rows.asReversed(), data.date, metric, format)
}

@Composable
private fun HistoryRows(
    rows: List<Pair<LocalDate, Double?>>,
    today: LocalDate,
    metric: HealthMetric,
    format: HealthFormat,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.space2)) {
        rows.forEach { (date, value) ->
            HorizontalDivider(color = AppTheme.colors.line)
            val reading = MetricReading(metric, value?.let { format.number(it, metric.unit) })
            Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
                Text(format.measurementDay(date, today), style = AppTheme.typography.label)
                Text(reading.valueWithUnit(), color = AppTheme.colors.inkMuted)
            }
        }
    }
}
