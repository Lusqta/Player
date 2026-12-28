package com.lucas.auro.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalAuroDsColors = staticCompositionLocalOf { AuroDsColors() }
val LocalAuroDsTypography = staticCompositionLocalOf { AuroDsTypography() }
val LocalAuroDsSpacing = staticCompositionLocalOf { AuroDsSpacing() }
val LocalAuroDsShapes = staticCompositionLocalOf { AuroDsShapes() }
val LocalAuroDsMotion = staticCompositionLocalOf { AuroDsMotion() }

object AuroDs {
    val colors: AuroDsColors
        @Composable @ReadOnlyComposable get() = LocalAuroDsColors.current

    val typography: AuroDsTypography
        @Composable @ReadOnlyComposable get() = LocalAuroDsTypography.current

    val spacing: AuroDsSpacing
        @Composable @ReadOnlyComposable get() = LocalAuroDsSpacing.current

    val shapes: AuroDsShapes
        @Composable @ReadOnlyComposable get() = LocalAuroDsShapes.current

    val motion: AuroDsMotion
        @Composable @ReadOnlyComposable get() = LocalAuroDsMotion.current
}

@Composable
fun AuroDsTheme(
    colors: AuroDsColors = AuroDsColors(),
    typography: AuroDsTypography = AuroDsTypography(),
    spacing: AuroDsSpacing = AuroDsSpacing(),
    shapes: AuroDsShapes = AuroDsShapes(),
    motion: AuroDsMotion = AuroDsMotion(),
    content: @Composable () -> Unit
) {
    val materialScheme = darkColorScheme(
        primary = colors.primary,
        onPrimary = colors.onPrimary,
        background = colors.background,
        onBackground = colors.textPrimary,
        surface = colors.surface,
        onSurface = colors.textPrimary,
        surfaceVariant = colors.surfaceVariant,
        onSurfaceVariant = colors.textSecondary,
        outline = colors.border,
        error = colors.danger
    )

    val materialTypography = Typography(
        displaySmall = typography.display,
        titleLarge = typography.title,
        bodyMedium = typography.body,
        labelLarge = typography.label,
        labelSmall = typography.caption
    )

    CompositionLocalProvider(
        LocalAuroDsColors provides colors,
        LocalAuroDsTypography provides typography,
        LocalAuroDsSpacing provides spacing,
        LocalAuroDsShapes provides shapes,
        LocalAuroDsMotion provides motion
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = materialTypography,
            content = content
        )
    }
}
