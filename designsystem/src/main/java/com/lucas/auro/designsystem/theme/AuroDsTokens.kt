package com.lucas.auro.designsystem.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class AuroDsColors(
    val background: Color = Color(0xFF0A0A0C),
    val surface: Color = Color(0xFF141418),
    val surfaceVariant: Color = Color(0xFF1E1E24),
    val border: Color = Color(0xFF2B2B33),
    val primary: Color = Color(0xFFFFFFFF),
    val onPrimary: Color = Color(0xFF0A0A0C),
    val textPrimary: Color = Color(0xFFF5F5F7),
    val textSecondary: Color = Color(0xFFA0A0AA),
    val textTertiary: Color = Color(0xFF6E6E78),
    val danger: Color = Color(0xFFFF453A),
    val success: Color = Color(0xFF34C759)
)

@Immutable
data class AuroDsTypography(
    val display: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold
    ),
    val title: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold
    ),
    val body: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Normal
    ),
    val label: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium
    ),
    val caption: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal
    )
)

@Immutable
data class AuroDsSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp
)

@Immutable
data class AuroDsShapes(
    val small: Shape = RoundedCornerShape(8.dp),
    val medium: Shape = RoundedCornerShape(14.dp),
    val large: Shape = RoundedCornerShape(20.dp),
    val pill: Shape = RoundedCornerShape(50)
)

@Immutable
data class AuroDsMotion(
    val stiffness: Float = Spring.StiffnessMediumLow,
    val dampingRatio: Float = Spring.DampingRatioNoBouncy
) {
    fun <T> defaultSpring() = spring<T>(dampingRatio = dampingRatio, stiffness = stiffness)
}
