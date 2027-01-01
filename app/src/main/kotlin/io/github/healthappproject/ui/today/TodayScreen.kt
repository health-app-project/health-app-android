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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.healthappproject.R
import io.github.healthappproject.healthimport.HealthConnectStatus
import io.github.healthappproject.healthimport.ImportSummary
import io.github.healthappproject.ui.theme.AppDimens
import io.github.healthappproject.ui.theme.AppShapes
import io.github.healthappproject.ui.theme.AppTheme
import java.time.LocalDate
import java.util.Date

@Composable
internal fun TodayScreen(
    data: TodayData?,
    summary: ImportSummary?,
    importing: Boolean,
    onConnect: (Set<String>) -> Unit,
    onAbout: () -> Unit,
) {
    val date = data?.date ?: LocalDate.now()
    val format = TodayFormat(LocalConfiguration.current.locales[0])
    val showWelcome = data?.hasStoredData == false && summary?.connected == false
    val showCards = data?.hasStoredData == true || summary?.connected == true

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val singleColumn = maxWidth < AppDimens.sizeTopbar * LocalDensity.current.fontScale * CARD_GRID_WIDTH
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
                .padding(horizontal = AppDimens.space5, vertical = AppDimens.space4),
            verticalArrangement = if (showWelcome) Arrangement.SpaceBetween else Arrangement.spacedBy(AppDimens.space6),
        ) {
            TodayHeader(date, format, onAbout)
            when {
                showWelcome -> WelcomeContent()
                showCards && data != null -> TodayCards(data, format, singleColumn)
            }
            ImportControls(summary, importing, onConnect)
            if (showCards && data != null) TodayFooter(data, format)
        }
    }
}

@Composable
private fun TodayHeader(date: LocalDate, format: TodayFormat, onAbout: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.space3), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.today_title),
                modifier = Modifier.semantics { heading() },
                style = AppTheme.typography.titleScreen,
            )
            Text(format.day(date), style = AppTheme.typography.body, color = AppTheme.colors.inkMuted)
        }
        IconButton(
            onClick = onAbout,
            modifier = Modifier.size(AppDimens.sizeTouch).background(AppTheme.colors.surface2, CircleShape),
        ) {
            Icon(
                painterResource(R.drawable.ic_about),
                contentDescription = stringResource(R.string.about_title),
                modifier = Modifier.size(AppDimens.sizeIcon),
            )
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
    val providerMessage = when (summary?.status) {
        HealthConnectStatus.INSTALL_OR_UPDATE -> stringResource(R.string.health_connect_install_or_update)
        HealthConnectStatus.UNAVAILABLE -> stringResource(R.string.health_connect_unavailable)
        else -> null
    }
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
private fun TodayFooter(data: TodayData, format: TodayFormat) {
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
