// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.healthimport

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.healthappproject.R
import io.github.healthappproject.ui.theme.AppDimens
import io.github.healthappproject.ui.theme.AppTheme

class HealthPermissionsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                Column(
                    modifier = Modifier.fillMaxSize().background(AppTheme.colors.bg).safeDrawingPadding()
                        .verticalScroll(rememberScrollState()).padding(AppDimens.space5),
                    verticalArrangement = Arrangement.spacedBy(AppDimens.space4),
                ) {
                    Text(stringResource(R.string.health_permissions_title), style = AppTheme.typography.titleScreen)
                    Text(stringResource(R.string.health_permissions_data))
                    Text(stringResource(R.string.health_permissions_history))
                    Text(stringResource(R.string.health_permissions_storage))
                    TextButton(onClick = ::finish) { Text(stringResource(R.string.about_back)) }
                }
            }
        }
    }
}
