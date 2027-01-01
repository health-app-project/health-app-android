// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.healthimport

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import io.github.healthappproject.R
import io.github.healthappproject.ui.AppSurface
import io.github.healthappproject.ui.ScrollablePage
import io.github.healthappproject.ui.theme.AppTheme

class HealthPermissionsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                AppSurface {
                    ScrollablePage(stringResource(R.string.health_permissions_title), ::finish) {
                        Text(stringResource(R.string.health_permissions_data))
                        Text(stringResource(R.string.health_permissions_history))
                        Text(stringResource(R.string.health_permissions_storage))
                    }
                }
            }
        }
    }
}
