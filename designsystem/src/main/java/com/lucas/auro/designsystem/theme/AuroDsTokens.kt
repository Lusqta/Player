package com.lucas.auro.designsystem.theme

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucas.auro.designsystem.R
import com.lucas.auro.designsystem.shape.ContinuousRoundedCornerShape

/**
 * Aurō DS bundled typography family — Instrument Sans (SIL OFL).
 */
val AuroDsFontFamily: FontFamily = FontFamily(
    Font(R.font.instrument_sans_regular, FontWeight.Normal),
    Font(R.font.instrument_sans_medium, FontWeight.Medium),
    Font(R.font.instrument_sans_semibold, FontWeight.SemiBold),
    Font(R.font.instrument_sans_bold, FontWeight.Bold)
)

/**
 * Etapa 1 + Etapa 2 — Aurō DS Foundation Tokens
 * - Strictly Dark OLED (#000000 / #0A0A0C) so album art leads the screen.
 * - Dynamic album-derived accent colors reserved for contextual surfaces (Player, Album, Artist).
 * - Square album artwork (0.dp) + continuous squircle geometry concentric with the device screen.
 * - Instrument Sans typography with tabular numeric token (`tnum`).
 * - Balanced layout density (16.dp margin, 12.dp gap, 60.dp row, 2-column grid).
 * - Flat translucent control material (Opção 4).
 */
@Immutable
data class AuroDsColors(
    val background: Color = Color(0xFF000000),      // Pure OLED black base
    val canvasElevated: Color = Color(0xFF161619),  // Apple Dark Mode elevated panel (no outer border needed)
    val surface: Color = Color(0xFF1C1C20),         // Search field / unselected chips / nested cards
    val surfaceVariant: Color = Color(0xFF26262C),  // Secondary tonal buttons / controls
    val border: Color = Color(0xFF2C2C34),          // Subtle internal inset hairlines
    val primary: Color = Color(0xFFFFFFFF),         // Neutral foreground action
    val onPrimary: Color = Color(0xFF000000),
    val textPrimary: Color = Color(0xFFFFFFFF),
    val textSecondary: Color = Color(0xFFA8A8B3),
    val textTertiary: Color = Color(0xFF90909C),    // >= 5.3:1 contrast across OLED & elevated dark surfaces
    val danger: Color = Color(0xFFFF453A),
    val success: Color = Color(0xFF34C759)
)

/**
 * Dynamic accent palette extracted from the currently playing album cover.
 * Used heavily only inside contextual views (Player, Album, Artist).
 */
@Immutable
data class AuroDsAlbumAccent(
    val dominant: Color = Color(0xFF28282E),
    val vibrant: Color = Color(0xFFFFFFFF),
    val deepBackdrop: Color = Color(0xFF0E0E12)
) {
    companion object {
        val Neutral = AuroDsAlbumAccent()
    }
}

/**
 * Liquid Glass control tokens for interactive Player / chrome surfaces.
 */
@Immutable
data class AuroDsControlMaterial(
    val restingFill: Color = Color.White.copy(alpha = 0.11f),
    val pressedFill: Color = Color.White.copy(alpha = 0.20f),
    val subtleFill: Color = Color.White.copy(alpha = 0.08f),
    val primaryFill: Color = Color.White.copy(alpha = 0.94f),
    val primaryPressedFill: Color = Color.White.copy(alpha = 0.80f),
    val primaryIconTint: Color = Color(0xFF0A0C10),
    val rimHighlightTop: Color = Color.White.copy(alpha = 0.46f),
    val rimHighlightBottom: Color = Color.White.copy(alpha = 0.22f),
    val iconTint: Color = Color.White,
    val labelTint: Color = Color.White.copy(alpha = 0.94f),
    val pressedScale: Float = 0.97f
)

@Immutable
data class AuroDsTypography(
    val display: TextStyle = TextStyle(
        fontFamily = AuroDsFontFamily,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.6).sp
    ),
    val headline: TextStyle = TextStyle(
        fontFamily = AuroDsFontFamily,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp
    ),
    val title: TextStyle = TextStyle(
        fontFamily = AuroDsFontFamily,
        fontSize = 18.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp
    ),
    val body: TextStyle = TextStyle(
        fontFamily = AuroDsFontFamily,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    val label: TextStyle = TextStyle(
        fontFamily = AuroDsFontFamily,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium
    ),
    val caption: TextStyle = TextStyle(
        fontFamily = AuroDsFontFamily,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal
    ),
    val numeric: TextStyle = TextStyle(
        fontFamily = AuroDsFontFamily,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    )
)

@Immutable
data class AuroDsSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp,
    // Balanced density tokens (Opção A)
    val screenHorizontal: Dp = 16.dp,
    val itemGap: Dp = 12.dp,
    val sectionGap: Dp = 20.dp,
    val trackRowHeight: Dp = 60.dp,
    val trackThumbSize: Dp = 44.dp,
    val albumGridColumns: Int = 2
)

@Immutable
data class AuroDsShapes(
    val artwork: Shape = RectangleShape,                                      // Always square (0.dp)
    val small: Shape = ContinuousRoundedCornerShape(10.dp, 0.6f),
    val medium: Shape = ContinuousRoundedCornerShape(16.dp, 0.6f),
    val large: Shape = ContinuousRoundedCornerShape(22.dp, 0.6f),
    val control: Shape = ContinuousRoundedCornerShape(18.dp, 0.6f),
    val pill: Shape = RoundedCornerShape(50)
)

@Immutable
data class AuroDsMotion(
    val stiffness: Float = Spring.StiffnessMediumLow,
    val dampingRatio: Float = Spring.DampingRatioNoBouncy
) {
    fun <T> defaultSpring() = spring<T>(dampingRatio = dampingRatio, stiffness = stiffness)

    fun tapSpatialSpec(reduceMotion: Boolean): AnimationSpec<Float> =
        if (reduceMotion) tween(150) else spring(dampingRatio = 1.0f, stiffness = 360f)

    fun momentumSpatialSpec(reduceMotion: Boolean): AnimationSpec<Float> =
        if (reduceMotion) tween(150) else spring(dampingRatio = 0.82f, stiffness = 360f)

    fun sheetSnapBackSpec(reduceMotion: Boolean): AnimationSpec<Float> =
        if (reduceMotion) tween(140) else spring(dampingRatio = 0.86f, stiffness = 380f)

    fun sheetDismissSpec(reduceMotion: Boolean): AnimationSpec<Float> =
        if (reduceMotion) tween(140) else spring(dampingRatio = 0.90f, stiffness = 420f)

    fun swipeSnapBackSpec(reduceMotion: Boolean): AnimationSpec<Float> =
        if (reduceMotion) tween(120) else spring(dampingRatio = 0.80f, stiffness = 420f)

    fun dspCurveSpec(reduceMotion: Boolean): AnimationSpec<Float> =
        if (reduceMotion) snap() else spring(dampingRatio = 0.94f, stiffness = 340f)

    fun microSpringSpec(reduceMotion: Boolean): AnimationSpec<Float> =
        if (reduceMotion) snap() else spring(dampingRatio = 1.0f, stiffness = 480f)

    fun fastTintSpec(reduceMotion: Boolean): AnimationSpec<Color> =
        if (reduceMotion) snap() else tween(durationMillis = 150)

    fun liquidColorSpec(reduceMotion: Boolean): AnimationSpec<Color> =
        if (reduceMotion) snap() else tween(durationMillis = 380)

    fun deepColorSpec(reduceMotion: Boolean): AnimationSpec<Color> =
        if (reduceMotion) snap() else tween(durationMillis = 420)
}
