// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import io.github.healthappproject.R
import io.github.healthappproject.healthimport.ImportSummary
import io.github.healthappproject.ui.Destination
import io.github.healthappproject.ui.RoundHeaderButton
import io.github.healthappproject.ui.ScrollablePage
import io.github.healthappproject.ui.health.DailyBarChart
import io.github.healthappproject.ui.health.HealthFormat
import io.github.healthappproject.ui.health.HealthMetric
import io.github.healthappproject.ui.health.HealthSnapshot
import io.github.healthappproject.ui.health.HistoryPeriod
import io.github.healthappproject.ui.health.MeasurementPoint
import io.github.healthappproject.ui.health.MeasurementType
import io.github.healthappproject.ui.health.MetricHero
import io.github.healthappproject.ui.health.MetricReading
import io.github.healthappproject.ui.health.rememberHealthFormat
import io.github.healthappproject.ui.theme.AppDimens
import io.github.healthappproject.ui.theme.AppTheme
import java.time.LocalDate

@Composable
internal fun HistoryScreen(
    screen: Destination.History,
    data: HealthSnapshot?,
    summary: ImportSummary?,
    actions: HistoryActions,
) {
    val metric = screen.metric
    val format = rememberHealthFormat()
    val add: (@Composable () -> Unit)? = metric.measurement?.let { type ->
        @Composable { RoundHeaderButton(R.drawable.ic_add, stringResource(type.addTitle), actions.add) }
    }
    ScrollablePage(stringResource(metric.title), actions.goBack, add) {
        if (metric.measurement?.hasChart != false) PeriodPicker(screen.period, actions.selectPeriod)
        if (data != null) HistoryContent(screen, data, format, summary, actions.edit)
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
private fun HistoryContent(
    screen: Destination.History,
    data: HealthSnapshot,
    format: HealthFormat,
    summary: ImportSummary?,
    onEdit: (MeasurementPoint) -> Unit,
) {
    val (metric, _, period) = screen
    val type = metric.measurement
    val days = if (metric.dailyMetric == null) emptyList() else data.days(metric, period, summary)
    val measurements = type?.let { data.measurements(it, period) }.orEmpty()
    val measurement = if (type?.hasChart == false) data.latestMeasurement(type) else measurements.lastOrNull()
    val headline = counterHeadline(days)
    val value = measurement?.record?.value ?: headline?.value
    val detail = historyDetail(measurement, type, data.date, headline, format)
    MetricHero(MetricReading(metric, value?.let { format.number(it, metric.unit) }, detail)) {
        if ((type?.hasChart == true && measurements.isNotEmpty()) || days.any { it.value != null }) {
            Box(Modifier.clearAndSetSemantics { hideFromAccessibility() }) {
                if (type?.hasChart == true) {
                    WeightChart(measurements, format, period.dates(data.date), data.zone, period)
                } else {
                    DailyBarChart(days, format, period)
                }
            }
        }
    }
    val rows = if (type != null) {
        measurements.map { HistoryEntry(it.date, it.record.value, it.takeIf(MeasurementPoint::isManual)) }
    } else {
        counterRows(days).map { (date, amount) -> HistoryEntry(date, amount) }
    }
    if (rows.isNotEmpty()) HistoryRows(rows.asReversed(), data.date, metric, format, onEdit)
}

@Composable
private fun historyDetail(
    point: MeasurementPoint?,
    type: MeasurementType?,
    today: LocalDate,
    headline: CounterHeadline?,
    format: HealthFormat,
): String? {
    val completedDays = headline?.completedDays
    return when {
        point != null && type != null -> stringResource(type.measuredLabel, format.measurementDay(point.date, today))

        completedDays != null -> pluralStringResource(
            R.plurals.history_mean,
            completedDays,
            format.whole(completedDays),
        )

        headline != null -> stringResource(R.string.today_title)

        else -> null
    }
}

private data class HistoryEntry(val date: LocalDate, val value: Double, val manual: MeasurementPoint? = null)

@Composable
private fun HistoryRows(
    rows: List<HistoryEntry>,
    today: LocalDate,
    metric: HealthMetric,
    format: HealthFormat,
    onEdit: (MeasurementPoint) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.space2)) {
        rows.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider(color = AppTheme.colors.line)
            val reading = MetricReading(metric, format.number(row.value, metric.unit))
            HistoryRow(format.day(row.date, today), reading, row.manual, onEdit)
        }
    }
}

@Composable
private fun HistoryRow(
    date: String,
    reading: MetricReading,
    manual: MeasurementPoint?,
    onEdit: (MeasurementPoint) -> Unit,
) {
    val value = reading.valueWithUnit()
    val largeText = LocalDensity.current.fontScale > 1f
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(vertical = AppDimens.space2)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(AppDimens.space1),
        maxItemsInEachRow = if (largeText) 1 else Int.MAX_VALUE,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.padding(end = AppDimens.space2)) {
            Text(date, style = AppTheme.typography.bodySm)
            if (manual != null) {
                Text(
                    stringResource(R.string.measurement_manual),
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.inkMuted,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, style = AppTheme.typography.label)
            if (manual != null) {
                val metric = stringResource(reading.metric.title)
                IconButton(onClick = { onEdit(manual) }, modifier = Modifier.size(AppDimens.sizeTouch)) {
                    Icon(
                        painterResource(R.drawable.ic_edit),
                        contentDescription = stringResource(R.string.measurement_edit_entry, metric, value, date),
                        modifier = Modifier.size(AppDimens.sizeIcon),
                        tint = AppTheme.colors.primary,
                    )
                }
            }
        }
    }
}
