package com.lucas.auro.designsystem.shape

import android.os.Build
import android.view.RoundedCorner
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Reads the physical bottom corner radius of the display (API 31+),
 * with a fallback tuned for curved-glass displays.
 */
@Composable
fun rememberAuroDeviceCornerRadius(fallback: Dp = 36.dp): Dp {
    val view = LocalView.current
    val density = LocalDensity.current

    fun readRadius(): Dp {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val insets = view.rootWindowInsets ?: return fallback
            val bl = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius ?: 0
            val br = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)?.radius ?: 0
            val maxPx = maxOf(bl, br)
            if (maxPx > 0) {
                return with(density) { maxPx.toDp() }
            }
        }
        return fallback
    }

    var radius by remember(view, density, fallback) { mutableStateOf(readRadius()) }

    DisposableEffect(view, density, fallback) {
        val listener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val updated = readRadius()
            if (updated != radius) radius = updated
        }
        view.addOnLayoutChangeListener(listener)
        onDispose { view.removeOnLayoutChangeListener(listener) }
    }
    return radius
}

/**
 * Concentric radius formula: inner = (outer - padding).coerceAtLeast(minRadius)
 */
fun concentricCornerRadius(outer: Dp, margin: Dp, minRadius: Dp = 8.dp): Dp =
    (outer - margin).coerceAtLeast(minRadius)

/**
 * Smooth superellipse (G2 squircle) rounded rectangle.
 * cornerSmoothing = 0f gives circular arcs (n = 2.0);
 * cornerSmoothing = 0.6f gives iOS-like continuous corners (n = 3.2).
 */
class ContinuousRoundedCornerShape(
    private val topStart: Dp,
    private val topEnd: Dp,
    private val bottomEnd: Dp,
    private val bottomStart: Dp,
    private val cornerSmoothing: Float = 0.6f
) : Shape {
    constructor(size: Dp, cornerSmoothing: Float = 0.6f) : this(
        topStart = size,
        topEnd = size,
        bottomEnd = size,
        bottomStart = size,
        cornerSmoothing = cornerSmoothing
    )

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val isRtl = layoutDirection == LayoutDirection.Rtl
        val tl = with(density) { (if (isRtl) topEnd else topStart).toPx() }
        val tr = with(density) { (if (isRtl) topStart else topEnd).toPx() }
        val br = with(density) { (if (isRtl) bottomStart else bottomEnd).toPx() }
        val bl = with(density) { (if (isRtl) bottomEnd else bottomStart).toPx() }

        val w = size.width
        val h = size.height
        val scale = minOf(
            if (tl + tr > w && tl + tr > 0f) w / (tl + tr) else 1f,
            if (bl + br > w && bl + br > 0f) w / (bl + br) else 1f,
            if (tl + bl > h && tl + bl > 0f) h / (tl + bl) else 1f,
            if (tr + br > h && tr + br > 0f) h / (tr + br) else 1f
        ).coerceIn(0f, 1f)
        val rTL = (tl * scale).coerceAtLeast(0f)
        val rTR = (tr * scale).coerceAtLeast(0f)
        val rBR = (br * scale).coerceAtLeast(0f)
        val rBL = (bl * scale).coerceAtLeast(0f)

        // Exponent n = 2 is circular; n = 3.2..4.0 gives smooth iOS squircle corners
        val exp = 2.0 / (2.0 + cornerSmoothing.coerceIn(0f, 1f) * 2.0)
        val steps = 16

        val path = Path()

        fun sampleQuarter(
            cx: Float,
            cy: Float,
            r: Float,
            sx: Float,
            sy: Float,
            startWithMove: Boolean,
            fromAngleZeroToHalfPi: Boolean
        ) {
            if (r <= 0.5f) {
                val px = cx + sx * r
                val py = cy + sy * r
                if (startWithMove) path.moveTo(px, py) else path.lineTo(px, py)
                return
            }
            for (i in 0..steps) {
                val frac = i.toDouble() / steps.toDouble()
                val t = if (fromAngleZeroToHalfPi) frac * (Math.PI / 2.0) else (1.0 - frac) * (Math.PI / 2.0)
                val x = cx + sx * r * cos(t).pow(exp).toFloat()
                val y = cy + sy * r * sin(t).pow(exp).toFloat()
                if (startWithMove && i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
        }

        // Top-right corner: top edge (t=π/2) -> right edge (t=0)
        sampleQuarter(w - rTR, rTR, rTR, +1f, -1f, startWithMove = true, fromAngleZeroToHalfPi = false)
        // Bottom-right corner: right edge (t=0) -> bottom edge (t=π/2)
        sampleQuarter(w - rBR, h - rBR, rBR, +1f, +1f, startWithMove = false, fromAngleZeroToHalfPi = true)
        // Bottom-left corner: bottom edge (t=π/2) -> left edge (t=0)
        sampleQuarter(rBL, h - rBL, rBL, -1f, +1f, startWithMove = false, fromAngleZeroToHalfPi = false)
        // Top-left corner: left edge (t=0) -> top edge (t=π/2)
        sampleQuarter(rTL, rTL, rTL, -1f, -1f, startWithMove = false, fromAngleZeroToHalfPi = true)

        path.close()
        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ContinuousRoundedCornerShape) return false
        return topStart == other.topStart &&
            topEnd == other.topEnd &&
            bottomEnd == other.bottomEnd &&
            bottomStart == other.bottomStart &&
            cornerSmoothing == other.cornerSmoothing
    }

    override fun hashCode(): Int {
        var result = topStart.hashCode()
        result = 31 * result + topEnd.hashCode()
        result = 31 * result + bottomEnd.hashCode()
        result = 31 * result + bottomStart.hashCode()
        result = 31 * result + cornerSmoothing.hashCode()
        return result
    }
}
