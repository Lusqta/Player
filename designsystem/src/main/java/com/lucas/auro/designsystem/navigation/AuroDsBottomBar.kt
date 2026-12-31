package com.lucas.auro.designsystem.navigation

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import com.lucas.auro.designsystem.player.rememberSystemReduceMotion
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucas.auro.designsystem.glass.AuroDsBackdropState
import com.lucas.auro.designsystem.glass.AuroDsGlassIcon
import com.lucas.auro.designsystem.glass.AuroDsGlassText
import com.lucas.auro.designsystem.shape.ContinuousRoundedCornerShape
import com.lucas.auro.designsystem.shape.rememberAuroDeviceCornerRadius
import com.lucas.auro.designsystem.theme.AuroDs

enum class AuroDsBottomBarMaterial(val label: String) {
    PROGRESSIVE_GLASS("Vidro Progressivo"),
    SOLID_OLED("Preto OLED")
}

enum class AuroDsBottomBarTopCurve(val label: String) {
    DEVICE_CURVED("Curva Tela"),
    STRAIGHT("Reto")
}

enum class AuroDsBottomBarTopBorder(val label: String) {
    HAIRLINE("Com Borda"),
    NONE("Sem Borda")
}

enum class AuroDsBottomBarActiveStyle(val label: String) {
    AUTO("Auto"),
    PURE_WHITE("Branco"),
    GLASS_PILL("Pílula"),
    ALBUM_ACCENT("Cor Álbum")
}

@Immutable
data class AuroDsBottomBarSpec(
    val material: AuroDsBottomBarMaterial = AuroDsBottomBarMaterial.PROGRESSIVE_GLASS,
    val topCurve: AuroDsBottomBarTopCurve = AuroDsBottomBarTopCurve.STRAIGHT,
    val topBorder: AuroDsBottomBarTopBorder = AuroDsBottomBarTopBorder.NONE,
    val activeStyle: AuroDsBottomBarActiveStyle = AuroDsBottomBarActiveStyle.AUTO
) {
    fun resolvedActiveStyle(): AuroDsBottomBarActiveStyle = when (activeStyle) {
        AuroDsBottomBarActiveStyle.AUTO -> when {
            material == AuroDsBottomBarMaterial.SOLID_OLED -> AuroDsBottomBarActiveStyle.PURE_WHITE
            topCurve == AuroDsBottomBarTopCurve.STRAIGHT && topBorder == AuroDsBottomBarTopBorder.NONE -> AuroDsBottomBarActiveStyle.PURE_WHITE
            else -> AuroDsBottomBarActiveStyle.GLASS_PILL
        }
        else -> activeStyle
    }

    companion object {
        val Default = AuroDsBottomBarSpec()
    }
}

@Immutable
data class AuroDsNavDestination(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon
)

private class BarOriginHolder(var value: Offset = Offset.Zero)

/**
 * Edge-to-edge Bottom Navigation Bar flush against the physical bottom edge of the screen.
 *
 * - Supports live 3-band **Progressive Blur Glass** (thin crystal lip at top thickening downward)
 *   reusing [backdropState] without an extra record pass, or solid **OLED Black** (`#000000`).
 * - Top silhouette matches either the device's physical corner radius (G2 squircle, e.g. Moto Edge 60 Fusion)
 *   or a crisp straight horizontal edge, with optional top-only hairline highlight.
 * - Inner content applies `navigationBarsPadding()` so the background extends beneath the gesture bar.
 */
@Composable
fun AuroDsBottomBar(
    destinations: List<AuroDsNavDestination>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdropState: AuroDsBackdropState? = null,
    spec: AuroDsBottomBarSpec = AuroDsBottomBarSpec.Default,
    reducedTransparency: Boolean = false,
    modifier: Modifier = Modifier
) {
    val screenRadius = rememberAuroDeviceCornerRadius(fallback = 38.dp)
    val barShape: Shape = remember(spec.topCurve, screenRadius) {
        if (spec.topCurve == AuroDsBottomBarTopCurve.DEVICE_CURVED) {
            ContinuousRoundedCornerShape(
                topStart = screenRadius,
                topEnd = screenRadius,
                bottomEnd = 0.dp,
                bottomStart = 0.dp,
                cornerSmoothing = 0.6f
            )
        } else {
            RectangleShape
        }
    }

    val useProgressiveGlass = spec.material == AuroDsBottomBarMaterial.PROGRESSIVE_GLASS &&
        !reducedTransparency &&
        backdropState != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val isSeamlessProgressive = useProgressiveGlass &&
        spec.topCurve == AuroDsBottomBarTopCurve.STRAIGHT &&
        spec.topBorder == AuroDsBottomBarTopBorder.NONE
    val topFadeApron = 0.dp

    val resolvedActive = spec.resolvedActiveStyle()
    val originHolder = remember { BarOriginHolder() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (!isSeamlessProgressive) Modifier.clip(barShape) else Modifier)
    ) {
        // 1. Background layer (live progressive blur glass OR solid OLED)
        if (useProgressiveGlass && backdropState != null) {
            ProgressiveGlassBarBackdrop(
                backdropState = backdropState,
                originHolder = originHolder,
                topFadeApron = topFadeApron,
                modifier = Modifier.matchParentSize()
            )
        } else {
            val solidColor = if (spec.material == AuroDsBottomBarMaterial.SOLID_OLED) {
                Color.Black
            } else {
                Color(0xFF0A0A0C)
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(solidColor)
            )
        }

        val rowHorizontalPadding = if (spec.topCurve == AuroDsBottomBarTopCurve.DEVICE_CURVED) 18.dp else 12.dp

        // 2. Navigation destinations sitting above the gesture bar inset
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(64.dp)
                .padding(horizontal = rowHorizontalPadding)
        ) {
            destinations.forEachIndexed { index, dest ->
                val isSelected = index == selectedIndex
                BottomBarItem(
                    destination = dest,
                    selected = isSelected,
                    activeStyle = resolvedActive,
                    useGlassForeground = useProgressiveGlass,
                    onClick = { onSelect(index) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. Optional top-only hairline contour (never draws along sides/bottom)
        if (spec.topBorder == AuroDsBottomBarTopBorder.HAIRLINE) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithCache {
                        val outline = barShape.createOutline(size, layoutDirection, this)
                        val topAlpha = if (useProgressiveGlass) 0.28f else 0.18f
                        val curvedBrush = Brush.verticalGradient(
                            0.00f to Color.White.copy(alpha = topAlpha),
                            0.34f to Color.White.copy(alpha = topAlpha * 0.28f),
                            0.58f to Color.Transparent
                        )
                        val strokePx = 1.dp.toPx()
                        val straightColor = Color.White.copy(alpha = if (useProgressiveGlass) 0.22f else 0.15f)
                        val straightY = 0.5.dp.toPx()
                        val straightStroke = 0.75.dp.toPx()

                        onDrawBehind {
                            if (spec.topCurve == AuroDsBottomBarTopCurve.DEVICE_CURVED) {
                                drawOutline(
                                    outline = outline,
                                    brush = curvedBrush,
                                    style = Stroke(width = strokePx)
                                )
                            } else {
                                drawLine(
                                    color = straightColor,
                                    start = Offset(0f, straightY),
                                    end = Offset(size.width, straightY),
                                    strokeWidth = straightStroke
                                )
                            }
                        }
                    }
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.S)
@Composable
private fun ProgressiveGlassBarBackdrop(
    backdropState: AuroDsBackdropState,
    originHolder: BarOriginHolder,
    topFadeApron: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .layout { measurable, constraints ->
                val apronPx = topFadeApron.roundToPx()
                val w = constraints.maxWidth.coerceAtLeast(1)
                val h = (constraints.maxHeight + apronPx).coerceAtLeast(1)
                val placeable = measurable.measure(Constraints.fixed(w, h))
                layout(constraints.maxWidth, constraints.maxHeight) {
                    placeable.place(0, -apronPx)
                }
            }
            .onGloballyPositioned { coords ->
                originHolder.value = coords.positionInRoot()
            }
    ) {
        // Band 1: Whisper-light blur fading in from 0% (completely invisible at top)
        ProgressiveBlurSlice(
            backdropState = backdropState,
            originHolder = originHolder,
            blurRadius = 3.dp,
            maskStops = BAR_BLUR_LIGHT_MASK,
            modifier = Modifier.matchParentSize()
        )
        // Band 2: Soft frosted transition (9.dp)
        ProgressiveBlurSlice(
            backdropState = backdropState,
            originHolder = originHolder,
            blurRadius = 9.dp,
            maskStops = BAR_BLUR_MID_MASK,
            modifier = Modifier.matchParentSize()
        )
        // Band 3: Creamy thick glass behind icons/labels (19.dp)
        ProgressiveBlurSlice(
            backdropState = backdropState,
            originHolder = originHolder,
            blurRadius = 19.dp,
            maskStops = BAR_BLUR_DEEP_MASK,
            modifier = Modifier.matchParentSize()
        )
        // Band 4: Deep dense glass anchoring gesture bar (32.dp)
        ProgressiveBlurSlice(
            backdropState = backdropState,
            originHolder = originHolder,
            blurRadius = 32.dp,
            maskStops = BAR_BLUR_ULTRA_MASK,
            modifier = Modifier.matchParentSize()
        )

        // Progressive thickness obsidian ramp starting at 100% transparent (zero top edge/seam)
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val thicknessRamp = Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.12f to Color.Black.copy(alpha = 0.06f),
                        0.28f to Color.Black.copy(alpha = 0.28f),
                        0.50f to Color.Black.copy(alpha = 0.56f),
                        0.74f to Color.Black.copy(alpha = 0.80f),
                        0.90f to Color.Black.copy(alpha = 0.92f),
                        1.00f to Color.Black.copy(alpha = 0.96f)
                    )
                    onDrawBehind {
                        drawRect(thicknessRamp)
                    }
                }
        )
    }
}

@RequiresApi(Build.VERSION_CODES.S)
@Composable
private fun ProgressiveBlurSlice(
    backdropState: AuroDsBackdropState,
    originHolder: BarOriginHolder,
    blurRadius: Dp,
    maskStops: Array<Pair<Float, Color>>?,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val blurEffect = remember(density, blurRadius) {
        val px = with(density) { blurRadius.toPx() }.coerceAtLeast(0.5f)
        RenderEffect.createBlurEffect(px, px, Shader.TileMode.CLAMP).asComposeRenderEffect()
    }

    val maskModifier = if (maskStops != null) {
        Modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                val maskBrush = Brush.verticalGradient(colorStops = maskStops)
                onDrawWithContent {
                    drawContent()
                    drawRect(brush = maskBrush, blendMode = BlendMode.DstIn)
                }
            }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(maskModifier)
            .graphicsLayer { renderEffect = blurEffect }
            .drawBehind {
                backdropState.readInvalidation()
                drawRect(backdropState.backgroundColor)
                if (!backdropState.hasRecorded) return@drawBehind
                translate(
                    left = backdropState.originInRoot.x - originHolder.value.x,
                    top = backdropState.originInRoot.y - originHolder.value.y
                ) {
                    drawLayer(backdropState.layer)
                }
            }
    )
}

@Composable
private fun BottomBarItem(
    destination: AuroDsNavDestination,
    selected: Boolean,
    activeStyle: AuroDsBottomBarActiveStyle,
    useGlassForeground: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = rememberSystemReduceMotion()
    val motionTokens = AuroDs.motion
    // A8: A — tabs swap colour in 150ms (no sliding indicator); press uses a critically damped spring.
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = if (reduceMotion) tween(durationMillis = 90) else spring(dampingRatio = 1.0f, stiffness = 480f),
        label = "navItemScale"
    )

    val usesPill = activeStyle == AuroDsBottomBarActiveStyle.GLASS_PILL
    val pillShape = remember { ContinuousRoundedCornerShape(size = 20.dp, cornerSmoothing = 0.6f) }
    val pillAlphaState = animateFloatAsState(
        targetValue = if (selected && usesPill) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 150),
        label = "navPillAlpha"
    )

    val targetTint = when {
        !selected && useGlassForeground -> Color.White.copy(alpha = 0.74f)
        !selected -> Color(0xFF8E8E9A)
        activeStyle == AuroDsBottomBarActiveStyle.ALBUM_ACCENT -> AuroDs.albumAccent.vibrant
        else -> Color.White
    }
    val tint by animateColorAsState(
        targetValue = targetTint,
        animationSpec = motionTokens.fastTintSpec(reduceMotion),
        label = "navItemTint"
    )

    val labelStyle = AuroDs.typography.caption.copy(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .graphicsLayer {
                val scale = scaleState.value
                scaleX = scale
                scaleY = scale
            }
            .clip(pillShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 2.dp, vertical = 5.dp)
    ) {
        val containerModifier = if (usesPill) {
            Modifier
                .fillMaxWidth()
                .drawWithCache {
                    val outline = pillShape.createOutline(size, layoutDirection, this)
                    val hairline = Stroke(width = 0.5.dp.toPx())
                    onDrawBehind {
                        val a = pillAlphaState.value
                        if (a > 0.001f) {
                            drawOutline(outline, Color.White.copy(alpha = 0.13f * a))
                            drawOutline(outline, Color.White.copy(alpha = 0.14f * a), style = hairline)
                        }
                    }
                }
                .padding(horizontal = 6.dp, vertical = 5.dp)
        } else {
            Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = containerModifier
        ) {
            val iconVector = if (selected) destination.selectedIcon else destination.icon
            if (useGlassForeground) {
                AuroDsGlassIcon(
                    imageVector = iconVector,
                    contentDescription = destination.label,
                    tint = tint,
                    iconSize = 22.dp,
                    enableShadow = true
                )
            } else {
                Icon(
                    imageVector = iconVector,
                    contentDescription = destination.label,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.height(2.dp))
            if (useGlassForeground) {
                AuroDsGlassText(
                    text = destination.label,
                    style = labelStyle,
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    enableShadow = true
                )
            } else {
                Text(
                    text = destination.label,
                    style = labelStyle,
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private val BAR_BLUR_LIGHT_MASK: Array<Pair<Float, Color>> = arrayOf(
    0.00f to Color.Transparent,
    0.08f to Color.White.copy(alpha = 0.08f),
    0.18f to Color.White.copy(alpha = 0.32f),
    0.30f to Color.White.copy(alpha = 0.72f),
    0.42f to Color.White,
    1.00f to Color.White
)

private val BAR_BLUR_MID_MASK: Array<Pair<Float, Color>> = arrayOf(
    0.00f to Color.Transparent,
    0.20f to Color.Transparent,
    0.34f to Color.White.copy(alpha = 0.28f),
    0.50f to Color.White.copy(alpha = 0.74f),
    0.66f to Color.White,
    1.00f to Color.White
)

private val BAR_BLUR_DEEP_MASK: Array<Pair<Float, Color>> = arrayOf(
    0.00f to Color.Transparent,
    0.38f to Color.Transparent,
    0.54f to Color.White.copy(alpha = 0.34f),
    0.72f to Color.White.copy(alpha = 0.80f),
    0.86f to Color.White,
    1.00f to Color.White
)

private val BAR_BLUR_ULTRA_MASK: Array<Pair<Float, Color>> = arrayOf(
    0.00f to Color.Transparent,
    0.58f to Color.Transparent,
    0.76f to Color.White.copy(alpha = 0.42f),
    0.94f to Color.White.copy(alpha = 0.92f),
    1.00f to Color.White
)
