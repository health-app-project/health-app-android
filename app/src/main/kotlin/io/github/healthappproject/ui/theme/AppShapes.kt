// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Shape

/** Shapes of the design system, built from the radius and pebble tokens. */
internal object AppShapes {
    val extraSmall: CornerBasedShape = RoundedCornerShape(AppDimens.radiusXs)
    val small: CornerBasedShape = RoundedCornerShape(AppDimens.radiusSm)
    val medium: CornerBasedShape = RoundedCornerShape(AppDimens.radiusMd)
    val large: CornerBasedShape = RoundedCornerShape(AppDimens.radiusLg)
    val extraLarge: CornerBasedShape = RoundedCornerShape(AppDimens.radiusXl)
    val measurementSheet: CornerBasedShape = RoundedCornerShape(
        topStart = AppDimens.radiusXl,
        topEnd = AppDimens.radiusXl,
    )

    /** Marker pebble before a topic name. */
    val Pebble: Shape = pebble(AppPebbles.pebbleA)

    /** Pebble variants for compositions of several pebbles. */
    val PebbleB: Shape = pebble(AppPebbles.pebbleB)
    val PebbleC: Shape = pebble(AppPebbles.pebbleC)

    /** Hero card: three corners in radius-2xl, the cut corner (bottom start) in radius-sm. */
    val HeroCard: Shape = RoundedCornerShape(
        topStart = AppDimens.radius2xl,
        topEnd = AppDimens.radius2xl,
        bottomEnd = AppDimens.radius2xl,
        bottomStart = AppDimens.radiusSm,
    )
}

/**
 * Draws a CSS elliptical border-radius. As in CSS, when two radii on the same side add up to
 * more than that side, every radius is scaled down by the same factor.
 */
private fun pebble(radii: PebbleRadii): Shape = GenericShape { size, _ ->
    val scale = minOf(
        1f,
        1f / (radii.topLeftX + radii.topRightX),
        1f / (radii.bottomLeftX + radii.bottomRightX),
        1f / (radii.topLeftY + radii.bottomLeftY),
        1f / (radii.topRightY + radii.bottomRightY),
    )
    fun corner(x: Float, y: Float) = CornerRadius(x * size.width * scale, y * size.height * scale)
    addRoundRect(
        RoundRect(
            left = 0f,
            top = 0f,
            right = size.width,
            bottom = size.height,
            topLeftCornerRadius = corner(radii.topLeftX, radii.topLeftY),
            topRightCornerRadius = corner(radii.topRightX, radii.topRightY),
            bottomRightCornerRadius = corner(radii.bottomRightX, radii.bottomRightY),
            bottomLeftCornerRadius = corner(radii.bottomLeftX, radii.bottomLeftY),
        ),
    )
}
