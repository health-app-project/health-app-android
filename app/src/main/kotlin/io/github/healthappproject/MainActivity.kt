// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject

import android.content.ActivityNotFoundException
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import io.github.healthappproject.core.HealthCore
import io.github.healthappproject.core.HealthDatabaseStore
import io.github.healthappproject.healthimport.ForegroundHealthImport
import io.github.healthappproject.healthimport.HealthConnectStatus
import io.github.healthappproject.healthimport.ImportSummary
import io.github.healthappproject.healthimport.attemptImport
import io.github.healthappproject.ui.theme.AppDimens
import io.github.healthappproject.ui.theme.AppTheme
import io.github.healthappproject.ui.today.TodayData
import io.github.healthappproject.ui.today.TodayScreen
import io.github.healthappproject.ui.today.readToday
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

class MainActivity : ComponentActivity() {
    private val foregroundImport by lazy { ForegroundHealthImport(this) }
    private val databaseStore by lazy { HealthDatabaseStore(this) }
    private var today by mutableStateOf<TodayData?>(null)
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
            val stored = attemptImport { databaseStore.readToday(LocalDate.now(zone), zone) }
            if (stored != null) today = stored
            summary = attemptImport { foregroundImport.refresh() }
                ?: (summary ?: ImportSummary(HealthConnectStatus.AVAILABLE)).copy(failed = true)
            val refreshed = attemptImport { databaseStore.readToday(LocalDate.now(zone), zone) }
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

@Composable
private fun HealthApp(
    today: TodayData?,
    summary: ImportSummary?,
    importing: Boolean,
    onConnect: (Set<String>) -> Unit,
) {
    var showAbout by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showAbout) { showAbout = false }

    Surface(modifier = Modifier.fillMaxSize(), color = AppTheme.colors.bg, contentColor = AppTheme.colors.ink) {
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentAlignment = Alignment.Center,
        ) {
            if (showAbout) {
                AboutScreen(onBack = { showAbout = false })
            } else {
                TodayScreen(today, summary, importing, onConnect, onAbout = { showAbout = true })
            }
        }
    }
}

@Composable
private fun AboutScreen(onBack: () -> Unit) {
    val coreVersion = remember { HealthCore.version() }

    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(AppDimens.space5),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppDimens.space4),
    ) {
        Text(stringResource(R.string.about_title), style = AppTheme.typography.titleScreen)
        Text(stringResource(R.string.about_app_version, stringResource(R.string.app_version)))
        Text(stringResource(R.string.about_core_version, coreVersion))
        TextButton(onClick = onBack) {
            Text(stringResource(R.string.about_back))
        }
    }
}
