// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject

import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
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
import androidx.core.content.ContextCompat
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import io.github.healthappproject.core.HealthDatabaseStore
import io.github.healthappproject.healthimport.ForegroundHealthImport
import io.github.healthappproject.healthimport.HealthConnectStatus
import io.github.healthappproject.healthimport.ImportSummary
import io.github.healthappproject.healthimport.attemptImport
import io.github.healthappproject.ui.AppSurface
import io.github.healthappproject.ui.Destination
import io.github.healthappproject.ui.HealthNavigationBar
import io.github.healthappproject.ui.HealthTab
import io.github.healthappproject.ui.browse.BrowseScreen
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
import java.time.LocalDate
import java.time.ZoneId

class MainActivity : ComponentActivity() {
    private val foregroundImport by lazy { ForegroundHealthImport(this) }
    private val databaseStore by lazy { HealthDatabaseStore(this) }
    private var snapshot by mutableStateOf<HealthSnapshot?>(null)
    private var summary by mutableStateOf<ImportSummary?>(null)
    private var importing by mutableStateOf(false)
    private var importJob: Job? = null
    private val dateChanges = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val zone = ZoneId.systemDefault()
            if (snapshot?.date != LocalDate.now(zone) || snapshot?.zone != zone) {
                importJob?.cancel()
                refreshImport()
            }
        }
    }

    private val permissionRequest = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) {
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) refreshImport()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        setContent {
            AppTheme {
                HealthApp(snapshot, summary, importing, onConnect = ::requestHealthPermissions)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val filter = IntentFilter(Intent.ACTION_DATE_CHANGED).apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(this, dateChanges, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        refreshImport()
    }

    override fun onPause() {
        unregisterReceiver(dateChanges)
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
            if (stored != null) snapshot = stored
            summary = attemptImport { foregroundImport.refresh() }
                ?: (summary ?: ImportSummary(HealthConnectStatus.AVAILABLE)).copy(failed = true)
            val refreshed = attemptImport { databaseStore.readHealthSnapshot(LocalDate.now(zone), zone) }
            if (refreshed != null) {
                snapshot = refreshed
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

@Composable
private fun HealthApp(
    snapshot: HealthSnapshot?,
    summary: ImportSummary?,
    importing: Boolean,
    onConnect: (Set<String>) -> Unit,
) {
    val home = Destination.Home(HealthTab.TODAY)
    var destination by rememberSaveable { mutableStateOf<Destination>(home) }
    val screenState = rememberSaveableStateHolder()
    val goBack = { destination = destination.back() }
    BackHandler(enabled = destination != home, onBack = goBack)

    val bottomBar = destination.activeTab?.let { tab ->
        @Composable { HealthNavigationBar(tab) { destination = Destination.Home(it) } }
    }
    AppSurface(bottomBar) {
        when (val screen = destination) {
            is Destination.Home -> screenState.SaveableStateProvider(screen.tab) {
                val onHistory: (HealthMetric) -> Unit = { destination = Destination.History(it, screen.tab) }
                when (screen.tab) {
                    HealthTab.TODAY -> TodayScreen(
                        snapshot,
                        summary,
                        importing,
                        TodayActions(onConnect, { destination = Destination.Settings }, onHistory),
                    )

                    HealthTab.BROWSE -> BrowseScreen(onHistory)
                }
            }

            is Destination.History -> HistoryScreen(screen.metric, snapshot, summary, goBack)

            Destination.Settings -> SettingsScreen(goBack) { destination = Destination.About }

            Destination.About -> AboutScreen(goBack)
        }
    }
}
