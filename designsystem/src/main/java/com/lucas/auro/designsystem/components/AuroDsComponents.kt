package com.lucas.auro.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.lucas.auro.designsystem.player.rememberSystemReduceMotion
import com.lucas.auro.designsystem.surface.AuroDsSurface
import com.lucas.auro.designsystem.theme.AuroDs

@Composable
fun AuroDsSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    AuroDsSurface(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(AuroDs.spacing.md)) {
            Text(
                text = title,
                style = AuroDs.typography.title,
                color = AuroDs.colors.textPrimary,
                modifier = Modifier.padding(bottom = AuroDs.spacing.sm)
            )
            content()
        }
    }
}

@Composable
fun AuroDsButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    outlined: Boolean = false
) {
    if (outlined) {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            shape = AuroDs.shapes.medium,
            border = BorderStroke(1.dp, AuroDs.colors.border),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = AuroDs.colors.textPrimary
            ),
            modifier = modifier
        ) {
            Text(text = text, style = AuroDs.typography.label)
        }
    } else {
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = AuroDs.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = AuroDs.colors.primary,
                contentColor = AuroDs.colors.onPrimary
            ),
            modifier = modifier
        ) {
            Text(text = text, style = AuroDs.typography.label)
        }
    }
}

@Composable
fun AuroDsSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        colors = SliderDefaults.colors(
            thumbColor = AuroDs.colors.primary,
            activeTrackColor = AuroDs.colors.primary,
            inactiveTrackColor = AuroDs.colors.border
        ),
        modifier = modifier
    )
}

/**
 * Monochrome OLED capsule switch matching Aurō DS motion and contrast tokens.
 */
@Composable
fun AuroDsSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val reduceMotion = rememberSystemReduceMotion()
    val trackColor by animateColorAsState(
        targetValue = if (checked) Color.White else AuroDs.colors.border,
        animationSpec = AuroDs.motion.fastTintSpec(reduceMotion),
        label = "auro_switch_track"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) Color.Black else Color(0xFF9A9AA6),
        animationSpec = AuroDs.motion.fastTintSpec(reduceMotion),
        label = "auro_switch_thumb"
    )
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = AuroDs.motion.tapSpatialSpec(reduceMotion),
        label = "auro_switch_progress"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 46.dp, minHeight = 44.dp)
            .alpha(if (enabled) 1f else 0.42f)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .width(46.dp)
                .height(26.dp)
                .clip(CircleShape)
                .background(trackColor)
                .padding(horizontal = 3.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer {
                        translationX = progress * 20.dp.toPx()
                    }
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}

/**
 * Hairline Hi-Fi precision slider supporting bipolar fill (e.g. -12..+12 dB EQ/tone or -1..+1 balance).
 */
@Composable
fun AuroDsPrecisionSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = -12f..12f,
    bipolarCenter: Float? = 0f,
    enabled: Boolean = true
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val normalized = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val centerNormalized = bipolarCenter?.let { ((it - valueRange.start) / span).coerceIn(0f, 1f) }
    val trackColor = AuroDs.colors.border
    val activeColor = if (enabled) Color.White else Color.White.copy(alpha = 0.36f)
    val tickColor = Color.White.copy(alpha = if (enabled) 0.36f else 0.16f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                val thumbPad = 7.dp.toPx()
                fun updateFromX(x: Float) {
                    val usable = (size.width - thumbPad * 2f).coerceAtLeast(1f)
                    val fraction = ((x - thumbPad) / usable).coerceIn(0f, 1f)
                    currentOnValueChange(valueRange.start + fraction * span)
                }
                detectTapGestures { offset -> updateFromX(offset.x) }
            }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                val thumbPad = 7.dp.toPx()
                fun updateFromX(x: Float) {
                    val usable = (size.width - thumbPad * 2f).coerceAtLeast(1f)
                    val fraction = ((x - thumbPad) / usable).coerceIn(0f, 1f)
                    currentOnValueChange(valueRange.start + fraction * span)
                }
                detectHorizontalDragGestures(
                    onDragStart = { offset -> updateFromX(offset.x) },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        updateFromX(change.position.x)
                    }
                )
            }
            .drawWithCache {
                val trackHeight = 3.dp.toPx()
                val radius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
                val thumbRadius = 7.dp.toPx()
                val tickWidth = 1.dp.toPx()
                val tickHeight = 9.dp.toPx()
                val startX = thumbRadius
                val endX = (size.width - thumbRadius).coerceAtLeast(startX + 1f)
                val usableW = endX - startX
                val centerY = size.height / 2f

                onDrawBehind {
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(startX, centerY - trackHeight / 2f),
                        size = Size(usableW, trackHeight),
                        cornerRadius = radius
                    )

                    val thumbX = startX + normalized * usableW
                    val fillStartX = if (centerNormalized != null) {
                        val cX = startX + centerNormalized * usableW
                        minOf(cX, thumbX)
                    } else {
                        startX
                    }
                    val fillEndX = if (centerNormalized != null) {
                        val cX = startX + centerNormalized * usableW
                        maxOf(cX, thumbX)
                    } else {
                        thumbX
                    }
                    if (fillEndX > fillStartX) {
                        drawRoundRect(
                            color = activeColor,
                            topLeft = Offset(fillStartX, centerY - trackHeight / 2f),
                            size = Size(fillEndX - fillStartX, trackHeight),
                            cornerRadius = radius
                        )
                    }

                    if (centerNormalized != null) {
                        val cX = startX + centerNormalized * usableW
                        drawRect(
                            color = tickColor,
                            topLeft = Offset(cX - tickWidth / 2f, centerY - tickHeight / 2f),
                            size = Size(tickWidth, tickHeight)
                        )
                    }

                    // Subtle dark contact halo for thumb legibility
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.50f),
                        radius = thumbRadius + 1.5.dp.toPx(),
                        center = Offset(thumbX, centerY + 1.dp.toPx())
                    )
                    drawCircle(
                        color = activeColor,
                        radius = thumbRadius,
                        center = Offset(thumbX, centerY)
                    )
                }
            }
    )
}

/**
 * Tactile spring press scale + opacity feedback executed strictly inside [graphicsLayer]
 * (Draw phase only) and honoring system Reduce Motion.
 *
 * Apply BEFORE `.clip(...)`, `.background(...)`, and `.clickable(interactionSource, indication = null, ...)`.
 */
@Composable
fun Modifier.auroPressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.95f,
    pressedAlpha: Float = 0.88f
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = rememberSystemReduceMotion()
    val targetScale = if (enabled && isPressed && !reduceMotion) pressedScale else 1f
    val targetAlpha = if (enabled && isPressed) pressedAlpha else 1f
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (reduceMotion) {
            tween(durationMillis = 90)
        } else {
            spring(dampingRatio = 0.96f, stiffness = 520f)
        },
        label = "auro_press_scale"
    )
    val pressAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = if (reduceMotion) {
            tween(durationMillis = 90)
        } else {
            spring(stiffness = Spring.StiffnessMedium)
        },
        label = "auro_press_alpha"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        alpha = pressAlpha
    }
}

