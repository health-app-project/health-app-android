// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.healthappproject.R
import io.github.healthappproject.ui.theme.AppDimens
import io.github.healthappproject.ui.theme.AppTheme

@Composable
internal fun AppSurface(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = AppTheme.colors.bg,
        contentColor = AppTheme.colors.ink,
    ) {
        Box(Modifier.fillMaxSize().safeDrawingPadding()) { content() }
    }
}

@Composable
internal fun ScrollablePage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(AppDimens.space5),
        verticalArrangement = Arrangement.spacedBy(AppDimens.space4),
    ) {
        Column {
            TextButton(onClick = onBack) { Text(stringResource(R.string.about_back)) }
            PageTitle(title)
        }
        content()
    }
}

@Composable
internal fun PageTitle(title: String) {
    Text(title, modifier = Modifier.semantics { heading() }, style = AppTheme.typography.titleScreen)
}
