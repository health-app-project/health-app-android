// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.today

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import io.github.healthappproject.R
import io.github.healthappproject.ui.theme.AppDimens
import io.github.healthappproject.ui.theme.AppOpacity
import io.github.healthappproject.ui.theme.AppShapes
import io.github.healthappproject.ui.theme.AppTheme
import uniffi.core_ffi.DailyMetric

private enum class Group { MOVEMENT, HEART, BODY }

private class MetricCardData(
    @param:StringRes val title: Int,
    val value: String?,
    @param:StringRes val unit: Int,
    val detail: String? = null,
    val group: Group = Group.MOVEMENT,
)

@Composable
internal fun TodayCards(data: TodayData, format: TodayFormat, singleColumn: Boolean) {
    val walk = MetricCardData(
        R.string.today_walk_run,
        data.kilometers(DailyMetric.NON_CYCLING_DISTANCE)?.let(format::decimal),
        R.string.today_kilometers,
        stringResource(R.string.today_walk_detail),
    )
    val cycling = MetricCardData(
        R.string.today_cycling,
        data.kilometers(DailyMetric.CYCLING_DISTANCE)?.let(format::decimal),
        R.string.today_kilometers,
        stringResource(R.string.today_cycling_detail),
    )
    val calories = MetricCardData(
        R.string.today_calories,
        data.amount(DailyMetric.ACTIVE_CALORIES)?.let(format::whole),
        R.string.today_kilocalories,
        stringResource(R.string.today_calories_detail),
    )
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.space3)) {
        StepsCard(data.stepDays, format)
        MetricPair(walk, cycling, singleColumn)
        MetricPair(calories, heartCardData(data, format), singleColumn)
        MetricCard(
            MetricCardData(
                R.string.today_weight,
                data.weight?.kilograms?.let(format::decimal),
                R.string.today_kilograms_weight,
                data.weight?.let {
                    stringResource(R.string.today_weight_detail, format.measurementDay(it.date, data.date))
                },
                Group.BODY,
            ),
            Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun heartCardData(data: TodayData, format: TodayFormat): MetricCardData {
    val average = data.amount(DailyMetric.HEART_RATE_AVERAGE)?.let(format::whole)
    val minimum = data.amount(DailyMetric.HEART_RATE_MIN)?.let(format::whole)
    val maximum = data.amount(DailyMetric.HEART_RATE_MAX)?.let(format::whole)
    val detail = if (minimum != null || maximum != null) {
        val noData = stringResource(R.string.today_no_data)
        stringResource(R.string.today_heart_detail, minimum ?: noData, maximum ?: noData)
    } else {
        null
    }
    return MetricCardData(R.string.today_heart, average, R.string.today_bpm, detail, Group.HEART)
}

@Composable
private fun StepsCard(days: List<StepDay>, format: TodayFormat) {
    val colors = AppTheme.colors
    val title = stringResource(R.string.today_steps)
    val today = days.last().count
    val noData = stringResource(R.string.today_no_data)
    val value = today?.let(format::whole) ?: noData
    Column(
        modifier = Modifier.fillMaxWidth().background(
            colors.movementText,
            AppShapes.HeroCard,
        ).padding(AppDimens.space5),
        verticalArrangement = Arrangement.spacedBy(AppDimens.space3),
    ) {
        Column(
            modifier = Modifier.clearAndSetSemantics { contentDescription = "$title, $value" },
            verticalArrangement = Arrangement.spacedBy(AppDimens.space1),
        ) {
            Text(title, style = AppTheme.typography.label, color = colors.onGroup)
            Text(
                value,
                style = if (today != null) AppTheme.typography.metricXl else AppTheme.typography.title,
                color = colors.onGroup,
            )
        }
        StepsChart(days, format, noData)
    }
}

@Composable
private fun StepsChart(days: List<StepDay>, format: TodayFormat, noData: String) {
    val color = AppTheme.colors.onGroup
    val peak = days.mapNotNull(StepDay::count).maxOrNull()?.coerceAtLeast(1L) ?: 1L
    val entries = days.joinToString(
        ", ",
    ) { day -> "${format.day(day.date)} ${day.count?.let(format::whole) ?: noData}" }
    val chartSummary = stringResource(R.string.today_steps_chart, entries)
    Row(
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = chartSummary },
        horizontalArrangement = Arrangement.spacedBy(AppDimens.space2),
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
                    if (day.count != null && day.count > 0) {
                        val fraction = (day.count.toDouble() / peak).toFloat()
                        Box(
                            Modifier.fillMaxHeight(fraction).widthIn(max = AppDimens.sizeIcon).fillMaxWidth()
                                .background(
                                    if (isToday) color else color.copy(alpha = AppOpacity.OPACITY_DISABLED),
                                    AppShapes.small,
                                ),
                        )
                    }
                }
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

@Composable
private fun MetricPair(first: MetricCardData, second: MetricCardData, singleColumn: Boolean) {
    if (singleColumn) {
        MetricCard(first, Modifier.fillMaxWidth())
        MetricCard(second, Modifier.fillMaxWidth())
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(AppDimens.space3),
        ) {
            MetricCard(first, Modifier.weight(1f).fillMaxHeight())
            MetricCard(second, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun MetricCard(data: MetricCardData, modifier: Modifier) {
    val colors = AppTheme.colors
    val (background, marker, label) = when (data.group) {
        Group.MOVEMENT -> Triple(colors.movementTint, colors.movement, colors.movementText)
        Group.HEART -> Triple(colors.heartTint, colors.heart, colors.heartText)
        Group.BODY -> Triple(colors.bodyTint, colors.body, colors.bodyText)
    }
    val title = stringResource(data.title)
    val value = data.value ?: stringResource(R.string.today_no_data)
    val unit = data.value?.let { stringResource(data.unit) }
    val description = listOfNotNull(title, listOfNotNull(value, unit).joinToString(" "), data.detail).joinToString(", ")
    Column(
        modifier = modifier.background(background, AppShapes.extraLarge)
            .clearAndSetSemantics { contentDescription = description }.padding(AppDimens.space4),
        verticalArrangement = Arrangement.spacedBy(AppDimens.space2),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppDimens.space2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(AppDimens.sizePebble).background(marker, AppShapes.Pebble))
            Text(title, style = AppTheme.typography.label, color = label)
        }
        val typography = AppTheme.typography
        Text(
            text = buildAnnotatedString {
                append(value)
                if (unit != null) withStyle(typography.bodySm.toSpanStyle()) { append(" $unit") }
            },
            style = if (data.value != null) typography.metricMd else typography.body,
            color = colors.ink,
        )
        data.detail?.let { Text(it, style = typography.caption, color = colors.inkMuted) }
    }
}
