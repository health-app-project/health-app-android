// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.today

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.healthappproject.R
import io.github.healthappproject.healthimport.HealthConnectStatus
import io.github.healthappproject.healthimport.ImportSummary
import io.github.healthappproject.ui.PageTitle
import io.github.healthappproject.ui.RoundHeaderButton
import io.github.healthappproject.ui.health.HealthFormat
import io.github.healthappproject.ui.health.HealthMetric
import io.github.healthappproject.ui.health.HealthSnapshot
import io.github.healthappproject.ui.health.editableMetrics
import io.github.healthappproject.ui.health.rememberHealthFormat
import io.github.healthappproject.ui.theme.AppDimens
import io.github.healthappproject.ui.theme.AppShapes
import io.github.healthappproject.ui.theme.AppTheme
import java.time.LocalDate
import java.util.Date

@Composable
internal fun TodayScreen(data: HealthSnapshot?, summary: ImportSummary?, importing: Boolean, actions: TodayActions) {
    val date = data?.date ?: LocalDate.now()
    val format = rememberHealthFormat()
    val showWelcome = data?.hasStoredData == false && summary?.connected == false
    val showCards = data?.hasStoredData == true || summary?.connected == true

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val singleColumn = maxWidth < AppDimens.sizeTopbar * LocalDensity.current.fontScale * CARD_GRID_WIDTH
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
                .padding(horizontal = AppDimens.space5, vertical = AppDimens.space4),
            verticalArrangement = if (showWelcome) Arrangement.SpaceBetween else Arrangement.spacedBy(AppDimens.space6),
        ) {
            TodayHeader(date, format, actions)
            when {
                showWelcome -> WelcomeContent()
                showCards && data != null -> TodayCards(data, format, singleColumn, summary, actions.openHistory)
            }
            ImportControls(summary, importing, actions.connect)
            if (showCards && data != null) TodayFooter(data, format)
        }
    }
}

@Composable
private fun TodayHeader(date: LocalDate, format: HealthFormat, actions: TodayActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.space3), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            PageTitle(stringResource(R.string.today_title))
            Text(format.day(date), style = AppTheme.typography.body, color = AppTheme.colors.inkMuted)
        }
        AddMeasurementMenu(actions.addMeasurement)
        RoundHeaderButton(R.drawable.ic_settings, stringResource(R.string.settings_title), actions.openSettings)
    }
}

@Composable
private fun AddMeasurementMenu(onAdd: (HealthMetric) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        RoundHeaderButton(R.drawable.ic_add, stringResource(R.string.measurement_add)) { expanded = true }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = AppShapes.medium,
            containerColor = AppTheme.colors.surface,
        ) {
            editableMetrics.forEach { metric ->
                DropdownMenuItem(
                    text = { Text(stringResource(metric.title), style = AppTheme.typography.body) },
                    onClick = {
                        expanded = false
                        onAdd(metric)
                    },
                )
            }
        }
    }
}

@Composable
private fun WelcomeContent() {
    Column(
        modifier = Modifier.padding(vertical = AppDimens.space6),
        verticalArrangement = Arrangement.spacedBy(AppDimens.space4),
    ) {
        val colors = AppTheme.colors
        Box(
            Modifier.align(Alignment.CenterHorizontally)
                .size(width = AppDimens.sizeButton * 3, height = AppDimens.sizeTopbar * 2),
        ) {
            Box(
                Modifier.align(Alignment.CenterStart).size(AppDimens.sizeButton * 2)
                    .background(colors.movement, AppShapes.Pebble),
            )
            Box(
                Modifier.align(Alignment.TopEnd).size(AppDimens.sizeTopbar)
                    .background(colors.heart, AppShapes.PebbleB),
            )
            Box(
                Modifier.align(Alignment.BottomEnd).size(AppDimens.sizeButtonSm)
                    .background(colors.body, AppShapes.PebbleC),
            )
        }
        Text(
            stringResource(R.string.today_welcome_title),
            modifier = Modifier.padding(top = AppDimens.space4).semantics { heading() },
            style = AppTheme.typography.headline,
        )
        Text(stringResource(R.string.today_welcome_description), style = AppTheme.typography.bodyLg)
        Text(
            stringResource(R.string.today_welcome_privacy),
            style = AppTheme.typography.body,
            color = colors.inkMuted,
        )
    }
}

@Composable
private fun ImportControls(summary: ImportSummary?, importing: Boolean, onConnect: (Set<String>) -> Unit) {
    val permissions = summary?.takeIf { it.status == HealthConnectStatus.AVAILABLE }?.missingPermissions.orEmpty()
    val providerMessage = summary?.status?.message?.let { stringResource(it) }
    val progress = if (importing) stringResource(R.string.health_connect_importing) else null
    val failure = if (summary?.failed == true) stringResource(R.string.health_connect_import_failed) else null
    val messages = listOfNotNull(providerMessage, progress, failure)
    if (permissions.isEmpty() && messages.isEmpty()) return

    Column(
        verticalArrangement = Arrangement.spacedBy(AppDimens.space2),
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        if (permissions.isNotEmpty()) {
            Button(
                onClick = { onConnect(permissions) },
                modifier = Modifier.fillMaxWidth().heightIn(min = AppDimens.sizeButton),
                enabled = !importing,
            ) {
                Text(stringResource(R.string.health_connect_connect))
            }
        }
        messages.forEach { Text(it) }
    }
}

@Composable
private fun TodayFooter(data: HealthSnapshot, format: HealthFormat) {
    val privacy = stringResource(R.string.today_footer)
    val updated = data.lastImport?.let { lastImport ->
        val time = DateFormat.getTimeFormat(LocalContext.current).format(Date.from(lastImport.toInstant()))
        if (lastImport.toLocalDate() == data.date) {
            stringResource(R.string.today_updated_today, time)
        } else {
            stringResource(R.string.today_updated_on, format.measurementDay(lastImport.toLocalDate(), data.date), time)
        }
    }
    Text(
        listOfNotNull(privacy, updated).joinToString(" "),
        style = AppTheme.typography.caption,
        color = AppTheme.colors.inkMuted,
    )
}

// With the screen margins included, five top-bar widths fit two readable metric cards at default text size.
private const val CARD_GRID_WIDTH = 5
