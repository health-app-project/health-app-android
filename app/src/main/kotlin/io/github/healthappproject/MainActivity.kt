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
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import io.github.healthappproject.ui.HealthApp
import io.github.healthappproject.ui.HealthState
import io.github.healthappproject.ui.theme.AppTheme
import java.time.LocalDate
import java.time.ZoneId

class MainActivity : ComponentActivity() {
    private val state: HealthState by viewModels()
    private val dateChanges = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val zone = ZoneId.systemDefault()
            if (state.snapshot?.date != LocalDate.now(zone) || state.snapshot?.zone != zone) {
                state.pauseImport()
                state.refreshImport()
            }
        }
    }

    private val permissionRequest = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) {
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) state.refreshImport()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        setContent {
            AppTheme {
                HealthApp(state, onConnect = ::requestHealthPermissions)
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
        state.refreshImport()
    }

    override fun onPause() {
        unregisterReceiver(dateChanges)
        state.pauseImport()
        super.onPause()
    }

    private fun requestHealthPermissions(permissions: Set<String>) {
        try {
            permissionRequest.launch(permissions)
        } catch (_: ActivityNotFoundException) {
            state.refreshImport()
        }
    }
}
