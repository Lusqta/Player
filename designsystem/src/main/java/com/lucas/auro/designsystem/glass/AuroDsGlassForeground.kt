package com.lucas.auro.designsystem.glass

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

/**
 * Two-layer optical shadow & typography spacing spec aligned with the glass shader's light direction:
 * - Contact umbra: tight dark edge directly underneath thin glyph strokes for crisp separation.
 * - Ambient penumbra: wider soft drop that grounds foreground elements above the glass thickness.
 */
@Immutable
data class AuroDsGlassShadowSpec(
    val umbraAlpha: Float = 0.56f,
    val umbraOffsetY: Dp = 0.5.dp,
    val umbraBlur: Dp = 2.2.dp,
    val penumbraAlpha: Float = 0.44f,
    val penumbraOffsetY: Dp = 2.dp,
    val penumbraBlur: Dp = 10.dp,
    val offsetX: Dp = 0.dp,
    val letterSpacingSp: Float = 0f,
    val lineGap: Dp = 0.dp,
    val iconShadowScale: Float = 1.0f
) {
    fun toClipboardSummary(): String = buildString {
        append("umbraA=${"%.2f".format(Locale.US, umbraAlpha)}, ")
        append("umbraBlur=${"%.1f".format(Locale.US, umbraBlur.value)}dp, ")
        append("umbraY=${"%.1f".format(Locale.US, umbraOffsetY.value)}dp, ")
        append("penA=${"%.2f".format(Locale.US, penumbraAlpha)}, ")
        append("penBlur=${"%.1f".format(Locale.US, penumbraBlur.value)}dp, ")
        append("penY=${"%.1f".format(Locale.US, penumbraOffsetY.value)}dp, ")
        append("offsetX=${"%.1f".format(Locale.US, offsetX.value)}dp, ")
        append("tracking=${"%.2f".format(Locale.US, letterSpacingSp)}sp, ")
        append("lineGap=${"%.1f".format(Locale.US, lineGap.value)}dp, ")
        append("iconScale=${"%.2f".format(Locale.US, iconShadowScale)}")
    }

    companion object {
        val Default = AuroDsGlassShadowSpec()
    }
}

/**
 * Text rendered over translucent glass with a physically modeled two-layer shadow
 * (contact umbra + soft directional penumbra). Fractional text alpha is applied once on the
 * outer layer so Skia never double-stacks opacity or dims the shadow passes.
 */
@Composable
fun AuroDsGlassText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    shadowSpec: AuroDsGlassShadowSpec = AuroDsGlassShadowSpec.Default,
    enableShadow: Boolean = true
) {
    val resolvedStyle = if (shadowSpec.letterSpacingSp != 0f) {
        style.copy(letterSpacing = shadowSpec.letterSpacingSp.sp)
    } else {
        style
    }

    if (!enableShadow) {
        Text(
            text = text,
            style = resolvedStyle,
            color = color,
            maxLines = maxLines,
            overflow = overflow,
            modifier = modifier
        )
        return
    }

    val density = LocalDensity.current
    val (umbraShadow, penumbraShadow) = remember(density, shadowSpec) {
        with(density) {
            val umbra = if (shadowSpec.umbraAlpha > 0.005f) {
                Shadow(
                    color = Color.Black.copy(alpha = shadowSpec.umbraAlpha.coerceIn(0f, 1f)),
                    offset = Offset(
                        x = (shadowSpec.offsetX * 0.35f).toPx(),
                        y = shadowSpec.umbraOffsetY.toPx()
                    ),
                    blurRadius = shadowSpec.umbraBlur.toPx().coerceAtLeast(0f)
                )
            } else {
                null
            }
            val penumbra = if (shadowSpec.penumbraAlpha > 0.005f) {
                Shadow(
                    color = Color.Black.copy(alpha = shadowSpec.penumbraAlpha.coerceIn(0f, 1f)),
                    offset = Offset(
                        x = shadowSpec.offsetX.toPx(),
                        y = shadowSpec.penumbraOffsetY.toPx()
                    ),
                    blurRadius = shadowSpec.penumbraBlur.toPx().coerceAtLeast(0f)
                )
            } else {
                null
            }
            umbra to penumbra
        }
    }

    val glyphAlpha = color.alpha
    val solidColor = color.copy(alpha = 1f)

    Box(
        modifier = modifier.then(
            if (glyphAlpha < 0.999f) {
                Modifier.graphicsLayer { alpha = glyphAlpha }
            } else {
                Modifier
            }
        )
    ) {
        // Ambient penumbra pass (hidden from accessibility so TalkBack reads the label once)
        if (penumbraShadow != null) {
            Text(
                text = text,
                style = resolvedStyle.copy(shadow = penumbraShadow),
                color = solidColor,
                maxLines = maxLines,
                overflow = overflow,
                modifier = Modifier.clearAndSetSemantics {}
            )
        }
        // Contact umbra + crisp foreground glyphs
        Text(
            text = text,
            style = if (umbraShadow != null) resolvedStyle.copy(shadow = umbraShadow) else resolvedStyle,
            color = solidColor,
            maxLines = maxLines,
            overflow = overflow
        )
    }
}

/**
 * Icon rendered over translucent glass with a two-layer blurred vector shadow matching
 * [AuroDsGlassText]. Blurred shadow passes use extra padding (`iconSize + 18.dp`) with
 * `Shader.TileMode.DECAL` so the shadow never clips at the icon bounds.
 */
@Composable
fun AuroDsGlassIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    tint: Color,
    iconSize: Dp = 24.dp,
    modifier: Modifier = Modifier,
    shadowSpec: AuroDsGlassShadowSpec = AuroDsGlassShadowSpec.Default,
    enableShadow: Boolean = true
) {
    val umbraAlpha = (shadowSpec.umbraAlpha * shadowSpec.iconShadowScale * tint.alpha).coerceIn(0f, 1f)
    val penumbraAlpha = (shadowSpec.penumbraAlpha * shadowSpec.iconShadowScale * tint.alpha).coerceIn(0f, 1f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        if (enableShadow && (umbraAlpha > 0.005f || penumbraAlpha > 0.005f)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val density = LocalDensity.current
                val shadowBoxSize = iconSize + 18.dp
                val (umbraEffect, penumbraEffect) = remember(
                    density,
                    shadowSpec.umbraBlur,
                    shadowSpec.penumbraBlur
                ) {
                    with(density) {
                        val umbraPx = shadowSpec.umbraBlur.toPx().coerceAtLeast(0.5f)
                        val penumbraPx = (shadowSpec.penumbraBlur * 0.65f).toPx().coerceAtLeast(0.5f)
                        val umbra = RenderEffect.createBlurEffect(
                            umbraPx,
                            umbraPx,
                            Shader.TileMode.DECAL
                        ).asComposeRenderEffect()
                        val penumbra = RenderEffect.createBlurEffect(
                            penumbraPx,
                            penumbraPx,
                            Shader.TileMode.DECAL
                        ).asComposeRenderEffect()
                        umbra to penumbra
                    }
                }
                val (umbraOffsetPx, penumbraOffsetPx) = remember(density, shadowSpec) {
                    with(density) {
                        Offset(
                            (shadowSpec.offsetX * 0.35f).toPx(),
                            shadowSpec.umbraOffsetY.toPx()
                        ) to Offset(
                            shadowSpec.offsetX.toPx(),
                            shadowSpec.penumbraOffsetY.toPx()
                        )
                    }
                }

                // Ambient penumbra pass
                if (penumbraAlpha > 0.005f) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .layout { measurable, _ ->
                                val px = shadowBoxSize.roundToPx()
                                val placeable = measurable.measure(Constraints.fixed(px, px))
                                layout(0, 0) {
                                    placeable.place(-px / 2, -px / 2)
                                }
                            }
                            .graphicsLayer {
                                translationX = penumbraOffsetPx.x
                                translationY = penumbraOffsetPx.y
                                renderEffect = penumbraEffect
                            }
                    ) {
                        Icon(
                            imageVector = imageVector,
                            contentDescription = null,
                            tint = Color.Black.copy(alpha = penumbraAlpha),
                            modifier = Modifier.size(iconSize)
                        )
                    }
                }

                // Tight contact umbra pass
                if (umbraAlpha > 0.005f) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .layout { measurable, _ ->
                                val px = shadowBoxSize.roundToPx()
                                val placeable = measurable.measure(Constraints.fixed(px, px))
                                layout(0, 0) {
                                    placeable.place(-px / 2, -px / 2)
                                }
                            }
                            .graphicsLayer {
                                translationX = umbraOffsetPx.x
                                translationY = umbraOffsetPx.y
                                renderEffect = umbraEffect
                            }
                    ) {
                        Icon(
                            imageVector = imageVector,
                            contentDescription = null,
                            tint = Color.Black.copy(alpha = umbraAlpha),
                            modifier = Modifier.size(iconSize)
                        )
                    }
                }
            } else {
                val density = LocalDensity.current
                val (fallbackX, fallbackY) = remember(density, shadowSpec.offsetX, shadowSpec.penumbraOffsetY) {
                    with(density) {
                        shadowSpec.offsetX.toPx() to shadowSpec.penumbraOffsetY.toPx()
                    }
                }
                Icon(
                    imageVector = imageVector,
                    contentDescription = null,
                    tint = Color.Black.copy(alpha = (0.28f * shadowSpec.iconShadowScale * tint.alpha).coerceIn(0f, 1f)),
                    modifier = Modifier
                        .size(iconSize)
                        .graphicsLayer {
                            translationX = fallbackX
                            translationY = fallbackY
                        }
                )
            }
        }

        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}
