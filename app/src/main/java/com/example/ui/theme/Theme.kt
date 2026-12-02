package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

internal val BAQuestDarkColorScheme = darkColorScheme(
    primary = CupertinoPrimaryDark,
    onPrimary = CupertinoOnPrimaryDark,
    primaryContainer = CupertinoPrimaryContainerDark,
    onPrimaryContainer = CupertinoOnPrimaryContainerDark,
    secondary = CupertinoSecondaryDark,
    onSecondary = CupertinoOnSecondaryDark,
    secondaryContainer = CupertinoSecondaryContainerDark,
    onSecondaryContainer = CupertinoOnSecondaryContainerDark,
    tertiary = CupertinoTertiaryDark,
    onTertiary = CupertinoOnTertiaryDark,
    tertiaryContainer = CupertinoTertiaryContainerDark,
    onTertiaryContainer = CupertinoOnTertiaryContainerDark,
    background = CupertinoDarkSurface,
    onBackground = CupertinoDarkOnSurface,
    surface = CupertinoDarkSurface,
    onSurface = CupertinoDarkOnSurface,
    surfaceVariant = CupertinoDarkSurfaceHighest,
    onSurfaceVariant = CupertinoDarkOnSurfaceVariant,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = CupertinoDarkSurfaceLowest,
    surfaceContainerLow = CupertinoDarkSurfaceLow,
    surfaceContainer = CupertinoDarkSurfaceContainer,
    surfaceContainerHigh = CupertinoDarkSurfaceHigh,
    surfaceContainerHighest = CupertinoDarkSurfaceHighest,
    inverseSurface = CupertinoDarkInverseSurface,
    inverseOnSurface = CupertinoDarkInverseOnSurface,
    inversePrimary = CupertinoDarkInversePrimary,
    outline = CupertinoDarkOutline,
    outlineVariant = CupertinoDarkOutlineVariant,
    scrim = BAQuestDarkScrim,
    error = CupertinoErrorDark,
    onError = CupertinoOnErrorDark,
    errorContainer = CupertinoErrorContainerDark,
    onErrorContainer = CupertinoOnErrorContainerDark
)

internal val BAQuestLightColorScheme = lightColorScheme(
    primary = CupertinoPrimaryLight,
    onPrimary = CupertinoOnPrimaryLight,
    primaryContainer = CupertinoPrimaryContainerLight,
    onPrimaryContainer = CupertinoOnPrimaryContainerLight,
    secondary = CupertinoSecondaryLight,
    onSecondary = CupertinoOnSecondaryLight,
    secondaryContainer = CupertinoSecondaryContainerLight,
    onSecondaryContainer = CupertinoOnSecondaryContainerLight,
    tertiary = CupertinoTertiaryLight,
    onTertiary = CupertinoOnTertiaryLight,
    tertiaryContainer = CupertinoTertiaryContainerLight,
    onTertiaryContainer = CupertinoOnTertiaryContainerLight,
    background = CupertinoLightSurface,
    onBackground = CupertinoLightOnSurface,
    surface = CupertinoLightSurface,
    onSurface = CupertinoLightOnSurface,
    surfaceVariant = CupertinoLightSurfaceHighest,
    onSurfaceVariant = CupertinoLightOnSurfaceVariant,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = CupertinoLightSurfaceLowest,
    surfaceContainerLow = CupertinoLightSurfaceLow,
    surfaceContainer = CupertinoLightSurfaceContainer,
    surfaceContainerHigh = CupertinoLightSurfaceHigh,
    surfaceContainerHighest = CupertinoLightSurfaceHighest,
    inverseSurface = CupertinoLightInverseSurface,
    inverseOnSurface = CupertinoLightInverseOnSurface,
    inversePrimary = CupertinoLightInversePrimary,
    outline = CupertinoLightOutline,
    outlineVariant = CupertinoLightOutlineVariant,
    scrim = BAQuestLightScrim,
    error = CupertinoErrorLight,
    onError = CupertinoOnErrorLight,
    errorContainer = CupertinoErrorContainerLight,
    onErrorContainer = CupertinoOnErrorContainerLight
)

/**
 * Theme-aware semantic status and structural colors supplementing Material 3's ColorScheme.
 * All foreground/background pairs are calibrated for WCAG 2.1 AA contrast in both Light and Dark themes.
 */
@Immutable
data class BAQuestExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val info: Color,
    val onInfo: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val cardBorder: Color,
    val scrim: Color
)

internal val BAQuestLightExtendedColors = BAQuestExtendedColors(
    success = CupertinoTertiaryLight,
    onSuccess = CupertinoOnTertiaryLight,
    successContainer = CupertinoTertiaryContainerLight,
    onSuccessContainer = CupertinoOnTertiaryContainerLight,
    warning = BAQuestWarningLight,
    onWarning = BAQuestOnWarningLight,
    warningContainer = BAQuestWarningContainerLight,
    onWarningContainer = BAQuestOnWarningContainerLight,
    info = CupertinoPrimaryLight,
    onInfo = CupertinoOnPrimaryLight,
    infoContainer = CupertinoPrimaryContainerLight,
    onInfoContainer = CupertinoOnPrimaryContainerLight,
    cardBorder = CupertinoLightOutlineVariant,
    scrim = BAQuestLightScrim
)

internal val BAQuestDarkExtendedColors = BAQuestExtendedColors(
    success = CupertinoTertiaryDark,
    onSuccess = CupertinoOnTertiaryDark,
    successContainer = CupertinoTertiaryContainerDark,
    onSuccessContainer = CupertinoOnTertiaryContainerDark,
    warning = BAQuestWarningDark,
    onWarning = BAQuestOnWarningDark,
    warningContainer = BAQuestWarningContainerDark,
    onWarningContainer = BAQuestOnWarningContainerDark,
    info = CupertinoPrimaryDark,
    onInfo = CupertinoOnPrimaryDark,
    infoContainer = CupertinoPrimaryContainerDark,
    onInfoContainer = CupertinoOnPrimaryContainerDark,
    cardBorder = CupertinoDarkOutlineVariant,
    scrim = BAQuestDarkScrim
)

val LocalBAQuestColors = staticCompositionLocalOf { BAQuestLightExtendedColors }

/**
 * Accessor for BA Quest's theme-aware extended semantic colors inside any `@Composable`.
 */
val MaterialTheme.baQuestColors: BAQuestExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalBAQuestColors.current

// Continuous-curve geometry aligned with BAQuestRadii tokens
val BAQuestShapes = Shapes(
    extraSmall = RoundedCornerShape(BAQuestRadii.chip),
    small = RoundedCornerShape(BAQuestRadii.button),
    medium = RoundedCornerShape(BAQuestRadii.card),
    large = RoundedCornerShape(BAQuestRadii.sheet),
    extraLarge = RoundedCornerShape(BAQuestRadii.dialog)
)

@Composable
fun BAQuestTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BAQuestDarkColorScheme else BAQuestLightColorScheme
    val extendedColors = if (darkTheme) BAQuestDarkExtendedColors else BAQuestLightExtendedColors

    CompositionLocalProvider(LocalBAQuestColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BAQuestTypography,
            shapes = BAQuestShapes,
            content = content
        )
    }
}
