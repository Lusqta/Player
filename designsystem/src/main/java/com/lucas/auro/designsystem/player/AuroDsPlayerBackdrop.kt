package com.lucas.auro.designsystem.player

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import com.lucas.auro.designsystem.components.rememberAnimatedAlbumAccent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.lucas.auro.designsystem.theme.AuroDsAlbumAccent
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Shared animated ambient drift tick (`-1f..1f`) so sibling [AuroDsBackdropState] consumers
 * invalidate in Lockstep inside the Draw phase without recomposing the Player or Lyrics trees.
 */
@Composable
fun rememberAuroAmbientDriftState(animate: Boolean): State<Float> {
    return if (animate) {
        val transition = rememberInfiniteTransition(label = "auro_backdrop_drift")
        transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "drift"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
}

/**
 * Full-bleed atmospheric Player backdrop with an organic 4-band Progressive Blur
 * artwork melt dissolving smoothly into a deep album-derived canvas.
 *
 * Designed for 120Hz fluidity:
 * - Animated drift reads live strictly inside [graphicsLayer] (Draw phase only).
 * - Multi-stop gradients and radial glow are cached with [drawWithCache].
 */
@Composable
fun AuroDsPlayerBackdrop(
    albumAccent: AuroDsAlbumAccent,
    modifier: Modifier = Modifier,
    animateBackdrop: Boolean = true,
    showHeroArtwork: Boolean = true,
    reducedTransparency: Boolean = false,
    isPlaying: Boolean = true,
    ambientDriftState: State<Float>? = null,
    scrimAlpha: () -> Float = { 1f },
    artwork: @Composable () -> Unit
) {
    val reduceMotion = rememberSystemReduceMotion()
    val animatedAccent = rememberAnimatedAlbumAccent(albumAccent)
    val playingGlowState = animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.32f,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 420),
        label = "backdrop_play_glow"
    )
    val resolvedDrift = ambientDriftState ?: rememberAuroAmbientDriftState(animateBackdrop && isPlaying && !reduceMotion)
    val deepBase = animatedAccent.deepBackdrop
    val upperTint = lerp(animatedAccent.dominant, deepBase, 0.42f)
    val floorTint = lerp(deepBase, Color.Black, 0.24f)
    val midGlow = lerp(animatedAccent.dominant, deepBase, 0.22f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(deepBase)
            .clipToBounds()
    ) {
        // 1. Deep atmospheric base canvas covering 100% of the screen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val baseVertical = Brush.verticalGradient(
                        0.00f to upperTint,
                        0.45f to deepBase,
                        0.78f to deepBase,
                        1.00f to floorTint
                    )
                    val radialGlow = Brush.radialGradient(
                        colors = listOf(
                            midGlow.copy(alpha = 0.40f),
                            animatedAccent.dominant.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.50f, size.height * 0.62f),
                        radius = size.maxDimension * 0.62f
                    )
                    val lowerDeckGlow = Brush.radialGradient(
                        colors = listOf(
                            animatedAccent.vibrant.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.50f, size.height * 0.84f),
                        radius = size.maxDimension * 0.46f
                    )
                    onDrawBehind {
                        drawRect(baseVertical)
                        if (!reducedTransparency) {
                            val glowFactor = playingGlowState.value
                            drawRect(radialGlow, alpha = glowFactor)
                            drawRect(lowerDeckGlow, alpha = glowFactor)
                        }
                    }
                }
        )

        // 1b. Drifted ambient artwork blur behind the lower scrim (API 31+, skipped under reducedTransparency)
        if (!reducedTransparency && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AmbientBlurredUnderlay(
                deepBase = deepBase,
                driftState = resolvedDrift,
                playingGlowState = playingGlowState,
                animate = animateBackdrop && isPlaying && !reduceMotion,
                artwork = artwork
            )
        }

        // 2. Full-bleed edge-to-edge hero artwork with organic Progressive Blur melt
        if (showHeroArtwork) {
            AuroDsPlayerHeroMelt(
                reducedTransparency = reducedTransparency,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.78f),
                artwork = artwork
            )
        }

        // 3. Full-screen atmospheric scrim veils (drawn across 100% height — zero seam)
        if (showHeroArtwork) {
            AuroDsPlayerAtmosphericScrim(
                albumAccent = animatedAccent,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = scrimAlpha() }
            )
        }
    }
}

/**
 * Full-width 1:1 uncropped album artwork melt used both inside [AuroDsPlayerBackdrop]
 * and during the shared-element Mini Player -> Player transition.
 *
 * Preserves 100% of the square cover's width (zero left/right cropping) and extends
 * vertically mirrored blurred bleeds behind the status bar and down through the
 * progressive blur melt zone with a single dithered master fade.
 */
@Composable
fun AuroDsPlayerHeroMelt(
    modifier: Modifier = Modifier,
    reducedTransparency: Boolean = false,
    topBleedPx: Float = -1f,
    artwork: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val maxBleedPxCap = with(density) { 48.dp.toPx() }
    val statusTopPx = WindowInsets.statusBars.getTop(density).toFloat().coerceIn(0f, maxBleedPxCap)

    BoxWithConstraints(modifier = modifier.clipToBounds()) {
        val heroWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val heroHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val squareSizePx = minOf(heroWidthPx, heroHeightPx)
        val maxTopBleedPx = ((heroHeightPx - squareSizePx).coerceAtLeast(0f) * 0.25f)
            .coerceAtMost(maxBleedPxCap)
        val resolvedTopBleedPx = (if (topBleedPx >= 0f) topBleedPx else statusTopPx)
            .coerceIn(0f, maxTopBleedPx)
        val topFrac = (resolvedTopBleedPx / heroHeightPx).coerceIn(0f, 0.25f)
        val bottomFrac = ((resolvedTopBleedPx + squareSizePx) / heroHeightPx)
            .coerceIn((topFrac + 0.15f).coerceAtMost(1f), 1f)

        if (!reducedTransparency && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val masterFadeStart = (bottomFrac + 0.01f).coerceAtMost(0.84f)
            val masterStops = remember(masterFadeStart) {
                buildMonotonicStops(
                    0.00f to Color.White,
                    masterFadeStart to Color.White,
                    lerpStop(masterFadeStart, 0.98f, 0.28f) to Color.White.copy(alpha = 0.78f),
                    lerpStop(masterFadeStart, 0.98f, 0.56f) to Color.White.copy(alpha = 0.42f),
                    lerpStop(masterFadeStart, 0.98f, 0.80f) to Color.White.copy(alpha = 0.14f),
                    0.98f to Color.Transparent,
                    1.00f to Color.Transparent
                )
            }
            val midMaskStops = remember(topFrac, bottomFrac) {
                val midHold = (bottomFrac - 0.02f).coerceAtLeast(topFrac)
                buildMonotonicStops(
                    0.00f to Color.White,
                    midHold to Color.White,
                    (bottomFrac + 0.07f).coerceAtMost(0.90f) to Color.White.copy(alpha = 0.45f),
                    (bottomFrac + 0.15f).coerceAtMost(0.96f) to Color.Transparent,
                    1.00f to Color.Transparent
                )
            }
            val crispMaskStops = remember(topFrac, bottomFrac) {
                val crispEnd = (bottomFrac - 0.005f).coerceAtLeast(topFrac)
                val crispHold = (crispEnd - 0.125f).coerceAtLeast(
                    (topFrac + 0.10f).coerceAtMost(crispEnd)
                )
                val list = mutableListOf<Pair<Float, Color>>()
                if (topFrac > 0.005f) {
                    list.add(0.00f to Color.Transparent)
                    list.add(topFrac to Color.Transparent)
                    list.add((topFrac + 0.012f).coerceAtMost(crispHold) to Color.White.copy(alpha = 0.55f))
                    list.add((topFrac + 0.026f).coerceAtMost(crispHold) to Color.White)
                } else {
                    list.add(0.00f to Color.White)
                }
                list.add(crispHold to Color.White)
                list.add(lerpStop(crispHold, crispEnd, 0.36f) to Color.White.copy(alpha = 0.72f))
                list.add(lerpStop(crispHold, crispEnd, 0.66f) to Color.White.copy(alpha = 0.30f))
                list.add(lerpStop(crispHold, crispEnd, 0.88f) to Color.White.copy(alpha = 0.07f))
                list.add(crispEnd to Color.Transparent)
                list.add(1.00f to Color.Transparent)
                buildMonotonicStops(*list.toTypedArray())
            }
            val topFeatherStops = remember {
                buildMonotonicStops(
                    0.00f to Color.White.copy(alpha = 0.78f),
                    0.05f to Color.White.copy(alpha = 0.38f),
                    0.11f to Color.Transparent,
                    1.00f to Color.Transparent
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithCache {
                        val shaderBrush = Brush.verticalGradient(colorStops = masterStops) as ShaderBrush
                        val maskPaint = Paint().apply {
                            blendMode = BlendMode.DstIn
                            asFrameworkPaint().isDither = true
                        }
                        shaderBrush.applyTo(size, maskPaint, 1f)
                        val bounds = Rect(Offset.Zero, size)
                        onDrawWithContent {
                            drawContent()
                            drawIntoCanvas { canvas ->
                                canvas.drawRect(bounds, maskPaint)
                            }
                        }
                    }
            ) {
                // 1. Base Heavy Blur (42.dp, unmasked) turning mirrored skirts into pure velvety mist
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(42.dp, BlurredEdgeTreatment.Unbounded)
                ) {
                    FullBleedSquareArtworkCanvas(
                        squareSizePx = squareSizePx,
                        topBleedPx = resolvedTopBleedPx,
                        heroHeightPx = heroHeightPx,
                        drawMirrors = true,
                        artwork = artwork
                    )
                }
                // 2. Mid Blur (22.dp, masked DstIn) bridging crisp square into heavy mist
                MaskedBlurBand(
                    blurRadius = 22.dp,
                    maskStops = midMaskStops,
                    artwork = {
                        FullBleedSquareArtworkCanvas(
                            squareSizePx = squareSizePx,
                            topBleedPx = resolvedTopBleedPx,
                            heroHeightPx = heroHeightPx,
                            drawMirrors = true,
                            artwork = artwork
                        )
                    }
                )
                // 3. Crisp 1:1 square artwork (never shows unblurred mirrors)
                MaskedBlurBand(
                    blurRadius = 0.dp,
                    maskStops = crispMaskStops,
                    artwork = {
                        FullBleedSquareArtworkCanvas(
                            squareSizePx = squareSizePx,
                            topBleedPx = resolvedTopBleedPx,
                            heroHeightPx = heroHeightPx,
                            drawMirrors = false,
                            artwork = artwork
                        )
                    }
                )
                // 4. Subtle top edge feather only when artwork sits flush at the very top
                if (topFrac <= 0.005f) {
                    MaskedBlurBand(
                        blurRadius = 10.dp,
                        maskStops = topFeatherStops,
                        artwork = {
                            FullBleedSquareArtworkCanvas(
                                squareSizePx = squareSizePx,
                                topBleedPx = resolvedTopBleedPx,
                                heroHeightPx = heroHeightPx,
                                drawMirrors = false,
                                artwork = artwork
                            )
                        }
                    )
                }
            }
        } else {
            // API 26–30 & reducedTransparency fallback: uncropped 1:1 square with smooth cubic fade
            val fallbackStart = (bottomFrac - 0.16f).coerceAtLeast(
                (topFrac + 0.08f).coerceAtMost(bottomFrac)
            )
            val fallbackStops = remember(fallbackStart, bottomFrac) {
                buildMonotonicStops(
                    0.00f to Color.White,
                    fallbackStart to Color.White,
                    lerpStop(fallbackStart, bottomFrac, 0.38f) to Color.White.copy(alpha = 0.72f),
                    lerpStop(fallbackStart, bottomFrac, 0.68f) to Color.White.copy(alpha = 0.34f),
                    lerpStop(fallbackStart, bottomFrac, 0.90f) to Color.White.copy(alpha = 0.10f),
                    bottomFrac to Color.Transparent,
                    1.00f to Color.Transparent
                )
            }
            MaskedBlurBand(
                blurRadius = 0.dp,
                maskStops = fallbackStops,
                artwork = {
                    FullBleedSquareArtworkCanvas(
                        squareSizePx = squareSizePx,
                        topBleedPx = resolvedTopBleedPx,
                        heroHeightPx = heroHeightPx,
                        drawMirrors = false,
                        artwork = artwork
                    )
                }
            )
        }
    }
}

@Composable
private fun FullBleedSquareArtworkCanvas(
    squareSizePx: Float,
    topBleedPx: Float,
    heroHeightPx: Float,
    drawMirrors: Boolean,
    artwork: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val squareLayer = rememberGraphicsLayer()
    val squareSizeDp = with(density) { squareSizePx.toDp() }
    val hasBottomSpace = heroHeightPx - (topBleedPx + squareSizePx) > 0.5f

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .width(squareSizeDp)
                .height(squareSizeDp)
                .offset { IntOffset(0, topBleedPx.roundToInt()) }
                .drawWithContent {
                    val w = size.width.roundToInt().coerceAtLeast(1)
                    val h = size.height.roundToInt().coerceAtLeast(1)
                    squareLayer.record(IntSize(w, h)) {
                        this@drawWithContent.drawContent()
                    }
                    if (drawMirrors && topBleedPx > 0.5f) {
                        withTransform({
                            scale(1f, -1f, pivot = Offset(0f, 0f))
                        }) {
                            drawLayer(squareLayer)
                        }
                    }
                    drawLayer(squareLayer)
                    if (drawMirrors && hasBottomSpace) {
                        withTransform({
                            scale(1f, -1f, pivot = Offset(0f, size.height))
                        }) {
                            drawLayer(squareLayer)
                        }
                    }
                }
        ) {
            artwork()
        }
    }
}

private fun lerpStop(start: Float, end: Float, fraction: Float): Float =
    start + (end - start) * fraction

private fun buildMonotonicStops(vararg stops: Pair<Float, Color>): Array<Pair<Float, Color>> {
    var prev = 0f
    return Array(stops.size) { i ->
        val (raw, color) = stops[i]
        val clamped = raw.coerceIn(prev, 1f)
        prev = clamped
        clamped to color
    }
}

/**
 * Portrait-tuned 4-band Progressive Blur melt for contextual Artist heroes.
 * Separates optical blur progression (`0.dp -> 10.dp -> 22.dp -> 38.dp` over an unmasked
 * heavy-blur base) from one smooth master alpha dissolve (`ARTIST_MASTER_FADE_MASK`) so the
 * portrait stays compactly crisp through the upper shoulders while dissolving seamlessly with
 * zero double-alpha cliffs or cutoff bands.
 */
@Composable
fun AuroDsArtistHeroMelt(
    modifier: Modifier = Modifier,
    reducedTransparency: Boolean = false,
    artwork: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clipToBounds()
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithCache {
                val shader = BitmapShader(
                    ARTIST_DITHERED_FADE_BITMAP,
                    Shader.TileMode.REPEAT,
                    Shader.TileMode.CLAMP
                ).apply {
                    val matrix = Matrix().apply {
                        setScale(1f, size.height / ARTIST_DITHERED_FADE_BITMAP.height.toFloat())
                    }
                    setLocalMatrix(matrix)
                }
                val maskPaint = Paint().apply {
                    blendMode = BlendMode.DstIn
                    asFrameworkPaint().apply {
                        this.shader = shader
                        isFilterBitmap = false
                        isDither = false
                    }
                }
                val bounds = Rect(Offset.Zero, size)
                onDrawWithContent {
                    drawContent()
                    drawIntoCanvas { canvas ->
                        canvas.drawRect(bounds, maskPaint)
                    }
                }
            }
    ) {
        if (!reducedTransparency && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Base layer: full-coverage 38.dp heavy blur ensuring creamy continuity underneath
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .blur(38.dp, BlurredEdgeTreatment.Unbounded)
            ) {
                artwork()
            }
            // Band 3: Medium blur bridging soft transition into heavy base
            MaskedBlurBand(
                blurRadius = 22.dp,
                maskStops = ARTIST_MID_BLUR_MASK,
                artwork = artwork
            )
            // Band 2: Soft blur easing shoulders into atmospheric mist
            MaskedBlurBand(
                blurRadius = 10.dp,
                maskStops = ARTIST_SOFT_BLUR_MASK,
                artwork = artwork
            )
            // Band 1: Crisp upper portrait through face, neck, collar, and top shoulders
            MaskedBlurBand(
                blurRadius = 0.dp,
                maskStops = ARTIST_CRISP_MASK,
                artwork = artwork
            )
            // Band 0: Subtle top edge feather behind floating bar buttons
            MaskedBlurBand(
                blurRadius = 8.dp,
                maskStops = ARTIST_TOP_FEATHER_MASK,
                artwork = artwork
            )
        } else {
            // API 26–30 & reducedTransparency fallback: inherits smooth master alpha dissolve
            artwork()
        }
    }
}

/**
 * Full-screen atmospheric scrim veils matching the Player backdrop.
 */
@Composable
fun AuroDsPlayerAtmosphericScrim(
    albumAccent: AuroDsAlbumAccent,
    modifier: Modifier = Modifier
) {
    val deepBase = albumAccent.deepBackdrop
    val floorTint = lerp(deepBase, Color.Black, 0.24f)

    Box(
        modifier = modifier.drawWithCache {
            val topVeil = Brush.verticalGradient(
                0.00f to deepBase.copy(alpha = 0.48f),
                0.08f to deepBase.copy(alpha = 0.20f),
                0.20f to Color.Transparent
            )
            val bottomAtmosphere = Brush.verticalGradient(
                0.00f to Color.Transparent,
                0.44f to Color.Transparent,
                0.56f to deepBase.copy(alpha = 0.10f),
                0.68f to deepBase.copy(alpha = 0.28f),
                0.82f to deepBase.copy(alpha = 0.44f),
                1.00f to floorTint.copy(alpha = 0.56f)
            )
            onDrawBehind {
                drawRect(topVeil)
                drawRect(bottomAtmosphere)
            }
        }
    )
}

@Composable
private fun AmbientBlurredUnderlay(
    deepBase: Color,
    driftState: State<Float>,
    playingGlowState: State<Float>,
    animate: Boolean,
    artwork: @Composable () -> Unit
) {
    val scaleState: State<Float> = if (animate) {
        val transition = rememberInfiniteTransition(label = "auro_backdrop_breathe")
        transition.animateFloat(
            initialValue = 1.52f,
            targetValue = 1.66f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 19000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breathe"
        )
    } else {
        remember { mutableFloatStateOf(1.55f) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Artwork scaled, blurred, and drifted strictly inside graphicsLayer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val driftProgress = driftState.value
                    val scaleProgress = scaleState.value
                    val glowFactor = playingGlowState.value
                    scaleX = scaleProgress
                    scaleY = scaleProgress
                    translationX = driftProgress * 28.dp.toPx()
                    translationY = size.height * 0.14f + driftProgress * 14.dp.toPx()
                    alpha = 0.56f * (0.45f + 0.55f * glowFactor)
                }
                .blur(36.dp, BlurredEdgeTreatment.Unbounded)
        ) {
            artwork()
        }

        // Color-unifying calm veil over ambient drift
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val unifyingScrim = Brush.verticalGradient(
                        0.00f to deepBase.copy(alpha = 0.42f),
                        0.55f to deepBase.copy(alpha = 0.46f),
                        0.82f to deepBase.copy(alpha = 0.54f),
                        1.00f to deepBase.copy(alpha = 0.62f)
                    )
                    onDrawBehind { drawRect(unifyingScrim) }
                }
        )
    }
}

@Composable
private fun MaskedBlurBand(
    blurRadius: Dp,
    maskStops: Array<Pair<Float, Color>>,
    artwork: @Composable () -> Unit
) {
    // Modifier order matters: offscreen compositing + DstIn mask wraps the blurred child
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithCache {
                val maskBrush = Brush.verticalGradient(colorStops = maskStops)
                onDrawWithContent {
                    drawContent()
                    drawRect(brush = maskBrush, blendMode = BlendMode.DstIn)
                }
            }
    ) {
        val blurModifier = if (blurRadius > 0.dp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(blurRadius, BlurredEdgeTreatment.Unbounded)
        } else {
            Modifier
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier)
        ) {
            artwork()
        }
    }
}

private val BAYER_8X8: Array<IntArray> = arrayOf(
    intArrayOf(0, 32, 8, 40, 2, 34, 10, 42),
    intArrayOf(48, 16, 56, 24, 50, 18, 58, 26),
    intArrayOf(12, 44, 4, 36, 14, 46, 6, 38),
    intArrayOf(60, 28, 52, 20, 62, 30, 54, 22),
    intArrayOf(3, 35, 11, 43, 1, 33, 9, 41),
    intArrayOf(51, 19, 59, 27, 49, 17, 57, 25),
    intArrayOf(15, 47, 7, 39, 13, 45, 5, 37),
    intArrayOf(63, 31, 55, 23, 61, 29, 53, 21)
)

private val ARTIST_DITHERED_FADE_BITMAP: Bitmap by lazy {
    createArtistDitheredFadeBitmap()
}

private fun createArtistDitheredFadeBitmap(): Bitmap {
    val width = 8
    val height = 512
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
        val t = y / (height - 1).toFloat()
        val a = when {
            t <= 0.50f -> 1f
            t >= 0.98f -> 0f
            else -> {
                val u = (t - 0.50f) / 0.48f
                val s = u * u * (3f - 2f * u)
                (1f - s).pow(1.65f)
            }
        }
        val bayerRow = BAYER_8X8[y and 7]
        val rowOffset = y * width
        for (x in 0 until width) {
            val threshold = (bayerRow[x and 7] + 0.5f) / 64f
            val alphaByte = if (a <= 0f) {
                0
            } else {
                floor(a * 255f + threshold).toInt().coerceIn(0, 255)
            }
            pixels[rowOffset + x] = (alphaByte shl 24) or 0x00FFFFFF
        }
    }
    return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
        setPixels(pixels, 0, width, 0, 0, width, height)
    }
}

private val ARTIST_CRISP_MASK: Array<Pair<Float, Color>> = arrayOf(
    0.00f to Color.White,
    0.50f to Color.White,
    0.57f to Color.White.copy(alpha = 0.56f),
    0.63f to Color.White.copy(alpha = 0.16f),
    0.68f to Color.Transparent,
    1.00f to Color.Transparent
)

private val ARTIST_TOP_FEATHER_MASK: Array<Pair<Float, Color>> = arrayOf(
    0.00f to Color.White.copy(alpha = 0.65f),
    0.07f to Color.White.copy(alpha = 0.28f),
    0.13f to Color.Transparent,
    1.00f to Color.Transparent
)

private val ARTIST_SOFT_BLUR_MASK: Array<Pair<Float, Color>> = arrayOf(
    0.00f to Color.White,
    0.56f to Color.White,
    0.66f to Color.White.copy(alpha = 0.42f),
    0.75f to Color.Transparent,
    1.00f to Color.Transparent
)

private val ARTIST_MID_BLUR_MASK: Array<Pair<Float, Color>> = arrayOf(
    0.00f to Color.White,
    0.62f to Color.White,
    0.74f to Color.White.copy(alpha = 0.45f),
    0.84f to Color.Transparent,
    1.00f to Color.Transparent
)
