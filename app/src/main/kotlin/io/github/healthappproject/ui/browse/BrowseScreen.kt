// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.healthappproject.R
import io.github.healthappproject.ui.ScrollablePage
import io.github.healthappproject.ui.health.HealthMetric
import io.github.healthappproject.ui.health.MetricGroup
import io.github.healthappproject.ui.theme.AppDimens
import io.github.healthappproject.ui.theme.AppShapes
import io.github.healthappproject.ui.theme.AppTheme
import io.github.healthappproject.ui.theme.palette

private val historyGroups = HealthMetric.entries.filter(HealthMetric::hasHistory).groupBy(HealthMetric::group)

@Composable
internal fun BrowseScreen(onSelect: (HealthMetric) -> Unit) {
    ScrollablePage(stringResource(R.string.browse_title)) {
        historyGroups.forEach { (group, metrics) -> BrowseGroup(group, metrics, onSelect) }
    }
}

@Composable
private fun BrowseGroup(group: MetricGroup, metrics: List<HealthMetric>, onSelect: (HealthMetric) -> Unit) {
    val palette = group.palette()
    Column(
        Modifier.fillMaxWidth().background(palette.surface, AppShapes.extraLarge)
            .padding(horizontal = AppDimens.space5, vertical = AppDimens.space3),
    ) {
        Row(
            modifier = Modifier.padding(vertical = AppDimens.space2),
            horizontalArrangement = Arrangement.spacedBy(AppDimens.space3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(AppDimens.browseMarker).background(palette.marker, AppShapes.Pebble))
            Text(
                stringResource(group.label),
                modifier = Modifier.semantics { heading() },
                style = AppTheme.typography.title,
                color = palette.accent,
            )
        }
        metrics.forEachIndexed { index, metric ->
            if (index > 0) HorizontalDivider(color = AppTheme.colors.line)
            BrowseRow(metric) { onSelect(metric) }
        }
    }
}

@Composable
private fun BrowseRow(metric: HealthMetric, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = AppDimens.sizeTouch)
            .clickable(role = Role.Button, onClick = onClick).padding(vertical = AppDimens.space2),
        horizontalArrangement = Arrangement.spacedBy(AppDimens.space2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(metric.title), modifier = Modifier.weight(1f), style = AppTheme.typography.body)
        Icon(
            painterResource(R.drawable.ic_chevron),
            contentDescription = null,
            modifier = Modifier.size(AppDimens.sizeIcon),
            tint = AppTheme.colors.inkMuted,
        )
    }
}
