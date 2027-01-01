// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.health.connect.client.HealthConnectClient
import io.github.healthappproject.R
import io.github.healthappproject.core.HealthCore
import io.github.healthappproject.healthimport.healthConnectStatus
import io.github.healthappproject.ui.ScrollablePage

@Composable
internal fun SettingsScreen(onBack: () -> Unit, onAbout: () -> Unit) {
    val context = LocalContext.current
    var message by rememberSaveable { mutableStateOf<Int?>(null) }
    ScrollablePage(stringResource(R.string.settings_title), onBack) {
        TextButton(onClick = { message = openHealthSettings(context) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.settings_manage_access), Modifier.weight(1f))
        }
        message?.let {
            Text(stringResource(it), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        TextButton(onClick = onAbout, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.about_title), Modifier.weight(1f))
        }
    }
}

@Composable
internal fun AboutScreen(onBack: () -> Unit) {
    val coreVersion = remember { HealthCore.version() }
    ScrollablePage(stringResource(R.string.about_title), onBack) {
        Text(stringResource(R.string.about_app_version, stringResource(R.string.app_version)))
        Text(stringResource(R.string.about_core_version, coreVersion))
    }
}

private fun openHealthSettings(context: Context): Int? {
    healthConnectStatus(context).message?.let { return it }
    return try {
        context.startActivity(Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS))
        null
    } catch (_: ActivityNotFoundException) {
        R.string.health_connect_unavailable
    } catch (_: SecurityException) {
        R.string.health_connect_unavailable
    }
}
