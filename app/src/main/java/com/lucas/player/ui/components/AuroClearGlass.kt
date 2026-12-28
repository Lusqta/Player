package com.lucas.player.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

data class ClearGlassSpec(
    val blur: Dp,
    val band: Dp,   // largura da zona que refrata
    val bend: Dp,   // quanto o fundo entorta na borda
    val tint: Color,
    val rim: Float  // força da borda
) {
    companion object {
        val Shell = ClearGlassSpec(11.dp, 16.dp, 18.dp, Color.White.copy(alpha = 0.07f), 0.26f)
        val Core = ClearGlassSpec(2.5.dp, 14.dp, 20.dp, Color(0.45f, 0.45f, 0.46f, 0.28f), 0.36f)
    }
}

private const val CLEAR_GLASS_AGSL = """
uniform shader uContent;
uniform float2 uSize;
uniform float  uPad;
uniform float  uRadius;
uniform float  uBand;
uniform float  uBend;
uniform float4 uTint;
uniform float  uRim;
uniform float  uRimWidth;
uniform float  uPress;

float sdBox(float2 p, float2 h, float r) {
    float2 q = abs(p) - h + float2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, float2(0.0))) - r;
}

half4 main(float2 coord) {
    float2 h = uSize * 0.5;
    float2 p = coord - float2(uPad) - h;
    float d = sdBox(p, h, uRadius);
    if (d > 0.5) return half4(0.0);

    float2 n = float2(
        sdBox(p + float2(1.0, 0.0), h, uRadius) - sdBox(p - float2(1.0, 0.0), h, uRadius),
        sdBox(p + float2(0.0, 1.0), h, uRadius) - sdBox(p - float2(0.0, 1.0), h, uRadius));
    n /= max(length(n), 0.0001);

    // Lente: zero no miolo, forte só junto da borda
    float band = min(uBand, min(uSize.x, uSize.y) * 0.3);
    float t = clamp(1.0 + d / band, 0.0, 1.0);
    float2 off = n * ((1.0 - sqrt(max(1.0 - t * t, 0.0))) * uBend * (band / uBand));

    // Dispersão cromática (franja azulada)
    float3 col = float3(
        uContent.eval(coord + off * 0.86).r,
        uContent.eval(coord + off).g,
        uContent.eval(coord + off * 1.14).b);

    float luma = dot(col, float3(0.2126, 0.7152, 0.0722));
    col = mix(float3(luma), col, 1.12);
    col *= 1.0 - 0.40 * smoothstep(0.62, 0.80, luma);   // capa clara: escurece p/ manter o branco legível
    col = mix(col, uTint.rgb, uTint.a);
    col = mix(col, float3(1.0), 0.08 * uPress);

    // Borda especular fina: luz de cima-esquerda, retorno embaixo-direita
    float facing = abs(dot(n, normalize(float2(-0.55, -0.83))));
    float ring = smoothstep(-uRimWidth - 0.5, -uRimWidth + 0.5, d);
    col = mix(col, float3(1.0), ring * uRim * (0.22 + 0.78 * facing * facing));
    col = mix(col, float3(1.0), (1.0 - smoothstep(0.0, band * 0.6, -d)) * facing * facing * 0.035);

    float a = clamp(0.5 - d, 0.0, 1.0);
    return half4(half3(clamp(col, float3(0.0), float3(1.0))) * half(a), half(a));
}
"""

@Composable
fun AuroClearGlass(
    backdropLayer: GraphicsLayer,
    backdropOrigin: Offset,
    isBackdropReady: () -> Boolean,
    cornerRadius: Dp,
    spec: ClearGlassSpec,
    modifier: Modifier = Modifier,
    press: Float = 0f
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ClearGlassLayer(backdropLayer, backdropOrigin, isBackdropReady, cornerRadius, spec, modifier, press)
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun ClearGlassLayer(
    backdropLayer: GraphicsLayer,
    backdropOrigin: Offset,
    isBackdropReady: () -> Boolean,
    cornerRadius: Dp,
    spec: ClearGlassSpec,
    modifier: Modifier,
    press: Float
) {
    val density = LocalDensity.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val shader = remember { RuntimeShader(CLEAR_GLASS_AGSL) }

    val blurPx = with(density) { spec.blur.toPx() }
    val bendPx = with(density) { spec.bend.toPx() }
    val pad = (bendPx * 1.2f + blurPx * 2f).roundToInt()

    val effect = remember(size, spec, cornerRadius, press, density) {
        if (size == IntSize.Zero) null else with(density) {
            shader.setFloatUniform("uSize", size.width.toFloat(), size.height.toFloat())
            shader.setFloatUniform("uPad", pad.toFloat())
            shader.setFloatUniform("uRadius", cornerRadius.toPx())
            shader.setFloatUniform("uBand", spec.band.toPx())
            shader.setFloatUniform("uBend", bendPx)
            shader.setFloatUniform("uTint", spec.tint.red, spec.tint.green, spec.tint.blue, spec.tint.alpha)
            shader.setFloatUniform("uRim", spec.rim)
            shader.setFloatUniform("uRimWidth", 0.75.dp.toPx())
            shader.setFloatUniform("uPress", press.coerceIn(0f, 1f))
            RenderEffect.createChainEffect(
                RenderEffect.createRuntimeShaderEffect(shader, "uContent"),
                RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
            ).asComposeRenderEffect()
        }
    }

    Box(
        modifier = modifier
            .onGloballyPositioned {
                origin = it.positionInRoot()
                size = it.size
            }
            .clip(RoundedCornerShape(cornerRadius))
    ) {
        if (effect != null) {
            Box(
                Modifier
                    .matchParentSize()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(
                            Constraints.fixed(constraints.maxWidth + pad * 2, constraints.maxHeight + pad * 2)
                        )
                        layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(-pad, -pad) }
                    }
                    .graphicsLayer { renderEffect = effect }
                    .drawBehind {
                        if (!isBackdropReady()) return@drawBehind
                        translate(
                            left = backdropOrigin.x - origin.x + pad,
                            top = backdropOrigin.y - origin.y + pad
                        ) { drawLayer(backdropLayer) }
                    }
            )
        }
    }
}
