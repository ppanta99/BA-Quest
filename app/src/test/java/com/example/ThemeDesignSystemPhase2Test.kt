package com.example

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BAQuestDarkColorScheme
import com.example.ui.theme.BAQuestDarkExtendedColors
import com.example.ui.theme.BAQuestExtendedColors
import com.example.ui.theme.BAQuestLightColorScheme
import com.example.ui.theme.BAQuestLightExtendedColors
import com.example.ui.theme.BAQuestMonoLabelStyle
import com.example.ui.theme.BAQuestRadii
import com.example.ui.theme.BAQuestSpacing
import com.example.ui.theme.BAQuestTouchTargets
import com.example.ui.theme.BAQuestTypography
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class ThemeDesignSystemPhase2Test {

    @Test
    fun lightColorScheme_meetsWcagAaContrastAndBlueWhiteIdentity() {
        assertEquals(Color(0xFF0866C6), BAQuestLightColorScheme.primary)
        assertEquals(Color(0xFFF5F6FA), BAQuestLightColorScheme.surface)
        assertEquals(Color(0xFFFFFFFF), BAQuestLightColorScheme.surfaceContainerLowest)
        assertEquals(Color(0xFF1F2937), BAQuestLightColorScheme.onSurface)
        assertEquals(Color.Transparent, BAQuestLightColorScheme.surfaceTint)

        assertColorSchemeMeetsWcagAa("Light", BAQuestLightColorScheme)
        assertExtendedColorsMeetWcagAa("Light", BAQuestLightExtendedColors, BAQuestLightColorScheme)
    }

    @Test
    fun darkColorScheme_meetsWcagAaContrastAcrossAllSemanticPairs() {
        assertEquals(Color(0xFF0F141D), BAQuestDarkColorScheme.surface)
        assertEquals(Color.Transparent, BAQuestDarkColorScheme.surfaceTint)

        assertColorSchemeMeetsWcagAa("Dark", BAQuestDarkColorScheme)
        assertExtendedColorsMeetWcagAa("Dark", BAQuestDarkExtendedColors, BAQuestDarkColorScheme)
    }

    @Test
    fun typography_allMaterial3StylesUseInterAndAccessibleFloor() {
        val allStyles = listOf(
            "displayLarge" to BAQuestTypography.displayLarge,
            "displayMedium" to BAQuestTypography.displayMedium,
            "displaySmall" to BAQuestTypography.displaySmall,
            "headlineLarge" to BAQuestTypography.headlineLarge,
            "headlineMedium" to BAQuestTypography.headlineMedium,
            "headlineSmall" to BAQuestTypography.headlineSmall,
            "titleLarge" to BAQuestTypography.titleLarge,
            "titleMedium" to BAQuestTypography.titleMedium,
            "titleSmall" to BAQuestTypography.titleSmall,
            "bodyLarge" to BAQuestTypography.bodyLarge,
            "bodyMedium" to BAQuestTypography.bodyMedium,
            "bodySmall" to BAQuestTypography.bodySmall,
            "labelLarge" to BAQuestTypography.labelLarge,
            "labelMedium" to BAQuestTypography.labelMedium,
            "labelSmall" to BAQuestTypography.labelSmall
        )

        allStyles.forEach { (name, style) ->
            assertEquals("$name must use InterFontFamily", InterFontFamily, style.fontFamily)
            assertTrue("$name fontSize must be >= 12sp", style.fontSize >= 12.sp)
            assertTrue("$name lineHeight must exceed fontSize", style.lineHeight > style.fontSize)
        }

        assertTrue(BAQuestTypography.bodyLarge.fontSize > BAQuestTypography.bodyMedium.fontSize)
        assertTrue(BAQuestTypography.bodyMedium.fontSize > BAQuestTypography.bodySmall.fontSize)
        assertTrue(BAQuestTypography.bodySmall.fontSize >= BAQuestTypography.labelMedium.fontSize)

        assertEquals(JetBrainsMonoFontFamily, BAQuestMonoLabelStyle.fontFamily)
        assertTrue(BAQuestMonoLabelStyle.fontSize >= 12.sp)
    }

    @Test
    fun designTokens_followSpacingGridAndMinimumTouchTarget() {
        assertTrue(BAQuestTouchTargets.MinTarget >= 48.dp)
        assertTrue(BAQuestTouchTargets.IconButtonSize >= 48.dp)
        assertTrue(BAQuestTouchTargets.CompactButtonHeight >= 48.dp)

        assertEquals(4.dp, BAQuestSpacing.xs)
        assertEquals(8.dp, BAQuestSpacing.sm)
        assertEquals(16.dp, BAQuestSpacing.md)
        assertEquals(24.dp, BAQuestSpacing.section)
        assertEquals(32.dp, BAQuestSpacing.lg)

        assertTrue(BAQuestRadii.chip < BAQuestRadii.button)
        assertTrue(BAQuestRadii.button < BAQuestRadii.card)
        assertTrue(BAQuestRadii.card < BAQuestRadii.sheet)
    }

    private fun assertColorSchemeMeetsWcagAa(label: String, scheme: ColorScheme) {
        val textPairs = listOf(
            "onPrimary on primary" to (scheme.onPrimary to scheme.primary),
            "onPrimaryContainer on primaryContainer" to (scheme.onPrimaryContainer to scheme.primaryContainer),
            "onSecondary on secondary" to (scheme.onSecondary to scheme.secondary),
            "onSecondaryContainer on secondaryContainer" to (scheme.onSecondaryContainer to scheme.secondaryContainer),
            "onTertiary on tertiary" to (scheme.onTertiary to scheme.tertiary),
            "onTertiaryContainer on tertiaryContainer" to (scheme.onTertiaryContainer to scheme.tertiaryContainer),
            "onError on error" to (scheme.onError to scheme.error),
            "onErrorContainer on errorContainer" to (scheme.onErrorContainer to scheme.errorContainer),
            "onBackground on background" to (scheme.onBackground to scheme.background),
            "onSurface on surface" to (scheme.onSurface to scheme.surface),
            "onSurface on surfaceContainerLowest" to (scheme.onSurface to scheme.surfaceContainerLowest),
            "onSurfaceVariant on surface" to (scheme.onSurfaceVariant to scheme.surface),
            "onSurfaceVariant on surfaceContainerLowest" to (scheme.onSurfaceVariant to scheme.surfaceContainerLowest),
            "onSurfaceVariant on surfaceContainerHighest" to (scheme.onSurfaceVariant to scheme.surfaceContainerHighest),
            "primary on surface" to (scheme.primary to scheme.surface),
            "primary on surfaceContainerLowest" to (scheme.primary to scheme.surfaceContainerLowest),
            "tertiary on surface" to (scheme.tertiary to scheme.surface),
            "error on surface" to (scheme.error to scheme.surface),
            "inverseOnSurface on inverseSurface" to (scheme.inverseOnSurface to scheme.inverseSurface),
            "inversePrimary on inverseSurface" to (scheme.inversePrimary to scheme.inverseSurface)
        )

        textPairs.forEach { (pairName, colors) ->
            val ratio = contrastRatio(colors.first, colors.second)
            assertTrue(
                "$label theme '$pairName' contrast ratio was %.2f (expected >= 4.50)".format(ratio),
                ratio >= 4.5
            )
        }

        // WCAG 2.1 Non-Text Contrast (1.4.11) >= 3.0:1 for active borders/outlines
        val outlineOnSurface = contrastRatio(scheme.outline, scheme.surface)
        val outlineOnCard = contrastRatio(scheme.outline, scheme.surfaceContainerLowest)
        assertTrue(
            "$label theme 'outline on surface' contrast was %.2f (expected >= 3.00)".format(outlineOnSurface),
            outlineOnSurface >= 3.0
        )
        assertTrue(
            "$label theme 'outline on surfaceContainerLowest' contrast was %.2f (expected >= 3.00)".format(outlineOnCard),
            outlineOnCard >= 3.0
        )
    }

    private fun assertExtendedColorsMeetWcagAa(
        label: String,
        extended: BAQuestExtendedColors,
        scheme: ColorScheme
    ) {
        val pairs = listOf(
            "onSuccess on success" to (extended.onSuccess to extended.success),
            "onSuccessContainer on successContainer" to (extended.onSuccessContainer to extended.successContainer),
            "success on surface" to (extended.success to scheme.surface),
            "onWarning on warning" to (extended.onWarning to extended.warning),
            "onWarningContainer on warningContainer" to (extended.onWarningContainer to extended.warningContainer),
            "warning on surface" to (extended.warning to scheme.surface),
            "onInfo on info" to (extended.onInfo to extended.info),
            "onInfoContainer on infoContainer" to (extended.onInfoContainer to extended.infoContainer),
            "info on surface" to (extended.info to scheme.surface)
        )

        pairs.forEach { (pairName, colors) ->
            val ratio = contrastRatio(colors.first, colors.second)
            assertTrue(
                "$label extended '$pairName' contrast ratio was %.2f (expected >= 4.50)".format(ratio),
                ratio >= 4.5
            )
        }
    }

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val l1 = relativeLuminance(foreground)
        val l2 = relativeLuminance(background)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun linearize(channel: Float): Double {
            val c = channel.toDouble()
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linearize(color.red) +
            0.7152 * linearize(color.green) +
            0.0722 * linearize(color.blue)
    }
}
