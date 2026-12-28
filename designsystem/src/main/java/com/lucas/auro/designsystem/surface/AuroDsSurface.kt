package com.lucas.auro.designsystem.surface

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.lucas.auro.designsystem.theme.AuroDs

/**
 * Starter surface slot for the Aurō Design System.
 * Future glass/shader materials will be plugged in here during the interactive DS sessions.
 */
@Composable
fun AuroDsSurface(
    modifier: Modifier = Modifier,
    shape: Shape = AuroDs.shapes.medium,
    color: Color = AuroDs.colors.surface,
    border: BorderStroke? = BorderStroke(1.dp, AuroDs.colors.border),
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = color,
        contentColor = AuroDs.colors.textPrimary,
        border = border
    ) {
        Box(content = content)
    }
}
