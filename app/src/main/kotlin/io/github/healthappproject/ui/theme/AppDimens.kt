// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Spacing, radius and size tokens, in dp. */
internal object AppDimens {
    /** Minimal gap: tight icon and text. */
    val space1: Dp = 4.dp

    /** Gap between an icon and its label, between lines of a block. */
    val space2: Dp = 8.dp

    /** Gap between cards in a grid. */
    val space3: Dp = 12.dp

    /** Padding of compact cards and fields. */
    val space4: Dp = 16.dp

    /** Screen side margin and card padding. */
    val space5: Dp = 20.dp

    /** Gap between screen sections; margin of flow screens. */
    val space6: Dp = 24.dp

    /** Progress bars, recovery key cells. */
    val radiusXs: Dp = 6.dp

    /** Small elements: value chips, the pebble's cut corner. */
    val radiusSm: Dp = 12.dp

    /** Chips, active navigation indicator, segments. */
    val radiusMd: Dp = 16.dp

    /** Callouts and messages. */
    val radiusLg: Dp = 20.dp

    /** Topic and option cards. */
    val radiusXl: Dp = 28.dp

    /** Hero card and chart cards; cut corner in radius-sm (pebble shape). */
    val radius2xl: Dp = 32.dp

    /** Minimum touch target of any interactive element. */
    val sizeTouch: Dp = 48.dp

    /** Primary button height. */
    val sizeButton: Dp = 56.dp

    /** Secondary and text button height. */
    val sizeButtonSm: Dp = 48.dp

    /** Interface icons. */
    val sizeIcon: Dp = 24.dp

    /** Marker pebble before a topic name. */
    val sizePebble: Dp = 12.dp

    /** Top bar height. */
    val sizeTopbar: Dp = 64.dp

    val chartBarGap: Dp = 2.dp
    val chartStroke: Dp = 2.dp
    val weightChartHeight: Dp = 144.dp
    val browseMarker: Dp = 20.dp
}
