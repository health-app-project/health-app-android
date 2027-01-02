// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui

import androidx.activity.compose.BackHandler
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import io.github.healthappproject.R
import io.github.healthappproject.ui.browse.BrowseScreen
import io.github.healthappproject.ui.health.HealthMetric
import io.github.healthappproject.ui.health.HistoryPeriod
import io.github.healthappproject.ui.health.rememberHealthFormat
import io.github.healthappproject.ui.history.HistoryActions
import io.github.healthappproject.ui.history.HistoryScreen
import io.github.healthappproject.ui.measurement.MeasurementActions
import io.github.healthappproject.ui.measurement.MeasurementSheet
import io.github.healthappproject.ui.settings.AboutScreen
import io.github.healthappproject.ui.settings.SettingsScreen
import io.github.healthappproject.ui.today.TodayActions
import io.github.healthappproject.ui.today.TodayScreen
import java.time.LocalDate

@Composable
internal fun HealthApp(state: HealthState, onConnect: (Set<String>) -> Unit) {
    val home = Destination.Home(HealthTab.TODAY)
    var destination by rememberSaveable { mutableStateOf<Destination>(home) }
    val screenState = rememberSaveableStateHolder()
    val format = rememberHealthFormat()
    val goBack = { destination = destination.back() }
    BackHandler(enabled = destination != home && state.draft == null, onBack = goBack)

    val addMeasurement: (HealthMetric) -> Unit = { metric -> state.openMeasurement(metric, null, format) }
    val snackbar = remember { SnackbarHostState() }
    MeasurementMessages(state, snackbar)
    LaunchedEffect(state.added) {
        val added = state.added ?: return@LaunchedEffect
        val period = if (added.date < HistoryPeriod.WEEK.startDate(LocalDate.now())) {
            HistoryPeriod.MONTH
        } else {
            HistoryPeriod.WEEK
        }
        destination = Destination.History(added.metric, destination.activeTab ?: HealthTab.TODAY, period)
        state.added = null
    }

    val bottomBar = destination.activeTab?.let { tab ->
        @Composable { HealthNavigationBar(tab) { destination = Destination.Home(it) } }
    }
    AppSurface(bottomBar, snackbar = { SnackbarHost(snackbar) }) {
        when (val screen = destination) {
            is Destination.Home -> screenState.SaveableStateProvider(screen.tab) {
                val onHistory: (HealthMetric) -> Unit = { destination = Destination.History(it, screen.tab) }
                when (screen.tab) {
                    HealthTab.TODAY -> TodayScreen(
                        state.snapshot,
                        state.summary,
                        state.importing,
                        TodayActions(onConnect, { destination = Destination.Settings }, onHistory, addMeasurement),
                    )

                    HealthTab.BROWSE -> BrowseScreen(onHistory)
                }
            }

            is Destination.History -> HistoryScreen(
                screen,
                state.snapshot,
                state.summary,
                HistoryActions(
                    goBack = goBack,
                    selectPeriod = { destination = screen.copy(period = it) },
                    add = { addMeasurement(screen.metric) },
                    edit = { state.openMeasurement(screen.metric, it, format) },
                ),
            )

            Destination.Settings -> SettingsScreen(goBack) { destination = Destination.About }

            Destination.About -> AboutScreen(goBack)
        }
    }
    ActiveMeasurementSheet(state)
}

@Composable
private fun ActiveMeasurementSheet(state: HealthState) {
    state.draft?.let { draft ->
        val latest = draft.metric.measurement?.let { state.snapshot?.latestMeasurement(it) }
        MeasurementSheet(
            draft,
            latest,
            MeasurementActions(
                state::saveMeasurement,
                state::closeMeasurement,
                state::deleteMeasurement,
            ),
        )
    }
}

@Composable
private fun MeasurementMessages(state: HealthState, snackbar: SnackbarHostState) {
    val removedLabel = stringResource(R.string.measurement_deleted)
    val undoLabel = stringResource(R.string.measurement_undo)
    val saveFailed = stringResource(R.string.measurement_save_failed)
    LaunchedEffect(state.removed) {
        val removal = state.removed ?: return@LaunchedEffect
        val result = snackbar.showSnackbar(removedLabel, actionLabel = undoLabel, duration = SnackbarDuration.Long)
        if (result == SnackbarResult.ActionPerformed) {
            state.restoreMeasurement(
                removal,
            )
        } else {
            state.dismissRemoval(removal)
        }
    }
    LaunchedEffect(state.undoFailed) {
        if (state.undoFailed) {
            snackbar.showSnackbar(saveFailed)
            state.undoFailed = false
        }
    }
}
