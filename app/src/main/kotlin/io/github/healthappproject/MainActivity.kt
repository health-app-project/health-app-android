// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import io.github.healthappproject.core.HealthCore
import io.github.healthappproject.ui.theme.AppDimens
import io.github.healthappproject.ui.theme.AppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                HealthApp()
            }
        }
    }
}

@Composable
private fun HealthApp() {
    var showAbout by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showAbout) { showAbout = false }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.colors.bg)
            .safeDrawingPadding()
            .padding(AppDimens.space5),
        contentAlignment = Alignment.Center,
    ) {
        if (showAbout) {
            AboutScreen(onBack = { showAbout = false })
        } else {
            Button(onClick = { showAbout = true }) {
                Text(stringResource(R.string.about_title))
            }
        }
    }
}

@Composable
private fun AboutScreen(onBack: () -> Unit) {
    val coreVersion = remember { HealthCore.version() }

    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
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
