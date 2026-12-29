package com.lucas.auro.designsystem.player

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lucas.auro.designsystem.theme.AuroDsAlbumAccent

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
    scrimAlpha: () -> Float = { 1f },
    artwork: @Composable () -> Unit
) {
    val deepBase = albumAccent.deepBackdrop
    val upperTint = lerp(albumAccent.dominant, deepBase, 0.42f)
    val floorTint = lerp(deepBase, Color.Black, 0.24f)
    val midGlow = lerp(albumAccent.dominant, deepBase, 0.22f)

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
                            midGlow.copy(alpha = 0.34f),
                            albumAccent.dominant.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.50f, size.height * 0.62f),
                        radius = size.maxDimension * 0.62f
                    )
                    onDrawBehind {
                        drawRect(baseVertical)
                        drawRect(radialGlow)
                    }
                }
        )

        // 1b. Subtle drifted ambient artwork blur behind the lower scrim (API 31+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AmbientBlurredUnderlay(
                deepBase = deepBase,
                animate = animateBackdrop,
                artwork = artwork
            )
        }

        // 2. Full-bleed edge-to-edge hero artwork with organic Progressive Blur melt
        if (showHeroArtwork) {
            AuroDsPlayerHeroMelt(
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
                albumAccent = albumAccent,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = scrimAlpha() }
            )
        }
    }
}

/**
 * Reusable 4-band Progressive Blur artwork melt used both inside [AuroDsPlayerBackdrop]
 * and during the shared-element Mini Player -> Player transition.
 */
@Composable
fun AuroDsPlayerHeroMelt(
    modifier: Modifier = Modifier,
    artwork: @Composable () -> Unit
) {
    Box(modifier = modifier.clipToBounds()) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Band 0: Crisp artwork dissolving smoothly across 0.48..0.72 of hero
            MaskedBlurBand(
                blurRadius = 0.dp,
                maskStops = CRISP_HERO_MASK,
                artwork = artwork
            )
            // Band 1: Subtle top edge feather under status bar & chevron
            MaskedBlurBand(
                blurRadius = 10.dp,
                maskStops = TOP_FEATHER_MASK,
                artwork = artwork
            )
            // Band 2: Soft-medium progressive blur bridging crisp waves through melt zone
            MaskedBlurBand(
                blurRadius = 12.dp,
                maskStops = MID_PROGRESSIVE_MASK,
                artwork = artwork
            )
            // Band 3: Heavy silky bottom progressive blur dissolving into the canvas
            MaskedBlurBand(
                blurRadius = 28.dp,
                maskStops = HEAVY_PROGRESSIVE_MASK,
                artwork = artwork
            )
        } else {
            // API 26–30 graceful fallback: smooth cubic bottom fade
            MaskedBlurBand(
                blurRadius = 0.dp,
                maskStops = LEGACY_FALLBACK_MASK,
                artwork = artwork
            )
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
                0.56f to deepBase.copy(alpha = 0.14f),
                0.68f to deepBase.copy(alpha = 0.42f),
                0.82f to deepBase.copy(alpha = 0.68f),
                1.00f to floorTint.copy(alpha = 0.86f)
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
    animate: Boolean,
    artwork: @Composable () -> Unit
) {
    val driftProgress: Float
    val scaleProgress: Float

    if (animate) {
        val transition = rememberInfiniteTransition(label = "auro_backdrop_drift")
        val drift by transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "drift"
        )
        val breathe by transition.animateFloat(
            initialValue = 1.52f,
            targetValue = 1.66f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 19000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breathe"
        )
        driftProgress = drift
        scaleProgress = breathe
    } else {
        driftProgress = 0f
        scaleProgress = 1.55f
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Artwork scaled, blurred, and drifted strictly inside graphicsLayer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scaleProgress
                    scaleY = scaleProgress
                    translationX = driftProgress * 28.dp.toPx()
                    translationY = size.height * 0.14f + driftProgress * 14.dp.toPx()
                    alpha = 0.30f
                }
                .blur(48.dp, BlurredEdgeTreatment.Unbounded)
        ) {
            artwork()
        }

        // Color-unifying calm veil over ambient drift
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val unifyingScrim = Brush.verticalGradient(
                        0.00f to deepBase.copy(alpha = 0.56f),
                        0.55f to deepBase.copy(alpha = 0.62f),
                        0.82f to deepBase.copy(alpha = 0.76f),
                        1.00f to deepBase.copy(alpha = 0.84f)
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

private val CRISP_HERO_MASK: Array<Pair<Float, Color>> = arrayOf(
    0.00f to Color.White,
    0.58f to Color.White,
    0.64f to Color.White.copy(alpha = 0.80f),
    0.70f to Color.White.copy(alpha = 0.44f),
    0.76f to Color.White.copy(alpha = 0.14f),
    0.81f to Color.Transparent,
    1.00f to Color.Transparent
)

private val TOP_FEATHER_MASK: Array<Pair<Float, Color>> = arrayOf(
    0.00f to Color.White.copy(alpha = 0.85f),
    0.06f to Color.White.copy(alpha = 0.45f),
    0.14f to Color.Transparent,
    1.00f to Color.Transparent
)

private val MID_PROGRESSIVE_MASK: Array<Pair<Float, Color>> = arrayOf(
    0.00f to Color.Transparent,
    0.54f to Color.Transparent,
    0.64f to Color.White.copy(alpha = 0.78f),
    0.74f to Color.White.copy(alpha = 0.92f),
    0.83f to Color.White.copy(alpha = 0.40f),
    0.90f to Color.Transparent,
    1.00f to Color.Transparent
)

private val HEAVY_PROGRESSIVE_MASK: Array<Pair<Float, Color>> = arrayOf(
    0.00f to Color.Transparent,
    0.63f to Color.Transparent,
    0.74f to Color.White.copy(alpha = 0.86f),
    0.84f to Color.White.copy(alpha = 0.58f),
    0.92f to Color.White.copy(alpha = 0.16f),
    0.97f to Color.Transparent,
    1.00f to Color.Transparent
)

private val LEGACY_FALLBACK_MASK: Array<Pair<Float, Color>> = arrayOf(
    0.00f to Color.White,
    0.50f to Color.White,
    0.64f to Color.White.copy(alpha = 0.72f),
    0.78f to Color.White.copy(alpha = 0.34f),
    0.90f to Color.White.copy(alpha = 0.10f),
    1.00f to Color.Transparent
)
