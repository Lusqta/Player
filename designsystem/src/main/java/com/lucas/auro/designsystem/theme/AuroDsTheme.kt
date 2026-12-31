package com.lucas.auro.designsystem.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalAuroDsColors = staticCompositionLocalOf { AuroDsColors() }
val LocalAuroDsAlbumAccent = staticCompositionLocalOf { AuroDsAlbumAccent.Neutral }
val LocalAuroDsControlMaterial = staticCompositionLocalOf { AuroDsControlMaterial() }
val LocalAuroDsTypography = staticCompositionLocalOf { AuroDsTypography() }
val LocalAuroDsSpacing = staticCompositionLocalOf { AuroDsSpacing() }
val LocalAuroDsShapes = staticCompositionLocalOf { AuroDsShapes() }
val LocalAuroDsMotion = staticCompositionLocalOf { AuroDsMotion() }
val LocalAuroDsAnimateAmbient = staticCompositionLocalOf { true }

object AuroDs {
    val colors: AuroDsColors
        @Composable @ReadOnlyComposable get() = LocalAuroDsColors.current

    val albumAccent: AuroDsAlbumAccent
        @Composable @ReadOnlyComposable get() = LocalAuroDsAlbumAccent.current

    val controlMaterial: AuroDsControlMaterial
        @Composable @ReadOnlyComposable get() = LocalAuroDsControlMaterial.current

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
    albumAccent: AuroDsAlbumAccent = AuroDsAlbumAccent.Neutral,
    controlMaterial: AuroDsControlMaterial = AuroDsControlMaterial(),
    typography: AuroDsTypography = AuroDsTypography(),
    spacing: AuroDsSpacing = AuroDsSpacing(),
    shapes: AuroDsShapes = AuroDsShapes(),
    motion: AuroDsMotion = AuroDsMotion(),
    animateAmbient: Boolean = true,
    content: @Composable () -> Unit
) {
    val materialScheme = darkColorScheme(
        primary = colors.primary,
        onPrimary = colors.onPrimary,
        secondary = albumAccent.vibrant,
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
        headlineSmall = typography.headline,
        titleLarge = typography.title,
        bodyMedium = typography.body,
        labelLarge = typography.label,
        labelSmall = typography.caption
    )

    CompositionLocalProvider(
        LocalAuroDsColors provides colors,
        LocalAuroDsAlbumAccent provides albumAccent,
        LocalAuroDsControlMaterial provides controlMaterial,
        LocalAuroDsTypography provides typography,
        LocalAuroDsSpacing provides spacing,
        LocalAuroDsShapes provides shapes,
        LocalAuroDsMotion provides motion,
        LocalAuroDsAnimateAmbient provides animateAmbient,
        LocalContentColor provides colors.textPrimary
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = materialTypography,
            content = content
        )
    }
}
