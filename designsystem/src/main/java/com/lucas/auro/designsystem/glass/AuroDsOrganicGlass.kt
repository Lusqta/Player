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
import androidx.compose.ui.graphics.BlendMode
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Shape
import com.lucas.auro.designsystem.shape.ContinuousRoundedCornerShape
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Optical recipe matched strictly to the 10s reference crystal video (`pin_ref.mp4`):
 * - Pure neutral crystal with subtle physical volume (`glassLift`) over pure OLED black.
 * - Strictly inward (`-n`) convex lens refraction — never samples black voids outside the control.
 * - Razor-thin light-reactive Fresnel hairline with zero dark crease moat.
 */
@Immutable
data class AuroDsOrganicGlassSpec(
    val name: String,
    val blur: Dp,
    val band: Dp,
    val bend: Dp,
    val causticStrength: Float,
    val ambientRim: Float,
    val rimWidth: Dp,
    val smokeAlpha: Float,
    val glassLift: Float,
    val saturation: Float,
    val adaptiveDarken: Float,
    val adaptiveStartLuma: Float = 0.58f
) {
    fun withAutoProtect(): AuroDsOrganicGlassSpec = copy(
        name = "Cristal · Auto Sutil",
        adaptiveDarken = 0.36f,
        adaptiveStartLuma = 0.58f
    )

    fun withoutAutoProtect(): AuroDsOrganicGlassSpec = copy(
        name = "Cristal · Sem Proteção",
        adaptiveDarken = 0.0f,
        adaptiveStartLuma = 0.68f
    )

    fun toClipboardSummary(): String = buildString {
        append("blur=${"%.1f".format(Locale.US, blur.value)}dp, ")
        append("band=${"%.1f".format(Locale.US, band.value)}dp, ")
        append("bend=${"%.1f".format(Locale.US, bend.value)}dp, ")
        append("caustic=${"%.2f".format(Locale.US, causticStrength)}, ")
        append("ambientRim=${"%.2f".format(Locale.US, ambientRim)}, ")
        append("rimWidth=${"%.2f".format(Locale.US, rimWidth.value)}dp, ")
        append("smoke=${"%.2f".format(Locale.US, smokeAlpha)}, ")
        append("glassLift=${"%.3f".format(Locale.US, glassLift)}, ")
        append("sat=${"%.2f".format(Locale.US, saturation)}, ")
        append("darken=${"%.2f".format(Locale.US, adaptiveDarken)}, ")
        append("lumaStart=${"%.2f".format(Locale.US, adaptiveStartLuma)}")
    }

    companion object {
        /** User-calibrated organic crystal preset with subtle automatic bright-cover protection. */
        val Crystal = AuroDsOrganicGlassSpec(
            name = "Cristal Orgânico",
            blur = 2.1.dp,
            band = 7.5.dp,
            bend = 20.0.dp,
            causticStrength = 0.25f,
            ambientRim = 0.13f,
            rimWidth = 1.10.dp,
            smokeAlpha = 0.10f,
            glassLift = 0.062f,
            saturation = 0.80f,
            adaptiveDarken = 0.36f,
            adaptiveStartLuma = 0.58f
        )

        /** Alias kept for source compatibility — automatic protection is now the default [Crystal] preset. */
        val CrystalAuto = Crystal

        /** Independent crystal glass preset for Player 3+2 deck and circular/capsule buttons (Opção A · Lapidada). */
        val Buttons = AuroDsOrganicGlassSpec(
            name = "Cristal · Botões",
            blur = 3.5.dp,
            band = 7.2.dp,
            bend = 13.6.dp,
            causticStrength = 0.55f,
            ambientRim = 0.11f,
            rimWidth = 0.75.dp,
            smokeAlpha = 0.11f,
            glassLift = 0.082f,
            saturation = 1.12f,
            adaptiveDarken = 0.36f,
            adaptiveStartLuma = 0.58f
        )
    }
}

/**
 * Holds a live GraphicsLayer snapshot of the sibling scrolling/animated backdrop beneath glass surfaces.
 * Uses plain mutable fields + an optional Draw-phase invalidation lambda to stay out of Composition.
 */
class AuroDsBackdropState internal constructor(
    val layer: GraphicsLayer,
    internal var readInvalidation: () -> Unit,
    internal var backgroundColor: Color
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
    return remember(layer) {
        AuroDsBackdropState(layer, invalidateOn, backgroundColor)
    }.apply {
        this.backgroundColor = backgroundColor
        this.readInvalidation = invalidateOn
    }
}

/**
 * Records sibling content into [state] with an opaque background fill so floating
 * [AuroDsOrganicGlassBox] surfaces can frost, refract, and compute edge Fresnel highlights live.
 *
 * Attach ONLY to the background sibling underneath the glass — never to an ancestor of the glass.
 */
fun Modifier.auroBackdropSource(
    state: AuroDsBackdropState,
    backgroundColor: Color = state.backgroundColor,
    enabled: Boolean = true,
    preserveTransparencyOnScreen: Boolean = false
): Modifier = if (!enabled) {
    this
} else {
    this
        .onGloballyPositioned { coords ->
            state.originInRoot = coords.positionInRoot()
        }
        .drawWithContent {
            state.layer.record {
                drawRect(backgroundColor)
                this@drawWithContent.drawContent()
            }
            state.hasRecorded = true
            if (preserveTransparencyOnScreen) {
                this@drawWithContent.drawContent()
            } else {
                drawLayer(state.layer)
            }
        }
}

/**
 * Lightweight Draw-phase crystal surface for controls resting directly over pure `#000000` OLED
 * (where refraction over flat black is visually identical to the calibrated obsidian plate),
 * preserving the exact `glassLift` volume, whisper top sheen, and vertical Fresnel hairline rim.
 */
fun Modifier.auroStaticCrystalSurface(
    shape: Shape,
    spec: AuroDsOrganicGlassSpec = AuroDsOrganicGlassSpec.Crystal,
    reducedTransparency: Boolean = false
): Modifier = this
    .clip(shape)
    .drawWithCache {
        val basePlate = if (reducedTransparency) {
            Color(0xFF141418)
        } else {
            val lift = (spec.glassLift * 255f).roundToInt().coerceIn(8, 56)
            Color(lift, lift, (lift + 3).coerceAtMost(255))
        }
        val sheenBrush = Brush.verticalGradient(
            0.00f to Color.White.copy(alpha = 0.032f),
            0.40f to Color.Transparent
        )
        val rimAlpha = if (reducedTransparency) {
            spec.ambientRim.coerceIn(0.08f, 0.40f)
        } else {
            spec.ambientRim.coerceIn(0f, 0.50f)
        }
        val rimWidthPx = spec.rimWidth.toPx().coerceAtLeast(0.3.dp.toPx())
        val outline = shape.createOutline(size, layoutDirection, this)
        val rimBrush = Brush.verticalGradient(
            0.00f to Color.White.copy(alpha = rimAlpha * if (reducedTransparency) 1.25f else 1.0f),
            0.45f to Color.White.copy(alpha = rimAlpha * 0.28f),
            1.00f to Color.White.copy(alpha = rimAlpha * 0.40f)
        )
        onDrawBehind {
            drawRect(basePlate)
            if (!reducedTransparency) {
                drawRect(sheenBrush)
            }
            drawOutline(
                outline = outline,
                brush = rimBrush,
                style = Stroke(width = rimWidthPx)
            )
        }
    }

private class OriginHolder(var value: Offset = Offset.Zero)

private const val AURO_CRYSTAL_GLASS_AGSL = """
uniform shader uContent;
uniform float2 uSize;
uniform float  uPad;
uniform float4 uRadii;
uniform float  uExp;
uniform float  uBand;
uniform float  uBend;
uniform float  uCaustic;
uniform float  uAmbientRim;
uniform float  uRimWidth;
uniform float  uSmokeAlpha;
uniform float  uGlassLift;
uniform float  uSaturation;
uniform float  uAdaptiveDarken;
uniform float  uAdaptiveStart;

float sdSquircleBox4(float2 p, float2 h, float4 radii, float expVal) {
    float rTop = (p.x < 0.0) ? radii.x : radii.y;
    float rBot = (p.x < 0.0) ? radii.w : radii.z;
    float r = (p.y < 0.0) ? rTop : rBot;
    r = min(r, min(h.x, h.y));
    float2 q = abs(p) - h + float2(r);
    float2 pos = max(q, float2(0.0));
    float lp = (pos.x + pos.y > 0.0001)
        ? pow(pow(max(pos.x, 0.00001), expVal) + pow(max(pos.y, 0.00001), expVal), 1.0 / expVal)
        : 0.0;
    return min(max(q.x, q.y), 0.0) + lp - r;
}

half4 main(float2 coord) {
    float2 h = uSize * 0.5;
    float2 p = coord - float2(uPad) - h;
    float d = sdSquircleBox4(p, h, uRadii, uExp);
    if (d > 0.5) return half4(0.0);

    float2 n = float2(
        sdSquircleBox4(p + float2(1.0, 0.0), h, uRadii, uExp) - sdSquircleBox4(p - float2(1.0, 0.0), h, uRadii, uExp),
        sdSquircleBox4(p + float2(0.0, 1.0), h, uRadii, uExp) - sdSquircleBox4(p - float2(0.0, 1.0), h, uRadii, uExp));
    n /= max(length(n), 0.0001);

    // Strictly inward (-n) convex lens refraction — never pulls black void from outside the control
    float safeBand = max(uBand, 1.0);
    float band = min(safeBand, min(uSize.x, uSize.y) * 0.45);
    float t = clamp(1.0 + d / band, 0.0, 1.0);
    float bendCurve = pow(max(t, 0.00001), 2.2);
    float effBend = min(uBend, min(h.x, h.y) * 0.92);
    float2 sampleCoord = coord - n * (bendCurve * effBend * (band / safeBand));

    float3 col = uContent.eval(sampleCoord).rgb;

    // Natural vibrancy + subtle physical crystal volume (stealth over black, luminous over light)
    float luma = dot(col, float3(0.2126, 0.7152, 0.0722));
    col = mix(float3(luma), col, uSaturation);
    col = col * (1.0 - uSmokeAlpha) + float3(uGlassLift);
    float postLuma = dot(col, float3(0.2126, 0.7152, 0.0722));
    float brightMask = smoothstep(uAdaptiveStart, 0.98, postLuma);
    float interiorWeight = mix(1.0, 0.52, t * t);
    col *= 1.0 - uAdaptiveDarken * brightMask * interiorWeight;

    // Razor-thin light-reactive Fresnel hairline + whisper-soft top bevel catch (zero dark moat)
    float topGrazing = clamp(-n.y * 0.5 + 0.5, 0.0, 1.0);
    float3 edgeSample = uContent.eval(coord - n * max(uRimWidth * 1.5, 1.5)).rgb;
    float edgeLuma = dot(edgeSample, float3(0.2126, 0.7152, 0.0722));
    float lightCatch = smoothstep(0.10, 0.85, edgeLuma);

    float topSheen = (1.0 - smoothstep(0.0, band * 0.42, -d)) * pow(max(topGrazing, 0.0001), 2.4);
    col += float3(1.0) * (topSheen * (0.032 + 0.045 * lightCatch));

    float rimW = max(uRimWidth, 0.5);
    float rimMask = smoothstep(-rimW, -0.1, d);
    float ambient = uAmbientRim * (0.28 + 0.72 * pow(max(topGrazing, 0.0001), 1.6));
    float rimIntensity = ambient + uCaustic * lightCatch;
    col = mix(col, float3(1.0), clamp(rimMask * rimIntensity, 0.0, 0.65));

    float a = clamp(0.5 - d, 0.0, 1.0);
    return half4(half3(clamp(col, float3(0.0), float3(1.0))) * half(a), half(a));
}
"""

/**
 * Reusable organic crystal glass container clipped to a continuous G2 squircle ([ContinuousRoundedCornerShape]).
 */
@Composable
fun AuroDsOrganicGlassBox(
    backdropState: AuroDsBackdropState,
    cornerRadius: Dp,
    spec: AuroDsOrganicGlassSpec = AuroDsOrganicGlassSpec.Crystal,
    reducedTransparency: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    AuroDsOrganicGlassBox(
        backdropState = backdropState,
        topStart = cornerRadius,
        topEnd = cornerRadius,
        bottomEnd = cornerRadius,
        bottomStart = cornerRadius,
        cornerSmoothing = 0.6f,
        spec = spec,
        reducedTransparency = reducedTransparency,
        modifier = modifier,
        content = content
    )
}

/**
 * Full 4-corner organic crystal glass container supporting asymmetric concentric corners
 * (`cornerSmoothing = 0.6f` for G2 squircles, `0.0f` for true circles/pills).
 *
 * - Reduced transparency: opaque dark neutral surface with directional hairline rim (zero blur/refraction).
 * - Android 13+ (API 33+): single silky hardware Gaussian blur + strictly inward (`-n`) AGSL
 *   convex lens refraction + razor-thin light-reactive Fresnel hairline (zero dark moat).
 * - Android 12 (API 31–32): real live [RenderEffect.createBlurEffect] + subtle volume + thin hairline.
 * - Android 8–11 (API 26–30): dark obsidian translucent plate fallback with soft top sheen.
 */
@Composable
fun AuroDsOrganicGlassBox(
    backdropState: AuroDsBackdropState,
    topStart: Dp,
    topEnd: Dp,
    bottomEnd: Dp,
    bottomStart: Dp,
    cornerSmoothing: Float = 0.6f,
    spec: AuroDsOrganicGlassSpec = AuroDsOrganicGlassSpec.Crystal,
    reducedTransparency: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = remember(topStart, topEnd, bottomEnd, bottomStart, cornerSmoothing) {
        ContinuousRoundedCornerShape(
            topStart = topStart,
            topEnd = topEnd,
            bottomEnd = bottomEnd,
            bottomStart = bottomStart,
            cornerSmoothing = cornerSmoothing
        )
    }

    when {
        reducedTransparency -> {
            OrganicGlassSolid(
                shape = shape,
                spec = spec,
                modifier = modifier,
                content = content
            )
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
            OrganicGlassApi33(
                backdropState = backdropState,
                shape = shape,
                topStart = topStart,
                topEnd = topEnd,
                bottomEnd = bottomEnd,
                bottomStart = bottomStart,
                cornerSmoothing = cornerSmoothing,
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

@Composable
private fun OrganicGlassSolid(
    shape: ContinuousRoundedCornerShape,
    spec: AuroDsOrganicGlassSpec,
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .drawWithCache {
                val solidPlate = Color(0xFF141418)
                val rimAlpha = spec.ambientRim.coerceIn(0.08f, 0.35f)
                val rimWidthPx = spec.rimWidth.toPx().coerceAtLeast(0.5.dp.toPx())
                val outline = shape.createOutline(size, layoutDirection, this)
                val rimBrush = Brush.verticalGradient(
                    0.00f to Color.White.copy(alpha = rimAlpha * 1.25f),
                    0.45f to Color.White.copy(alpha = rimAlpha * 0.35f),
                    1.00f to Color.White.copy(alpha = rimAlpha * 0.45f)
                )
                onDrawBehind {
                    drawRect(solidPlate)
                    drawOutline(
                        outline = outline,
                        brush = rimBrush,
                        style = Stroke(width = rimWidthPx)
                    )
                }
            }
    ) {
        content()
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun OrganicGlassApi33(
    backdropState: AuroDsBackdropState,
    shape: ContinuousRoundedCornerShape,
    topStart: Dp,
    topEnd: Dp,
    bottomEnd: Dp,
    bottomStart: Dp,
    cornerSmoothing: Float,
    spec: AuroDsOrganicGlassSpec,
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val originHolder = remember { OriginHolder() }
    var measuredSize by remember { mutableStateOf(IntSize.Zero) }
    val shader = remember { RuntimeShader(AURO_CRYSTAL_GLASS_AGSL) }

    val blurPx = with(density) { spec.blur.toPx() }.coerceAtLeast(0.5f)
    val maxPadPx = with(density) { 80.dp.toPx().roundToInt() }
    val pad = (blurPx * 2.2f).roundToInt().coerceIn(2, maxPadPx)

    val effect = remember(
        measuredSize,
        spec,
        topStart,
        topEnd,
        bottomEnd,
        bottomStart,
        cornerSmoothing,
        layoutDirection,
        density
    ) {
        if (measuredSize == IntSize.Zero) {
            null
        } else {
            with(density) {
                val isRtl = layoutDirection == LayoutDirection.Rtl
                val w = measuredSize.width.toFloat()
                val h = measuredSize.height.toFloat()
                val tlRaw = (if (isRtl) topEnd else topStart).toPx()
                val trRaw = (if (isRtl) topStart else topEnd).toPx()
                val brRaw = (if (isRtl) bottomStart else bottomEnd).toPx()
                val blRaw = (if (isRtl) bottomEnd else bottomStart).toPx()
                val scale = minOf(
                    if (tlRaw + trRaw > w && tlRaw + trRaw > 0f) w / (tlRaw + trRaw) else 1f,
                    if (blRaw + brRaw > w && blRaw + brRaw > 0f) w / (blRaw + brRaw) else 1f,
                    if (tlRaw + blRaw > h && tlRaw + blRaw > 0f) h / (tlRaw + blRaw) else 1f,
                    if (trRaw + brRaw > h && trRaw + brRaw > 0f) h / (trRaw + brRaw) else 1f
                ).coerceIn(0f, 1f)
                val expVal = 2.0f + cornerSmoothing.coerceIn(0f, 1f) * 2.0f

                shader.setFloatUniform("uSize", w, h)
                shader.setFloatUniform("uPad", pad.toFloat())
                shader.setFloatUniform(
                    "uRadii",
                    (tlRaw * scale).coerceAtLeast(0f),
                    (trRaw * scale).coerceAtLeast(0f),
                    (brRaw * scale).coerceAtLeast(0f),
                    (blRaw * scale).coerceAtLeast(0f)
                )
                shader.setFloatUniform("uExp", expVal)
                shader.setFloatUniform("uBand", spec.band.toPx())
                shader.setFloatUniform("uBend", spec.bend.toPx())
                shader.setFloatUniform("uCaustic", spec.causticStrength)
                shader.setFloatUniform("uAmbientRim", spec.ambientRim)
                shader.setFloatUniform("uRimWidth", spec.rimWidth.toPx())
                shader.setFloatUniform("uSmokeAlpha", spec.smokeAlpha)
                shader.setFloatUniform("uGlassLift", spec.glassLift)
                shader.setFloatUniform("uSaturation", spec.saturation)
                shader.setFloatUniform("uAdaptiveDarken", spec.adaptiveDarken)
                shader.setFloatUniform("uAdaptiveStart", spec.adaptiveStartLuma.coerceIn(0.15f, 0.90f))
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

        // Subtle obsidian volume + whisper top catch + razor-thin hairline matching API 33+
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val smokeColor = Color.Black.copy(alpha = spec.smokeAlpha.coerceIn(0f, 0.6f))
                    val liftColor = Color.White.copy(alpha = spec.glassLift.coerceIn(0f, 0.16f))
                    val baseMax = (1f - spec.smokeAlpha + spec.glassLift).coerceAtMost(1f)
                    val centerCap = (baseMax * (1f - spec.adaptiveDarken)).coerceIn(0.28f, 1f)
                    val edgeCap = (baseMax * (1f - spec.adaptiveDarken * 0.52f)).coerceIn(0.35f, 1f)
                    val capBrush = Brush.verticalGradient(
                        0.00f to Color(edgeCap, edgeCap, edgeCap, 1f),
                        0.24f to Color(centerCap, centerCap, centerCap, 1f),
                        0.76f to Color(centerCap, centerCap, centerCap, 1f),
                        1.00f to Color(edgeCap, edgeCap, edgeCap, 1f)
                    )
                    val topSheen = Brush.verticalGradient(
                        0.00f to Color.White.copy(alpha = 0.055f),
                        0.26f to Color.White.copy(alpha = 0.01f),
                        1.00f to Color.Transparent
                    )
                    val rimAlpha = spec.ambientRim.coerceIn(0f, 0.35f)
                    val rimWidthPx = spec.rimWidth.toPx().coerceAtLeast(0.5.dp.toPx())
                    val outline = shape.createOutline(size, layoutDirection, this)
                    val rimBrush = Brush.verticalGradient(
                        0.00f to Color.White.copy(alpha = rimAlpha),
                        0.45f to Color.White.copy(alpha = rimAlpha * 0.25f),
                        1.00f to Color.White.copy(alpha = rimAlpha * 0.35f)
                    )

                    onDrawBehind {
                        drawRect(smokeColor)
                        drawRect(liftColor)
                        if (spec.adaptiveDarken > 0.01f) {
                            drawRect(brush = capBrush, blendMode = BlendMode.Darken)
                        }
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
                val plate = Color(0xDE101013)
                val sheen = Brush.verticalGradient(
                    0.00f to Color.White.copy(alpha = 0.06f),
                    0.32f to Color.Transparent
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
