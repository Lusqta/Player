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
 * Optical recipe matched to the reference organic crystal video (`pin_ref.mp4`):
 * - Pure neutral/smoked crystal (zero album tint, zero rainbow RGB split, zero milky wash).
 * - Backdrop-coupled caustic bevel highlight: quiet over pure black, lights up where light hits the rim.
 * - Satin-frosted 12-tap interior with crisp Snell-refracted squircle convex bezel (`n = 1.50`).
 */
@Immutable
data class AuroDsOrganicGlassSpec(
    val name: String,
    val preBlur: Dp,
    val coreBlur: Dp,
    val band: Dp,
    val bend: Dp,
    val saturation: Float,
    val smokeAlpha: Float,
    val causticStrength: Float,
    val ambientRim: Float,
    val rimWidth: Dp,
    val creaseStrength: Float,
    val adaptiveDarken: Float
) {
    fun toClipboardSummary(): String = buildString {
        append("preBlur=${"%.1f".format(java.util.Locale.US, preBlur.value)}dp, ")
        append("coreBlur=${"%.1f".format(java.util.Locale.US, coreBlur.value)}dp, ")
        append("band=${"%.1f".format(java.util.Locale.US, band.value)}dp, ")
        append("bend=${"%.1f".format(java.util.Locale.US, bend.value)}dp, ")
        append("caustic=${"%.2f".format(java.util.Locale.US, causticStrength)}, ")
        append("ambientRim=${"%.2f".format(java.util.Locale.US, ambientRim)}, ")
        append("rimWidth=${"%.1f".format(java.util.Locale.US, rimWidth.value)}dp, ")
        append("smoke=${"%.2f".format(java.util.Locale.US, smokeAlpha)}, ")
        append("crease=${"%.2f".format(java.util.Locale.US, creaseStrength)}, ")
        append("sat=${"%.2f".format(java.util.Locale.US, saturation)}, ")
        append("darken=${"%.2f".format(java.util.Locale.US, adaptiveDarken)}")
    }

    companion object {
        /** Exact optical match to the 10s organic crystal reference video. */
        val Crystal = AuroDsOrganicGlassSpec(
            name = "Cristal Orgânico",
            preBlur = 4.5.dp,
            coreBlur = 11.5.dp,
            band = 13.5.dp,
            bend = 18.dp,
            saturation = 1.08f,
            smokeAlpha = 0.24f,
            causticStrength = 0.64f,
            ambientRim = 0.14f,
            rimWidth = 1.1.dp,
            creaseStrength = 0.20f,
            adaptiveDarken = 0.22f
        )
    }
}

/**
 * Holds a live GraphicsLayer snapshot of the sibling scrolling/animated backdrop beneath glass surfaces.
 * Uses plain mutable fields + an optional Draw-phase invalidation lambda to stay out of Composition.
 */
class AuroDsBackdropState internal constructor(
    val layer: GraphicsLayer,
    internal val readInvalidation: () -> Unit,
    internal val backgroundColor: Color
) {
    @Volatile
    var hasRecorded: Boolean = false
        internal set

    var originInRoot: Offset = Offset.Zero
        internal set
}

@Composable
fun rememberAuroBackdropState(
    backgroundColor: Color = Color.Black,
    invalidateOn: () -> Unit = {}
): AuroDsBackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer, backgroundColor, invalidateOn) {
        AuroDsBackdropState(layer, invalidateOn, backgroundColor)
    }
}

/**
 * Records sibling content into [state] with an opaque background fill so floating
 * [AuroDsOrganicGlassBox] surfaces can frost, refract, and compute edge caustics live.
 *
 * Attach ONLY to the background sibling underneath the glass — never to an ancestor of the glass.
 */
fun Modifier.auroBackdropSource(
    state: AuroDsBackdropState,
    backgroundColor: Color = state.backgroundColor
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

private const val AURO_CRYSTAL_GLASS_AGSL = """
uniform shader uContent;
uniform float2 uSize;
uniform float  uPad;
uniform float  uRadius;
uniform float  uBand;
uniform float  uBend;
uniform float  uCoreBlur;
uniform float  uSaturation;
uniform float  uSmokeAlpha;
uniform float  uCaustic;
uniform float  uAmbientRim;
uniform float  uRimWidth;
uniform float  uCrease;
uniform float  uAdaptiveDarken;

float sdSquircleBox(float2 p, float2 h, float r) {
    float2 q = abs(p) - h + float2(r);
    float2 pos = max(q, float2(0.0));
    float lp = (pos.x + pos.y > 0.0001)
        ? pow(pow(max(pos.x, 0.00001), 3.2) + pow(max(pos.y, 0.00001), 3.2), 0.3125)
        : 0.0;
    return min(max(q.x, q.y), 0.0) + lp - r;
}

float3 sampleFrostedCore(float2 center, float radius) {
    float3 acc = float3(0.0);
    // 12-tap dual-ring Vogel / golden-angle kernel (constant loop bound for AGSL)
    for (int i = 0; i < 12; i++) {
        float fi = float(i);
        float angle = fi * 2.39996323;
        float frac = (fi + 0.5) / 12.0;
        float r = radius * sqrt(frac);
        float2 offset = float2(cos(angle), sin(angle)) * r;
        acc += uContent.eval(center + offset).rgb;
    }
    return acc / 12.0;
}

half4 main(float2 coord) {
    float2 h = uSize * 0.5;
    float2 p = coord - float2(uPad) - h;
    float r = min(uRadius, min(h.x, h.y));
    float d = sdSquircleBox(p, h, r);
    if (d > 0.5) return half4(0.0);

    float2 n = float2(
        sdSquircleBox(p + float2(1.0, 0.0), h, r) - sdSquircleBox(p - float2(1.0, 0.0), h, r),
        sdSquircleBox(p + float2(0.0, 1.0), h, r) - sdSquircleBox(p - float2(0.0, 1.0), h, r));
    n /= max(length(n), 0.0001);

    float safeBand = max(uBand, 1.0);
    float band = min(safeBand, min(uSize.x, uSize.y) * 0.42);

    // True Snell convex squircle dome refraction (n = 1.50), pure neutral crystal (zero RGB split)
    float u = clamp(-d / band, 0.0, 1.0);
    float inv = 1.0 - u;
    float inv2 = inv * inv;
    float inv3 = inv2 * inv;
    float inv4 = inv2 * inv2;
    float dome = pow(max(1.0 - inv4, 0.0001), 0.25);
    float slope = inv3 / max(dome * dome * dome, 0.08);
    float theta1 = atan(min(slope * 1.35, 8.0));
    float theta2 = asin(clamp(sin(theta1) / 1.50, -0.999, 0.999));
    float refractMag = dome * tan(theta1 - theta2);
    float2 refractCoord = coord + n * (refractMag * uBend * (band / safeBand));

    // Silky satin-frosted core inside, crisp refractive bezel along the curved edge
    float coreFactor = smoothstep(0.0, band * 1.15, -d);
    float blurRadius = uCoreBlur * coreFactor;
    float3 crispEdge = uContent.eval(refractCoord).rgb;
    float3 frostedCore = (blurRadius > 0.35)
        ? sampleFrostedCore(refractCoord, blurRadius)
        : crispEdge;
    float3 col = mix(crispEdge, frostedCore, coreFactor);

    // Gentle natural saturation fidelity (never neon, zero chromatic fringe)
    float luma = dot(col, float3(0.2126, 0.7152, 0.0722));
    col = mix(float3(luma), col, uSaturation);

    // Probe backdrop luminance just outside the bezel to drive real light-reactive edge caustics
    float3 edgeA = uContent.eval(coord + n * (band * 0.42)).rgb;
    float3 edgeB = uContent.eval(coord + n * (band * 0.90)).rgb;
    float3 edgeCol = mix(edgeA, edgeB, 0.45);
    float edgeLuma = dot(edgeCol, float3(0.2126, 0.7152, 0.0722));
    float lightCatch = smoothstep(0.06, 0.86, edgeLuma);

    // Internal total-reflection dark crease just inside the bright bevel (3D thickness cue)
    float creaseSigma = max(band * 0.22, 1.0);
    float creaseDist = (-d - band * 0.26) / creaseSigma;
    float crease = exp(-(creaseDist * creaseDist));
    col *= 1.0 - crease * uCrease * (0.45 + 0.55 * smoothstep(0.12, 0.85, edgeLuma));

    // Subtle vertical 3D thickness shading + top diffuse catch
    float topGrazing = clamp(-n.y * 0.5 + 0.5, 0.0, 1.0);
    float bottomBounce = clamp(n.y * 0.5 + 0.5, 0.0, 1.0);
    float bottomDepth = smoothstep(-0.2, 0.9, p.y / max(h.y, 1.0)) * (1.0 - smoothstep(0.0, band * 1.4, -d));
    col *= 1.0 - 0.16 * bottomDepth;
    float topCatch = (1.0 - smoothstep(0.0, band * 0.95, -d)) * pow(max(topGrazing, 0.0001), 2.0);
    col += float3(1.0) * (topCatch * (0.04 + 0.06 * edgeLuma));

    // Deep obsidian smoke + gentle highlight protection when pure white glides behind white labels
    col = mix(col, float3(0.025, 0.025, 0.030), uSmokeAlpha);
    float smokedLuma = dot(col, float3(0.2126, 0.7152, 0.0722));
    col *= 1.0 - uAdaptiveDarken * smoothstep(0.64, 0.92, smokedLuma);

    // Backdrop-coupled caustic bezel highlight + whisper-quiet ambient bevel over pure black
    float causticBand = smoothstep(-band * 0.46, -0.5, d);
    float outerLip = smoothstep(-max(uRimWidth, 0.5) * 1.8, -max(uRimWidth, 0.5) * 0.15, d);
    float ambientBevel = uAmbientRim * (0.18 + 0.82 * pow(max(topGrazing, 0.0001), 2.2))
                       + uAmbientRim * 0.28 * pow(max(bottomBounce, 0.0001), 2.5);
    float causticRim = lightCatch * uCaustic;

    float3 rimColor = mix(float3(1.0), clamp(edgeCol * 1.35 + float3(0.18), 0.0, 1.0), 0.35);
    col += rimColor * (causticBand * lightCatch * uCaustic * 0.22);
    col = mix(col, rimColor, clamp(outerLip * (ambientBevel + causticRim * 0.88), 0.0, 0.95));

    float a = clamp(0.5 - d, 0.0, 1.0);
    return half4(half3(clamp(col, float3(0.0), float3(1.0))) * half(a), half(a));
}
"""

/**
 * Reusable organic crystal glass container clipped to a continuous G2 squircle ([ContinuousRoundedCornerShape]).
 *
 * - Android 13+ (API 33+): exact AGSL Snell refraction (`n = 1.50`), 12-tap satin core blur,
 *   backdrop-coupled caustic bevel highlight, internal thickness crease, and zero RGB split.
 * - Android 12 (API 31–32): real live [RenderEffect.createBlurEffect] + obsidian smoke + whisper top bevel.
 * - Android 8–11 (API 26–30): dark obsidian translucent plate fallback with soft top sheen.
 */
@Composable
fun AuroDsOrganicGlassBox(
    backdropState: AuroDsBackdropState,
    cornerRadius: Dp,
    spec: AuroDsOrganicGlassSpec = AuroDsOrganicGlassSpec.Crystal,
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
    val shader = remember { RuntimeShader(AURO_CRYSTAL_GLASS_AGSL) }

    val preBlurPx = with(density) { spec.preBlur.toPx() }.coerceAtLeast(0.5f)
    val coreBlurPx = with(density) { spec.coreBlur.toPx() }.coerceAtLeast(0f)
    val bendPx = with(density) { spec.bend.toPx() }
    val maxPadPx = with(density) { 96.dp.toPx().roundToInt() }
    val pad = (bendPx * 1.35f + coreBlurPx * 1.25f + preBlurPx * 2.0f)
        .roundToInt()
        .coerceIn(2, maxPadPx)

    val effect = remember(measuredSize, spec, cornerRadius, density) {
        if (measuredSize == IntSize.Zero) {
            null
        } else {
            with(density) {
                val safeRadiusPx = cornerRadius.toPx()
                    .coerceAtMost(minOf(measuredSize.width, measuredSize.height) * 0.5f)
                shader.setFloatUniform("uSize", measuredSize.width.toFloat(), measuredSize.height.toFloat())
                shader.setFloatUniform("uPad", pad.toFloat())
                shader.setFloatUniform("uRadius", safeRadiusPx)
                shader.setFloatUniform("uBand", spec.band.toPx())
                shader.setFloatUniform("uBend", bendPx)
                shader.setFloatUniform("uCoreBlur", coreBlurPx)
                shader.setFloatUniform("uSaturation", spec.saturation)
                shader.setFloatUniform("uSmokeAlpha", spec.smokeAlpha)
                shader.setFloatUniform("uCaustic", spec.causticStrength)
                shader.setFloatUniform("uAmbientRim", spec.ambientRim)
                shader.setFloatUniform("uRimWidth", spec.rimWidth.toPx())
                shader.setFloatUniform("uCrease", spec.creaseStrength)
                shader.setFloatUniform("uAdaptiveDarken", spec.adaptiveDarken)
                RenderEffect.createChainEffect(
                    RenderEffect.createRuntimeShaderEffect(shader, "uContent"),
                    RenderEffect.createBlurEffect(preBlurPx, preBlurPx, Shader.TileMode.CLAMP)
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
                        drawRect(backdropState.backgroundColor)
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
    val blurPx = with(density) { (spec.preBlur + spec.coreBlur).toPx() }.coerceAtLeast(0.5f)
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
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    renderEffect = blurEffect
                }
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

        // Obsidian smoked veil + whisper-quiet top-bezel sheen & hairline matching quiet crystal frame
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val smokeColor = Color(0xFF070709).copy(alpha = (spec.smokeAlpha + 0.10f).coerceAtMost(0.58f))
                    val topSheen = Brush.verticalGradient(
                        0.00f to Color.White.copy(alpha = 0.08f),
                        0.28f to Color.White.copy(alpha = 0.015f),
                        1.00f to Color.Transparent
                    )
                    val rimAlpha = (spec.ambientRim * 1.3f).coerceAtMost(0.42f)
                    val rimWidthPx = spec.rimWidth.toPx().coerceAtLeast(0.75.dp.toPx())
                    val outline = shape.createOutline(size, layoutDirection, this)
                    val rimBrush = Brush.verticalGradient(
                        0.00f to Color.White.copy(alpha = rimAlpha),
                        0.45f to Color.White.copy(alpha = rimAlpha * 0.25f),
                        0.80f to Color.White.copy(alpha = rimAlpha * 0.18f),
                        1.00f to Color.White.copy(alpha = rimAlpha * 0.48f)
                    )

                    onDrawBehind {
                        drawRect(smokeColor)
                        drawRect(topSheen)
                        drawOutline(
                            outline = outline,
                            brush = rimBrush,
                            style = Stroke(width = rimWidthPx)
                        )
                    }
                }
        )

        content()
    }
}

@Composable
private fun OrganicGlassLegacy(
    shape: ContinuousRoundedCornerShape,
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .drawWithCache {
                val plate = Color(0xDE0C0C10)
                val sheen = Brush.verticalGradient(
                    0.00f to Color.White.copy(alpha = 0.07f),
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
