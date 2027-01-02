// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.github.healthappproject.ui.theme.AppDimens
import io.github.healthappproject.ui.theme.AppTheme

@Composable
internal fun HealthNavigationBar(activeTab: HealthTab, onSelect: (HealthTab) -> Unit) {
    val colors = AppTheme.colors
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = colors.primary,
        selectedTextColor = colors.primary,
        indicatorColor = colors.primaryTint,
        unselectedIconColor = colors.inkMuted,
        unselectedTextColor = colors.inkMuted,
    )
    NavigationBar(
        containerColor = colors.surfaceNav,
        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
    ) {
        HealthTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == activeTab,
                onClick = { onSelect(tab) },
                icon = {
                    Icon(
                        painterResource(tab.icon),
                        contentDescription = null,
                        Modifier.size(AppDimens.sizeIcon),
                    )
                },
                label = { Text(stringResource(tab.label), style = AppTheme.typography.labelSm) },
                colors = itemColors,
            )
        }
    }
}
