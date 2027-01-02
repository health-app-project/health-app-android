// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import io.github.healthappproject.ui.health.HealthFormat
import io.github.healthappproject.ui.health.HistoryDateAxis
import io.github.healthappproject.ui.health.HistoryPeriod
import io.github.healthappproject.ui.health.MeasurementPoint
import io.github.healthappproject.ui.health.MetricUnit
import io.github.healthappproject.ui.theme.AppDimens
import io.github.healthappproject.ui.theme.AppTheme
import java.time.LocalDate
import java.time.ZoneId

@Composable
internal fun WeightChart(
    weights: List<MeasurementPoint>,
    format: HealthFormat,
    dates: List<LocalDate>,
    zone: ZoneId,
    period: HistoryPeriod,
) {
    val kilograms = weights.map { MetricUnit.KILOGRAMS.displayValue(it.record.value) }
    val range = weightRange(kilograms) ?: return
    val startMs = dates.first().atStartOfDay(zone).toInstant().toEpochMilli()
    val endMs = dates.last().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val color = AppTheme.colors.onGroup
    Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.space2)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppDimens.space1)) {
            Canvas(Modifier.fillMaxWidth().height(AppDimens.weightChartHeight)) {
                val radius = AppDimens.space1.toPx()
                val coordinates = weights.zip(kilograms) { point, weight ->
                    val time = (point.instant.toEpochMilli() - startMs).toDouble() / (endMs - startMs)
                    val height = (range.maximum - weight) / (range.maximum - range.minimum)
                    Offset(
                        radius + (size.width - 2 * radius) * time.toFloat(),
                        radius + (size.height - 2 * radius) * height.toFloat(),
                    )
                }
                coordinates.zipWithNext { from, to -> drawLine(color, from, to, AppDimens.chartStroke.toPx()) }
                coordinates.forEach { drawCircle(color, radius, it) }
            }
            HistoryDateAxis(dates, format, period)
        }
        Column(
            modifier = Modifier.heightIn(min = AppDimens.weightChartHeight),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(format.decimal(range.maximum), style = AppTheme.typography.caption)
            Text(format.decimal(range.minimum), style = AppTheme.typography.caption)
        }
    }
}
