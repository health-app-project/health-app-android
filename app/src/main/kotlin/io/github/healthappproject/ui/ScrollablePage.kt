// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.healthappproject.R
import io.github.healthappproject.ui.theme.AppDimens
import io.github.healthappproject.ui.theme.AppTheme

@Composable
internal fun AppSurface(
    bottomBar: (@Composable () -> Unit)? = null,
    snackbar: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val safeDrawing = WindowInsets.safeDrawing
    val contentInsets = if (bottomBar == null) {
        safeDrawing
    } else {
        safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    }
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = AppTheme.colors.bg,
        contentColor = AppTheme.colors.ink,
    ) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth().windowInsetsPadding(contentInsets)) {
                content()
                if (snackbar != null) Box(Modifier.align(Alignment.BottomCenter)) { snackbar() }
            }
            bottomBar?.invoke()
        }
    }
}

@Composable
internal fun ScrollablePage(
    title: String,
    onBack: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(AppDimens.space5),
        verticalArrangement = Arrangement.spacedBy(AppDimens.space4),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppDimens.space2),
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.size(AppDimens.sizeTouch)) {
                    Icon(
                        painterResource(R.drawable.ic_back),
                        contentDescription = stringResource(R.string.about_back),
                        modifier = Modifier.size(AppDimens.sizeIcon),
                    )
                }
            }
            PageTitle(title, Modifier.weight(1f))
            action?.invoke()
        }
        content()
    }
}

@Composable
internal fun PageTitle(title: String, modifier: Modifier = Modifier) {
    Text(title, modifier = modifier.semantics { heading() }, style = AppTheme.typography.titleScreen)
}

@Composable
internal fun RoundHeaderButton(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(AppDimens.sizeTouch).background(AppTheme.colors.surface2, CircleShape),
    ) {
        Icon(painterResource(icon), contentDescription = label, modifier = Modifier.size(AppDimens.sizeIcon))
    }
}
