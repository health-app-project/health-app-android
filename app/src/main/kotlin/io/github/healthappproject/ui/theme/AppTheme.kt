// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

private val LocalAppColors = staticCompositionLocalOf { LightAppColors }
private val LocalAppTypography = staticCompositionLocalOf<AppTypography> {
    error("AppTypography is only available inside AppTheme")
}

private const val DISPLAY_FONT_DIRECTORY = "fonts/atkinson-hyperlegible-next"

/**
 * Root theme for the app. It follows the system light or dark setting (no forced theme
 * and no dynamic colors) and exposes the design tokens through [AppTheme.colors] and
 * [AppTheme.typography], and through Material 3 for the standard components.
 */
@Composable
internal fun AppTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkAppColors else LightAppColors
    val assets = LocalContext.current.assets
    val typography = remember(assets) {
        AppTypography(
            display = FontFamily(
                Font("$DISPLAY_FONT_DIRECTORY/AtkinsonHyperlegibleNext-Regular.ttf", assets, FontWeight.Normal),
                Font("$DISPLAY_FONT_DIRECTORY/AtkinsonHyperlegibleNext-Bold.ttf", assets, FontWeight.Bold),
            ),
            ui = FontFamily.Default,
        )
    }
    CompositionLocalProvider(
        LocalAppColors provides colors,
        LocalAppTypography provides typography,
    ) {
        MaterialTheme(
            colorScheme = colors.toColorScheme(darkTheme),
            typography = typography.toMaterialTypography(),
            shapes = Shapes(
                extraSmall = AppShapes.extraSmall,
                small = AppShapes.small,
                medium = AppShapes.medium,
                large = AppShapes.large,
                extraLarge = AppShapes.extraLarge,
            ),
            content = content,
        )
    }
}

/** Design tokens of the current theme. */
internal object AppTheme {
    val colors: AppColors
        @Composable @ReadOnlyComposable
        get() = LocalAppColors.current

    val typography: AppTypography
        @Composable @ReadOnlyComposable
        get() = LocalAppTypography.current
}

/** Material 3 roles, mapped to the design tokens. */
private fun AppColors.toColorScheme(darkTheme: Boolean): ColorScheme {
    val scheme = if (darkTheme) darkColorScheme() else lightColorScheme()
    return scheme.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryTint,
        onPrimaryContainer = ink,
        secondaryContainer = primaryTint,
        onSecondaryContainer = ink,
        background = bg,
        onBackground = ink,
        surface = bg,
        onSurface = ink,
        surfaceVariant = surface2,
        onSurfaceVariant = inkMuted,
        surfaceContainerLow = surface,
        surfaceContainer = surfaceNav,
        surfaceContainerHigh = surface2,
        surfaceContainerHighest = surface2,
        outline = outline,
        outlineVariant = line,
        error = error,
        onError = onError,
        errorContainer = errorTint,
        onErrorContainer = ink,
        scrim = scrim,
    )
}

/** Text styles used by the Material 3 components used in the app. */
private fun AppTypography.toMaterialTypography(): Typography = Typography(
    bodyLarge = body,
    bodyMedium = bodySm,
    bodySmall = caption,
    labelLarge = button,
    labelMedium = labelSm,
)
