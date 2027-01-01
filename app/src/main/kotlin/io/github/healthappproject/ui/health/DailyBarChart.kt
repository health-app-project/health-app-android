// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.health

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import io.github.healthappproject.ui.theme.AppDimens
import io.github.healthappproject.ui.theme.AppOpacity
import io.github.healthappproject.ui.theme.AppShapes
import io.github.healthappproject.ui.theme.AppTheme
import io.github.healthappproject.ui.today.MetricDay
import java.time.LocalDate

@Composable
internal fun DailyBarChart(
    days: List<MetricDay>,
    format: HealthFormat,
    period: HistoryPeriod,
    showRecordedZero: Boolean = false,
) {
    val color = AppTheme.colors.onGroup
    val peak = days.mapNotNull(MetricDay::value).maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.space1)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement =
            Arrangement.spacedBy(if (period == HistoryPeriod.WEEK) AppDimens.space2 else AppDimens.chartBarGap),
        ) {
            days.forEachIndexed { index, day ->
                val isToday = index == days.lastIndex
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppDimens.space1),
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(AppDimens.sizeTopbar + AppDimens.space2),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        val height = day.value?.let {
                            when {
                                it > 0 -> Modifier.fillMaxHeight((it / peak).toFloat())
                                showRecordedZero -> Modifier.height(AppDimens.chartStroke)
                                else -> null
                            }
                        }
                        if (height != null) {
                            Box(
                                height.widthIn(max = AppDimens.sizeIcon).fillMaxWidth()
                                    .background(
                                        if (isToday) color else color.copy(alpha = AppOpacity.OPACITY_DISABLED),
                                        AppShapes.small,
                                    ),
                            )
                        }
                    }
                    if (period == HistoryPeriod.WEEK) {
                        Text(
                            format.weekday(day.date.dayOfWeek),
                            style = if (isToday) AppTheme.typography.labelSm else AppTheme.typography.caption,
                            color = color,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
        if (period == HistoryPeriod.MONTH) HistoryDateAxis(days.map(MetricDay::date), format, period)
    }
}

@Composable
internal fun HistoryDateAxis(dates: List<LocalDate>, format: HealthFormat, period: HistoryPeriod) {
    val spacing = if (period == HistoryPeriod.WEEK) 1 else HistoryPeriod.WEEK.days
    val ticks = (dates.lastIndex downTo 0 step spacing).reversed().toList()
    val enlargedText = LocalDensity.current.fontScale > 1f
    Layout(
        modifier = Modifier.fillMaxWidth(),
        content = {
            ticks.forEach { index ->
                val date = dates[index]
                val label = when {
                    period == HistoryPeriod.WEEK -> format.weekday(date.dayOfWeek)
                    enlargedText -> format.whole(date.dayOfMonth)
                    else -> format.monthDay(date)
                }
                Text(
                    label,
                    color = AppTheme.colors.onGroup,
                    style = AppTheme.typography.caption,
                    textAlign = TextAlign.Center,
                )
            }
        },
    ) { children, constraints ->
        val width = constraints.maxWidth
        val labelConstraints = constraints.copy(minWidth = 0, maxWidth = width / ticks.size)
        val labels = children.map { it.measure(labelConstraints) }
        layout(width, labels.maxOf { it.height }) {
            labels.forEachIndexed { index, label ->
                val center = (ticks[index] + 0.5f) * width / dates.size
                val left = (center - label.width / 2f).toInt().coerceIn(0, width - label.width)
                label.placeRelative(left, 0)
            }
        }
    }
}
