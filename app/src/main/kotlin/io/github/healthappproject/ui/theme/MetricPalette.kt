// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import io.github.healthappproject.ui.health.MetricGroup

internal data class MetricPalette(val surface: Color, val marker: Color, val accent: Color)

@Composable
internal fun MetricGroup.palette(): MetricPalette = with(AppTheme.colors) {
    when (this@palette) {
        MetricGroup.MOVEMENT -> MetricPalette(movementTint, movement, movementText)
        MetricGroup.HEART -> MetricPalette(heartTint, heart, heartText)
        MetricGroup.BODY -> MetricPalette(bodyTint, body, bodyText)
    }
}
