package com.lucas.auro.designsystem.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.lucas.auro.designsystem.shape.ContinuousRoundedCornerShape
import kotlin.math.roundToInt

/**
 * Optical recipe for Aurō DS organic glass surfaces.
 * Neutral/smoked only: zero album color tint, zero milky white wash, zero thick border.
 */
@Immutable
data class AuroDsOrganicGlassSpec(
    val name: String,
    val blur: Dp,
    val band: Dp,
    val bend: Dp,
    val chromaticAberration: Float,
    val saturation: Float,
    val smokeTint: Color,
    val rimStrength: Float,
    val rimWidth: Dp,
    val adaptiveDarken: Float
) {
    companion object {
        /** Balanced smoked organic glass with subtle edge refraction and ultra-fine specular rim. */
        val SmokedOrganic = AuroDsOrganicGlassSpec(
            name = "Fumê Orgânico",
            blur = 16.dp,
            band = 14.dp,
            bend = 15.dp,
            chromaticAberration = 0.08f,
            saturation = 1.18f,
            smokeTint = Color.Black.copy(alpha = 0.34f),
            rimStrength = 0.22f,
            rimWidth = 0.75.dp,
            adaptiveDarken = 0.38f
        )

        /** High-clarity optical lens glass with stronger edge bend and crisp chromatic fringe. */
        val ClearLens = AuroDsOrganicGlassSpec(
            name = "Cristalino",
            blur = 8.dp,
            band = 15.dp,
            bend = 18.dp,
            chromaticAberration = 0.12f,
            saturation = 1.22f,
            smokeTint = Color.Black.copy(alpha = 0.22f),
            rimStrength = 0.30f,
            rimWidth = 0.75.dp,
            adaptiveDarken = 0.40f
        )

        /** Deep smoked frosted glass with zero drawn rim edge. */
        val DeepFrosted = AuroDsOrganicGlassSpec(
            name = "Fosco s/ Rim",
            blur = 24.dp,
            band = 12.dp,
            bend = 8.dp,
            chromaticAberration = 0.0f,
            saturation = 1.16f,
            smokeTint = Color.Black.copy(alpha = 0.40f),
            rimStrength = 0.0f,
            rimWidth = 0.dp,
            adaptiveDarken = 0.36f
        )

        val AllPresets: List<AuroDsOrganicGlassSpec> = listOf(
            SmokedOrganic,
            ClearLens,
            DeepFrosted
        )
    }
}

/**
 * Holds a live GraphicsLayer snapshot of the sibling scrolling backdrop beneath glass surfaces.
 * Uses plain mutable fields instead of Snapshot state so scroll/draw stays out of Composition.
 */
class AuroDsBackdropState internal constructor(
    val layer: GraphicsLayer,
    internal val readInvalidation: () -> Unit
) {
    @Volatile
    var hasRecorded: Boolean = false
        internal set

    var originInRoot: Offset = Offset.Zero
        internal set
}

@Composable
fun rememberAuroBackdropState(
    invalidateOn: () -> Unit = {}
): AuroDsBackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer, invalidateOn) { AuroDsBackdropState(layer, invalidateOn) }
}

/**
 * Records the sibling content into [state] so floating [AuroDsOrganicGlassBox] surfaces
 * can blur and refract live pixels underneath them.
 *
 * Attach ONLY to the background sibling underneath the glass — never to an ancestor of the glass.
 */
fun Modifier.auroBackdropSource(
    state: AuroDsBackdropState,
    backgroundColor: Color = Color.Black
): Modifier = this
    .onGloballyPositioned { coords ->
        state.originInRoot = coords.positionInRoot()
    }
    .drawWithContent {
        state.layer.record {
            drawRect(backgroundColor)
            this@drawWithContent.drawContent()
        }
        state.hasRecorded = true
        drawLayer(state.layer)
    }

private class OriginHolder(var value: Offset = Offset.Zero)

private const val AURO_ORGANIC_GLASS_AGSL = """
uniform shader uContent;
uniform float2 uSize;
uniform float  uPad;
uniform float  uRadius;
uniform float  uBand;
uniform float  uBend;
uniform float  uChroma;
uniform float  uSaturation;
uniform float4 uSmokeTint;
uniform float  uRim;
uniform float  uRimWidth;
uniform float  uAdaptiveDarken;

float sdBox(float2 p, float2 h, float r) {
    float2 q = abs(p) - h + float2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, float2(0.0))) - r;
}

half4 main(float2 coord) {
    float2 h = uSize * 0.5;
    float2 p = coord - float2(uPad) - h;
    float r = min(uRadius, min(h.x, h.y));
    float d = sdBox(p, h, r);
    if (d > 0.5) return half4(0.0);

    float2 n = float2(
        sdBox(p + float2(1.0, 0.0), h, r) - sdBox(p - float2(1.0, 0.0), h, r),
        sdBox(p + float2(0.0, 1.0), h, r) - sdBox(p - float2(0.0, 1.0), h, r));
    n /= max(length(n), 0.0001);

    // Optical edge lens: calm flat center for legible text, curved bend strictly at perimeter
    float safeBand = max(uBand, 1.0);
    float band = min(safeBand, min(uSize.x, uSize.y) * 0.34);
    float t = clamp(1.0 + d / band, 0.0, 1.0);
    float2 off = n * ((1.0 - sqrt(max(1.0 - t * t, 0.0))) * uBend * (band / safeBand));

    // Chromatic dispersion around refracted edge
    float3 col = float3(
        uContent.eval(coord + off * (1.0 - uChroma)).r,
        uContent.eval(coord + off).g,
        uContent.eval(coord + off * (1.0 + uChroma)).b);

    // Subtle vibrancy + adaptive darken over bright covers + pure neutral dark smoke
    float luma = dot(col, float3(0.2126, 0.7152, 0.0722));
    col = mix(float3(luma), col, uSaturation);
    col *= 1.0 - uAdaptiveDarken * smoothstep(0.56, 0.82, luma);
    col = mix(col, uSmokeTint.rgb, uSmokeTint.a);

    // Ultra-fine directional specular rim (light from top-left, subtle return bottom-right)
    if (uRim > 0.001 && uRimWidth > 0.01) {
        float facing = abs(dot(n, normalize(float2(-0.55, -0.83))));
        float ring = smoothstep(-uRimWidth - 0.5, -uRimWidth + 0.5, d);
        col = mix(col, float3(1.0), ring * uRim * (0.20 + 0.80 * facing * facing));
        col = mix(col, float3(1.0), (1.0 - smoothstep(0.0, band * 0.55, -d)) * facing * facing * 0.032);
    }

    float a = clamp(0.5 - d, 0.0, 1.0);
    return half4(half3(clamp(col, float3(0.0), float3(1.0))) * half(a), half(a));
}
"""

/**
 * Reusable organic glass container clipped to a continuous squircle ([ContinuousRoundedCornerShape]).
 *
 * - Android 13+ (API 33+): real live blur + AGSL edge-bend lens refraction + subtle chromatic fringe + directional rim.
 * - Android 12 (API 31–32): real live [RenderEffect.createBlurEffect] + neutral smoke + directional rim hairline.
 * - Android 8–11 (API 26–30): dark smoked translucent plate fallback with soft top sheen.
 */
@Composable
fun AuroDsOrganicGlassBox(
    backdropState: AuroDsBackdropState,
    cornerRadius: Dp,
    spec: AuroDsOrganicGlassSpec = AuroDsOrganicGlassSpec.SmokedOrganic,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = remember(cornerRadius) {
        ContinuousRoundedCornerShape(size = cornerRadius, cornerSmoothing = 0.6f)
    }

    when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
            OrganicGlassApi33(
                backdropState = backdropState,
                shape = shape,
                cornerRadius = cornerRadius,
                spec = spec,
                modifier = modifier,
                content = content
            )
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            OrganicGlassApi31(
                backdropState = backdropState,
                shape = shape,
                spec = spec,
                modifier = modifier,
                content = content
            )
        }
        else -> {
            OrganicGlassLegacy(
                shape = shape,
                spec = spec,
                modifier = modifier,
                content = content
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun OrganicGlassApi33(
    backdropState: AuroDsBackdropState,
    shape: ContinuousRoundedCornerShape,
    cornerRadius: Dp,
    spec: AuroDsOrganicGlassSpec,
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val density = LocalDensity.current
    val originHolder = remember { OriginHolder() }
    var measuredSize by remember { mutableStateOf(IntSize.Zero) }
    val shader = remember { RuntimeShader(AURO_ORGANIC_GLASS_AGSL) }

    val blurPx = with(density) { spec.blur.toPx() }.coerceAtLeast(0.5f)
    val bendPx = with(density) { spec.bend.toPx() }
    val pad = (bendPx * 1.25f + blurPx * 2f).roundToInt().coerceAtLeast(1)

    val effect = remember(measuredSize, spec, cornerRadius, density) {
        if (measuredSize == IntSize.Zero) {
            null
        } else {
            with(density) {
                shader.setFloatUniform("uSize", measuredSize.width.toFloat(), measuredSize.height.toFloat())
                shader.setFloatUniform("uPad", pad.toFloat())
                val safeRadiusPx = cornerRadius.toPx()
                    .coerceAtMost(minOf(measuredSize.width, measuredSize.height) * 0.5f)
                shader.setFloatUniform("uRadius", safeRadiusPx)
                shader.setFloatUniform("uBand", spec.band.toPx())
                shader.setFloatUniform("uBend", bendPx)
                shader.setFloatUniform("uChroma", spec.chromaticAberration)
                shader.setFloatUniform("uSaturation", spec.saturation)
                shader.setFloatUniform(
                    "uSmokeTint",
                    spec.smokeTint.red,
                    spec.smokeTint.green,
                    spec.smokeTint.blue,
                    spec.smokeTint.alpha
                )
                shader.setFloatUniform("uRim", spec.rimStrength)
                shader.setFloatUniform("uRimWidth", spec.rimWidth.toPx())
                shader.setFloatUniform("uAdaptiveDarken", spec.adaptiveDarken)
                RenderEffect.createChainEffect(
                    RenderEffect.createRuntimeShaderEffect(shader, "uContent"),
                    RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
                ).asComposeRenderEffect()
            }
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .onGloballyPositioned { coords ->
                originHolder.value = coords.positionInRoot()
                if (measuredSize != coords.size) measuredSize = coords.size
            }
    ) {
        if (effect != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(
                            Constraints.fixed(
                                constraints.maxWidth + pad * 2,
                                constraints.maxHeight + pad * 2
                            )
                        )
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.place(-pad, -pad)
                        }
                    }
                    .graphicsLayer { renderEffect = effect }
                    .drawBehind {
                        backdropState.readInvalidation()
                        drawRect(Color.Black)
                        if (!backdropState.hasRecorded) return@drawBehind
                        translate(
                            left = backdropState.originInRoot.x - originHolder.value.x + pad,
                            top = backdropState.originInRoot.y - originHolder.value.y + pad
                        ) {
                            drawLayer(backdropState.layer)
                        }
                    }
            )
        }
        content()
    }
}

@RequiresApi(Build.VERSION_CODES.S)
@Composable
private fun OrganicGlassApi31(
    backdropState: AuroDsBackdropState,
    shape: ContinuousRoundedCornerShape,
    spec: AuroDsOrganicGlassSpec,
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val originHolder = remember { OriginHolder() }
    val density = LocalDensity.current
    val blurPx = with(density) { spec.blur.toPx() }.coerceAtLeast(0.5f)
    val blurEffect = remember(blurPx) {
        RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP).asComposeRenderEffect()
    }

    Box(
        modifier = modifier
            .clip(shape)
            .onGloballyPositioned { coords ->
                originHolder.value = coords.positionInRoot()
            }
    ) {
        // Real live backdrop blur using direct RenderEffect on opaque recorded backdrop layer
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    renderEffect = blurEffect
                }
                .drawBehind {
                    backdropState.readInvalidation()
                    drawRect(Color.Black)
                    if (!backdropState.hasRecorded) return@drawBehind
                    translate(
                        left = backdropState.originInRoot.x - originHolder.value.x,
                        top = backdropState.originInRoot.y - originHolder.value.y
                    ) {
                        drawLayer(backdropState.layer)
                    }
                }
        )

        // Neutral dark smoke + subtle directional optical sheen + ultra-fine squircle hairline rim
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val topSheen = Brush.verticalGradient(
                        0.00f to Color.White.copy(alpha = if (spec.rimStrength > 0.001f) 0.12f else 0.04f),
                        0.32f to Color.White.copy(alpha = if (spec.rimStrength > 0.001f) 0.025f else 0.0f),
                        1.00f to Color.Transparent
                    )
                    val hasRim = spec.rimStrength > 0.001f && spec.rimWidth > 0.dp
                    val rimWidthPx = spec.rimWidth.toPx()
                    val outline = if (hasRim) shape.createOutline(size, layoutDirection, this) else null
                    val rimBrush = if (hasRim) {
                        Brush.linearGradient(
                            0.00f to Color.White.copy(alpha = (spec.rimStrength * 1.35f).coerceAtMost(0.68f)),
                            0.42f to Color.White.copy(alpha = spec.rimStrength * 0.22f),
                            0.72f to Color.White.copy(alpha = spec.rimStrength * 0.18f),
                            1.00f to Color.White.copy(alpha = spec.rimStrength * 0.85f),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        )
                    } else null

                    onDrawBehind {
                        drawRect(spec.smokeTint)
                        drawRect(topSheen)
                        if (outline != null && rimBrush != null) {
                            drawOutline(
                                outline = outline,
                                brush = rimBrush,
                                style = Stroke(width = rimWidthPx)
                            )
                        }
                    }
                }
        )

        content()
    }
}

@Composable
private fun OrganicGlassLegacy(
    shape: ContinuousRoundedCornerShape,
    spec: AuroDsOrganicGlassSpec,
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .drawWithCache {
                val plate = Color(0xDE101116)
                val sheen = Brush.verticalGradient(
                    0.00f to Color.White.copy(alpha = if (spec.rimStrength > 0.001f) 0.09f else 0.04f),
                    0.35f to Color.Transparent
                )
                onDrawBehind {
                    drawRect(plate)
                    drawRect(sheen)
                }
            }
    ) {
        content()
    }
}
