// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject

import android.content.ActivityNotFoundException
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import io.github.healthappproject.core.HealthDatabaseStore
import io.github.healthappproject.healthimport.ForegroundHealthImport
import io.github.healthappproject.healthimport.HealthConnectStatus
import io.github.healthappproject.healthimport.ImportSummary
import io.github.healthappproject.healthimport.attemptImport
import io.github.healthappproject.ui.AppSurface
import io.github.healthappproject.ui.health.HealthMetric
import io.github.healthappproject.ui.health.HealthSnapshot
import io.github.healthappproject.ui.health.readHealthSnapshot
import io.github.healthappproject.ui.history.HistoryScreen
import io.github.healthappproject.ui.settings.AboutScreen
import io.github.healthappproject.ui.settings.SettingsScreen
import io.github.healthappproject.ui.theme.AppTheme
import io.github.healthappproject.ui.today.TodayActions
import io.github.healthappproject.ui.today.TodayScreen
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.Serializable
import java.time.LocalDate
import java.time.ZoneId

class MainActivity : ComponentActivity() {
    private val foregroundImport by lazy { ForegroundHealthImport(this) }
    private val databaseStore by lazy { HealthDatabaseStore(this) }
    private var today by mutableStateOf<HealthSnapshot?>(null)
    private var summary by mutableStateOf<ImportSummary?>(null)
    private var importing by mutableStateOf(false)
    private var importJob: Job? = null
    private val permissionRequest = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) {
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) refreshImport()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                HealthApp(today, summary, importing, onConnect = ::requestHealthPermissions)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshImport()
    }

    override fun onPause() {
        importJob?.cancel()
        importJob = null
        importing = false
        super.onPause()
    }

    private fun refreshImport() {
        if (importJob?.isActive == true) return
        importJob = lifecycleScope.launch {
            importing = true
            val zone = ZoneId.systemDefault()
            val stored = attemptImport { databaseStore.readHealthSnapshot(LocalDate.now(zone), zone) }
            if (stored != null) today = stored
            summary = attemptImport { foregroundImport.refresh() }
                ?: (summary ?: ImportSummary(HealthConnectStatus.AVAILABLE)).copy(failed = true)
            val refreshed = attemptImport { databaseStore.readHealthSnapshot(LocalDate.now(zone), zone) }
            if (refreshed != null) {
                today = refreshed
            } else {
                summary = summary?.copy(failed = true)
            }
            importing = false
        }
    }

    private fun requestHealthPermissions(permissions: Set<String>) {
        try {
            permissionRequest.launch(permissions)
        } catch (_: ActivityNotFoundException) {
            refreshImport()
        }
    }
}

private sealed interface Destination : Serializable {
    data object Today : Destination
    data object Settings : Destination
    data object About : Destination
    data class History(val metric: HealthMetric) : Destination
}

@Composable
private fun HealthApp(
    today: HealthSnapshot?,
    summary: ImportSummary?,
    importing: Boolean,
    onConnect: (Set<String>) -> Unit,
) {
    var destination by rememberSaveable { mutableStateOf<Destination>(Destination.Today) }
    val screenState = rememberSaveableStateHolder()
    val goBack = {
        destination = if (destination == Destination.About) Destination.Settings else Destination.Today
    }
    BackHandler(enabled = destination != Destination.Today, onBack = goBack)

    AppSurface {
        when (val screen = destination) {
            Destination.Today -> screenState.SaveableStateProvider("today") {
                TodayScreen(
                    today,
                    summary,
                    importing,
                    TodayActions(
                        onConnect,
                        openSettings = { destination = Destination.Settings },
                        openHistory = { destination = Destination.History(it) },
                    ),
                )
            }

            Destination.Settings -> SettingsScreen(goBack) { destination = Destination.About }

            Destination.About -> AboutScreen(goBack)

            is Destination.History -> HistoryScreen(screen.metric, today, goBack)
        }
    }
}
