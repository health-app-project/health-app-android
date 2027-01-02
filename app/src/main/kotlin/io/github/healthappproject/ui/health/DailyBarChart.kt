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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import io.github.healthappproject.ui.theme.AppDimens
import io.github.healthappproject.ui.theme.AppOpacity
import io.github.healthappproject.ui.theme.AppShapes
import io.github.healthappproject.ui.theme.AppTheme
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
    val gap = if (period == HistoryPeriod.WEEK) AppDimens.space2 else AppDimens.chartBarGap
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.space1)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            days.forEachIndexed { index, day ->
                Box(
                    Modifier.weight(1f).height(AppDimens.sizeTopbar + AppDimens.space2),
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
                        val barColor = if (index == days.lastIndex) {
                            color
                        } else {
                            color.copy(alpha = AppOpacity.OPACITY_DISABLED)
                        }
                        Box(
                            height.widthIn(max = AppDimens.sizeIcon).fillMaxWidth()
                                .background(barColor, AppShapes.small),
                        )
                    }
                }
            }
        }
        HistoryDateAxis(days.map(MetricDay::date), format, period, barGap = gap)
    }
}

@Composable
internal fun HistoryDateAxis(dates: List<LocalDate>, format: HealthFormat, period: HistoryPeriod, barGap: Dp? = null) {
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
                    fontWeight = if (index == dates.lastIndex) FontWeight.Bold else null,
                    textAlign = TextAlign.Center,
                )
            }
        },
    ) { children, constraints ->
        val width = constraints.maxWidth
        val labelConstraints = constraints.copy(minWidth = 0, maxWidth = width / ticks.size)
        val labels = children.map { it.measure(labelConstraints) }
        val gap = barGap?.roundToPx() ?: 0
        val slotWidth = (width - gap * dates.lastIndex).toFloat().coerceAtLeast(0f) / dates.size
        layout(width, labels.maxOf { it.height }) {
            labels.forEachIndexed { index, label ->
                val center = (ticks[index] + 0.5f) * slotWidth + ticks[index] * gap
                val left = (center - label.width / 2f).toInt().coerceIn(0, width - label.width)
                label.placeRelative(left, 0)
            }
        }
    }
}
