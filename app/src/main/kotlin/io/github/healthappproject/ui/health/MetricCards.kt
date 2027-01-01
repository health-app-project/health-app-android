// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.health

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import io.github.healthappproject.R
import io.github.healthappproject.ui.theme.AppDimens
import io.github.healthappproject.ui.theme.AppShapes
import io.github.healthappproject.ui.theme.AppTheme

@Composable
internal fun MetricHero(
    reading: MetricReading,
    modifier: Modifier = Modifier,
    showLabel: Boolean = false,
    chart: @Composable () -> Unit = {},
) {
    val (_, _, heading) = reading.metric.group.palette()
    CompositionLocalProvider(LocalContentColor provides AppTheme.colors.onGroup) {
        Column(
            modifier = Modifier.fillMaxWidth().background(heading, AppShapes.HeroCard).clip(AppShapes.HeroCard)
                .then(modifier).padding(AppDimens.space5),
            verticalArrangement = Arrangement.spacedBy(AppDimens.space3),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(AppDimens.space1)) {
                if (showLabel) Text(stringResource(reading.metric.title), style = AppTheme.typography.label)
                MetricFigure(reading, hero = true)
                reading.detail?.let { Text(it, style = AppTheme.typography.bodySm) }
            }
            chart()
        }
    }
}

@Composable
internal fun MetricCard(reading: MetricReading, modifier: Modifier, onOpen: (() -> Unit)?) {
    val (background, marker, label) = reading.metric.group.palette()
    Column(
        modifier = modifier.background(background, AppShapes.extraLarge).clip(AppShapes.extraLarge)
            .cardDescription(reading.description(), onOpen).padding(AppDimens.space4),
        verticalArrangement = Arrangement.spacedBy(AppDimens.space2),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppDimens.space2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(AppDimens.sizePebble).background(marker, AppShapes.Pebble))
            Text(stringResource(reading.metric.title), style = AppTheme.typography.label, color = label)
        }
        MetricFigure(reading)
        reading.detail?.let { Text(it, style = AppTheme.typography.caption, color = AppTheme.colors.inkMuted) }
    }
}

@Composable
internal fun Modifier.cardDescription(description: String, onOpen: (() -> Unit)?): Modifier {
    val action = if (onOpen == null) {
        this
    } else {
        clickable(role = Role.Button, onClickLabel = stringResource(R.string.history_open), onClick = onOpen)
    }
    return action.clearAndSetSemantics { contentDescription = description }
}

@Composable
private fun MetricFigure(reading: MetricReading, hero: Boolean = false) {
    val typography = AppTheme.typography
    val unit = reading.unit()
    val value = reading.value ?: stringResource(R.string.today_no_data)
    val style = when {
        hero -> if (reading.value == null) typography.title else typography.metricXl
        reading.value == null -> typography.body
        else -> typography.metricMd
    }
    Text(
        buildAnnotatedString {
            append(value)
            if (unit != null) withStyle(typography.bodySm.toSpanStyle()) { append(" $unit") }
        },
        style = style,
    )
}

@Composable
private fun MetricGroup.palette() = with(AppTheme.colors) {
    when (this@palette) {
        MetricGroup.MOVEMENT -> Triple(movementTint, movement, movementText)
        MetricGroup.HEART -> Triple(heartTint, heart, heartText)
        MetricGroup.BODY -> Triple(bodyTint, body, bodyText)
    }
}
