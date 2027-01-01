package com.lucas.auro.designsystem.player

import android.os.SystemClock
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.lucas.auro.designsystem.components.AuroDsBlurCrossfade
import com.lucas.auro.designsystem.components.rememberAnimatedAlbumAccent
import com.lucas.auro.designsystem.glass.AuroDsBackdropState
import com.lucas.auro.designsystem.glass.AuroDsGlassShadowSpec
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.glass.auroBackdropSource
import com.lucas.auro.designsystem.glass.rememberAuroBackdropState
import com.lucas.auro.designsystem.motion.auroProjectMomentum
import com.lucas.auro.designsystem.shape.ContinuousRoundedCornerShape
import com.lucas.auro.designsystem.shape.concentricCornerRadius
import com.lucas.auro.designsystem.shape.rememberAuroDeviceCornerRadius
import com.lucas.auro.designsystem.theme.AuroDsAlbumAccent
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

enum class AuroDsPlayerMotionPreset(val label: String, val subtitle: String) {
    FLUID_IOS("Fluida iOS", "Firme, sem quique"),
    ELASTIC_TACTILE("Elástica", "Micro-respiro suave"),
    SNAPPY_DIRECT("Rápida", "Seca e direta");

    fun tapAnimationSpec(reduceMotion: Boolean): AnimationSpec<Float> {
        if (reduceMotion) return tween(durationMillis = 150)
        return when (this) {
            FLUID_IOS -> spring(dampingRatio = 1.0f, stiffness = 360f)
            ELASTIC_TACTILE -> spring(dampingRatio = 0.96f, stiffness = 340f)
            SNAPPY_DIRECT -> spring(dampingRatio = 1.0f, stiffness = 620f)
        }
    }

    fun flickAnimationSpec(reduceMotion: Boolean): AnimationSpec<Float> {
        if (reduceMotion) return tween(durationMillis = 150)
        return when (this) {
            FLUID_IOS -> spring(dampingRatio = 0.82f, stiffness = 360f)
            ELASTIC_TACTILE -> spring(dampingRatio = 0.75f, stiffness = 320f)
            SNAPPY_DIRECT -> spring(dampingRatio = 0.90f, stiffness = 620f)
        }
    }

    fun animationSpec(reduceMotion: Boolean): AnimationSpec<Float> = tapAnimationSpec(reduceMotion)
}

@Stable
class AuroDsPlayerSheetState(initialProgress: Float = 0f) {
    val progressAnimatable = Animatable(initialProgress.coerceIn(0f, 1f))

    val progress: Float
        get() = progressAnimatable.value

    val isExpanded: Boolean by derivedStateOf { progressAnimatable.value > 0.5f }
    val isOverlayActive: Boolean by derivedStateOf { progressAnimatable.value > 0.002f }

    suspend fun expand(
        preset: AuroDsPlayerMotionPreset,
        reduceMotion: Boolean,
        initialVelocity: Float = 0f,
        fromGesture: Boolean = false
    ) {
        val spec = if (fromGesture) preset.flickAnimationSpec(reduceMotion) else preset.tapAnimationSpec(reduceMotion)
        progressAnimatable.animateTo(
            targetValue = 1f,
            animationSpec = spec,
            initialVelocity = initialVelocity
        )
    }

    suspend fun collapse(
        preset: AuroDsPlayerMotionPreset,
        reduceMotion: Boolean,
        initialVelocity: Float = 0f,
        fromGesture: Boolean = false
    ) {
        val spec = if (fromGesture) preset.flickAnimationSpec(reduceMotion) else preset.tapAnimationSpec(reduceMotion)
        progressAnimatable.animateTo(
            targetValue = 0f,
            animationSpec = spec,
            initialVelocity = initialVelocity
        )
    }

    suspend fun snapTo(value: Float) {
        progressAnimatable.snapTo(value.coerceIn(0f, 1f))
    }

    suspend fun settle(
        velocityY: Float,
        travelPx: Float,
        @Suppress("UNUSED_PARAMETER") startedExpanded: Boolean,
        preset: AuroDsPlayerMotionPreset,
        reduceMotion: Boolean,
        rested: Boolean = false
    ) {
        val safeTravel = travelPx.coerceAtLeast(1f)
        val effVy = if (rested) 0f else velocityY
        // Dragging UP gives negative velocityY -> positive expansion velocity
        val posVelocity = -effVy
        val projected = progress + auroProjectMomentum(posVelocity, decelerationRate = 0.998f) / safeTravel
        val shouldExpand = projected > 0.5f
        val progressVelocity = (posVelocity / safeTravel).coerceIn(-6f, 6f)
        val fromGesture = abs(posVelocity) > 120f
        if (shouldExpand) {
            expand(preset, reduceMotion, initialVelocity = progressVelocity, fromGesture = fromGesture)
        } else {
            collapse(preset, reduceMotion, initialVelocity = progressVelocity, fromGesture = fromGesture)
        }
    }
}

@Composable
fun rememberAuroPlayerSheetState(initialProgress: Float = 0f): AuroDsPlayerSheetState =
    remember { AuroDsPlayerSheetState(initialProgress) }

@Composable
fun rememberSystemReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Clips a full-screen static child to a moving rounded squircle window without triggering relayout.
 */
private class WindowClipShape(
    private val leftPx: Float,
    private val topPx: Float,
    private val widthPx: Float,
    private val heightPx: Float,
    private val radius: Dp,
    private val cornerSmoothing: Float = 0.6f
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val inner = ContinuousRoundedCornerShape(size = radius, cornerSmoothing = cornerSmoothing)
            .createOutline(
                Size(widthPx.coerceAtLeast(1f), heightPx.coerceAtLeast(1f)),
                layoutDirection,
                density
            )
        val path = when (inner) {
            is Outline.Generic -> inner.path
            is Outline.Rounded -> Path().apply { addRoundRect(inner.roundRect) }
            is Outline.Rectangle -> Path().apply { addRect(inner.rect) }
        }
        path.translate(Offset(leftPx, topPx))
        return Outline.Generic(path)
    }
}

/**
 * Continuous gesture-driven host coordinating:
 * 1. Scrolling content layer (`content`)
 * 2. Floating crystal Mini Player flush against the edge-to-edge Bottom Bar (`0.dp` gap)
 * 3. Shared-element expanding Player sheet with exact 1:1 square-preserving cover morph
 *    and live `playerBackdropState` feeding the 5 organic crystal glass deck tiles.
 */
@Composable
fun AuroDsPlayerTransitionHost(
    sheetState: AuroDsPlayerSheetState,
    motionPreset: AuroDsPlayerMotionPreset,
    title: String,
    artist: String,
    playbackProgress: Float,
    elapsedLabel: String,
    durationLabel: String,
    isPlaying: Boolean,
    isFavorite: Boolean,
    albumAccent: AuroDsAlbumAccent,
    glassSpec: AuroDsOrganicGlassSpec,
    buttonGlassSpec: AuroDsOrganicGlassSpec = glassSpec,
    shadowSpec: AuroDsGlassShadowSpec,
    reducedTransparency: Boolean,
    animateBackdrop: Boolean,
    backdropState: AuroDsBackdropState,
    bottomBar: @Composable () -> Unit,
    trackKey: Any = "$title|$artist",
    onMenuClick: () -> Unit = {},
    onFavoriteClick: () -> Unit = {},
    onSeek: (Float) -> Unit = {},
    onPrevious: () -> Unit = {},
    onPlayPause: () -> Unit = {},
    onNext: () -> Unit = {},
    onLyricsClick: () -> Unit = {},
    onQueueClick: () -> Unit = {},
    onTitleClick: () -> Unit = {},
    onArtistClick: () -> Unit = {},
    artwork: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    showMiniPlayer: Boolean = true,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberSystemReduceMotion()
    val screenRadius = rememberAuroDeviceCornerRadius(fallback = 38.dp)
    val animatedAccent = rememberAnimatedAlbumAccent(albumAccent)

    val miniMarginDp = 12.dp
    val miniHeightDp = 64.dp
    val miniGapDp = 0.dp
    val miniCornerRadius = concentricCornerRadius(screenRadius, miniMarginDp, minRadius = 18.dp)

    var bottomBarHeightPx by remember { mutableIntStateOf(with(density) { 64.dp.roundToPx() }) }
    var coverDragFraction by remember { mutableFloatStateOf(0f) }

    val playerDriftState = rememberAuroAmbientDriftState(
        animate = animateBackdrop && isPlaying && !reduceMotion && sheetState.progress > 0.95f
    )
    val playerBackdropState = rememberAuroBackdropState(
        backgroundColor = animatedAccent.deepBackdrop
    ) {
        sheetState.progress
        playerDriftState.value
        animatedAccent.dominant
        animatedAccent.deepBackdrop
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val fullWidthPx = constraints.maxWidth.toFloat()
        val fullHeightPx = constraints.maxHeight.toFloat()
        val heroHeightPx = fullHeightPx * 0.78f
        val maxBleedPxCap = with(density) { 48.dp.toPx() }
        val statusTopPx = WindowInsets.statusBars.getTop(density).toFloat().coerceIn(0f, maxBleedPxCap)
        val squareSizeFullPx = minOf(fullWidthPx, heroHeightPx)
        val targetTopBleedPx = statusTopPx.coerceIn(
            0f,
            ((heroHeightPx - squareSizeFullPx).coerceAtLeast(0f) * 0.25f).coerceAtMost(maxBleedPxCap)
        )
        val miniMarginPx = with(density) { miniMarginDp.toPx() }
        val miniHeightPx = with(density) { miniHeightDp.toPx() }
        val miniGapPx = with(density) { miniGapDp.toPx() }
        val miniWidthPx = (fullWidthPx - miniMarginPx * 2f).coerceAtLeast(miniHeightPx)
        val miniTopPx = (fullHeightPx - bottomBarHeightPx - miniGapPx - miniHeightPx).coerceAtLeast(0f)
        val travelPx = miniTopPx.coerceAtLeast(with(density) { 260.dp.toPx() })
        val bottomBarHeightDp = with(density) { bottomBarHeightPx.toDp() }
        val floatLiftPx = with(density) { 20.dp.toPx() }
        val floatShadowPx = with(density) { 18.dp.toPx() }

        // Layer 1: Edge-to-edge scrolling feed receding smoothly 1:1 behind expanding Player (A1: A)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = sheetState.progress.coerceIn(0f, 1f)
                        if (!reduceMotion && p > 0.001f) {
                            val bgScale = 1f - 0.07f * p
                            scaleX = bgScale
                            scaleY = bgScale
                            shape = ContinuousRoundedCornerShape((18f * p).dp, 0.6f)
                            clip = true
                        }
                    }
            ) {
                content()
            }

            if (sheetState.isOverlayActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = 0.38f * sheetState.progress.coerceIn(0f, 1f)
                        }
                        .background(Color.Black)
                )
            }
        }

        // Layer 2: Bottom Bar flush beneath floating Mini Player (retract quickly during 0.00..0.25)
        if (sheetState.progress < 0.995f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .onSizeChanged { bottomBarHeightPx = it.height }
                    .graphicsLayer {
                        val t = (sheetState.progress / 0.25f).coerceIn(0f, 1f)
                        translationY = bottomBarHeightPx * t
                        alpha = 1f - t
                    }
            ) {
                bottomBar()
            }

            if (showMiniPlayer) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = bottomBarHeightDp + miniGapDp)
                        .graphicsLayer {
                            val t = (sheetState.progress / 0.16f).coerceIn(0f, 1f)
                            alpha = 1f - t
                            translationY = -10.dp.toPx() * t
                        }
                        .pointerInput(motionPreset, reduceMotion, travelPx) {
                            val velocityTracker = VelocityTracker()
                            var lastEventTime = 0L
                            detectVerticalDragGestures(
                                onDragStart = {
                                    velocityTracker.resetTracking()
                                    lastEventTime = 0L
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    lastEventTime = change.uptimeMillis
                                    val delta = -dragAmount / travelPx
                                    scope.launch {
                                        sheetState.snapTo(sheetState.progress + delta)
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        sheetState.settle(
                                            velocityY = 0f,
                                            travelPx = travelPx,
                                            startedExpanded = false,
                                            preset = motionPreset,
                                            reduceMotion = reduceMotion,
                                            rested = true
                                        )
                                    }
                                },
                                onDragEnd = {
                                    val vy = velocityTracker.calculateVelocity().y
                                    val rested = lastEventTime > 0L && (SystemClock.uptimeMillis() - lastEventTime > 70L)
                                    scope.launch {
                                        sheetState.settle(
                                            velocityY = vy,
                                            travelPx = travelPx,
                                            startedExpanded = false,
                                            preset = motionPreset,
                                            reduceMotion = reduceMotion,
                                            rested = rested
                                        )
                                    }
                                }
                            )
                        }
                ) {
                    AuroDsMiniPlayer(
                        title = title,
                        artist = artist,
                        isPlaying = isPlaying,
                        backdropState = backdropState,
                        glassSpec = glassSpec,
                        shadowSpec = shadowSpec,
                        reducedTransparency = reducedTransparency,
                        horizontalMargin = miniMarginDp,
                        artworkAlpha = { if (sheetState.isOverlayActive) 0f else 1f },
                        trackKey = trackKey,
                        onClick = {
                            scope.launch { sheetState.expand(motionPreset, reduceMotion, fromGesture = false) }
                        },
                        onPlayPause = onPlayPause,
                        onNext = onNext,
                        onPrevious = onPrevious,
                        artwork = artwork
                    )
                }
            }
        }

        // Layer 3: Shared-element expanding Player overlay (completely unmounted at progress == 0f)
        if (sheetState.isOverlayActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(motionPreset, reduceMotion, travelPx) {
                        val velocityTracker = VelocityTracker()
                        var lastEventTime = 0L
                        detectVerticalDragGestures(
                            onDragStart = {
                                velocityTracker.resetTracking()
                                lastEventTime = 0L
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                lastEventTime = change.uptimeMillis
                                val delta = -dragAmount / travelPx
                                scope.launch {
                                    sheetState.snapTo(sheetState.progress + delta)
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    sheetState.settle(
                                        velocityY = 0f,
                                        travelPx = travelPx,
                                        startedExpanded = true,
                                        preset = motionPreset,
                                        reduceMotion = reduceMotion,
                                        rested = true
                                    )
                                }
                            },
                            onDragEnd = {
                                val vy = velocityTracker.calculateVelocity().y
                                val rested = lastEventTime > 0L && (SystemClock.uptimeMillis() - lastEventTime > 70L)
                                scope.launch {
                                    sheetState.settle(
                                        velocityY = vy,
                                        travelPx = travelPx,
                                        startedExpanded = true,
                                        preset = motionPreset,
                                        reduceMotion = reduceMotion,
                                        rested = rested
                                    )
                                }
                            }
                        )
                    }
            ) {
                val p = sheetState.progress
                val cardX = if (reduceMotion) 0f else lerpFloat(miniMarginPx, 0f, p)
                val cardY = if (reduceMotion) 0f else lerpFloat(miniTopPx, 0f, p)
                val cardW = if (reduceMotion) fullWidthPx else lerpFloat(miniWidthPx, fullWidthPx, p)
                val cardH = if (reduceMotion) fullHeightPx else lerpFloat(miniHeightPx, fullHeightPx, p)
                val cardRadius = if (reduceMotion) screenRadius else lerp(miniCornerRadius, screenRadius, p)

                val windowShape = remember(cardX, cardY, cardW, cardH, cardRadius) {
                    WindowClipShape(cardX, cardY, cardW, cardH, cardRadius, cornerSmoothing = 0.6f)
                }

                // Shared cover geometry: exact 1:1 square lift -> centered floating card -> full-bleed melt
                val widthP = if (reduceMotion) 1f else lerpFloat(p, smoothstep(0f, 0.72f, p), 0.65f)
                val artW = if (reduceMotion) fullWidthPx else lerpFloat(miniHeightPx, cardW, widthP)
                val tailP = if (reduceMotion) 1f else smoothstep(0.45f, 0.88f, p)
                val artH = if (reduceMotion) {
                    heroHeightPx
                } else {
                    lerpFloat(artW, heroHeightPx, tailP).coerceAtMost(cardH)
                }
                val centerP = if (reduceMotion) 1f else smoothstep(0.00f, 0.42f, p)
                val artX = if (reduceMotion) 0f else cardX + (cardW - artW) * 0.5f * centerP
                val floatBell = if (reduceMotion) 0f else sin((p / 0.76f).coerceIn(0f, 1f) * PI.toFloat())
                val artY = if (reduceMotion) 0f else cardY + floatBell * floatLiftPx

                val unbleed = 1f - smoothstep(0.55f, 0.78f, p)
                val coverLeftR = if (reduceMotion) 0.dp else lerp(0.dp, miniCornerRadius, unbleed)
                val coverRightR = if (reduceMotion) 0.dp else lerp(0.dp, 20.dp, smoothstep(0.02f, 0.25f, p) * unbleed)
                val coverShape = remember(coverLeftR, coverRightR) {
                    ContinuousRoundedCornerShape(
                        topStart = coverLeftR,
                        bottomStart = coverLeftR,
                        topEnd = coverRightR,
                        bottomEnd = coverRightR,
                        cornerSmoothing = 0.6f
                    )
                }

                // 3a. Full-screen Player backdrop sibling clipped smoothly in Draw phase (zero relayout)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            clip = !reduceMotion && p < 0.999f
                            shape = windowShape
                            alpha = if (reduceMotion) p else (p / 0.14f).coerceIn(0f, 1f)
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .auroBackdropSource(
                                state = playerBackdropState,
                                backgroundColor = animatedAccent.deepBackdrop
                            )
                    ) {
                        AuroDsPlayerBackdrop(
                            albumAccent = animatedAccent,
                            animateBackdrop = animateBackdrop && !reduceMotion && p > 0.95f,
                            showHeroArtwork = false,
                            reducedTransparency = reducedTransparency,
                            isPlaying = isPlaying,
                            ambientDriftState = playerDriftState,
                            artwork = artwork
                        )

                        // Shared artwork morphing seamlessly inside the recorded backdrop source with blur-masked crossfade (A4: B)
                        Box(
                            modifier = Modifier
                                .layout { measurable, _ ->
                                    val placeable = measurable.measure(
                                        Constraints.fixed(
                                            artW.roundToInt().coerceAtLeast(1),
                                            artH.roundToInt().coerceAtLeast(1)
                                        )
                                    )
                                    layout(fullWidthPx.roundToInt(), fullHeightPx.roundToInt()) {
                                        placeable.place(artX.roundToInt(), artY.roundToInt())
                                    }
                                }
                                .graphicsLayer {
                                    shadowElevation = floatBell * floatShadowPx
                                    ambientShadowColor = Color.Black
                                    spotShadowColor = Color.Black
                                    shape = coverShape
                                    clip = !reduceMotion && (coverLeftR > 0.dp || coverRightR > 0.dp)
                                }
                        ) {
                            AuroDsBlurCrossfade(
                                targetKey = trackKey,
                                blurPeak = 5.dp,
                                externalBlur = (coverDragFraction * 3f).dp,
                                reducedTransparency = reducedTransparency,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    val currentTopBleedPx = if (reduceMotion) targetTopBleedPx else targetTopBleedPx * tailP
                                    val crispSquareDp = with(density) { minOf(artW, artH).toDp() }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .width(crispSquareDp)
                                            .height(crispSquareDp)
                                            .offset { IntOffset(0, currentTopBleedPx.roundToInt()) }
                                            .graphicsLayer {
                                                val melt = if (reduceMotion) 1f else smoothstep(0.40f, 0.76f, sheetState.progress)
                                                alpha = 1f - melt
                                            }
                                    ) {
                                        artwork()
                                    }
                                    if (reduceMotion || p > 0.38f) {
                                        AuroDsPlayerHeroMelt(
                                            reducedTransparency = reducedTransparency,
                                            topBleedPx = currentTopBleedPx,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    val melt = if (reduceMotion) 1f else smoothstep(0.40f, 0.76f, sheetState.progress)
                                                    alpha = melt
                                                },
                                            artwork = artwork
                                        )
                                    }
                                }
                            }
                        }

                        // Atmospheric scrim veils inside the same recorded backdrop source
                        AuroDsPlayerAtmosphericScrim(
                            albumAccent = animatedAccent,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = if (reduceMotion) p else smoothstep(0.38f, 0.92f, sheetState.progress)
                                }
                        )
                    }
                }

                // 3b. Staggered Player controls with real organic crystal glass reading playerBackdropState
                AuroDsPlayerScreen(
                    title = title,
                    artist = artist,
                    progress = playbackProgress,
                    elapsedLabel = elapsedLabel,
                    durationLabel = durationLabel,
                    isPlaying = isPlaying,
                    isFavorite = isFavorite,
                    albumAccent = animatedAccent,
                    animateBackdrop = animateBackdrop,
                    showBackdrop = false,
                    reducedTransparency = reducedTransparency,
                    backdropState = playerBackdropState,
                    glassSpec = buttonGlassSpec,
                    shadowSpec = shadowSpec,
                    trackKey = trackKey,
                    onCoverDragFraction = { coverDragFraction = it },
                    controlsProgress = { sheetState.progress },
                    topInsetOffsetPx = { if (reduceMotion) 0f else lerpFloat(miniTopPx, 0f, sheetState.progress) },
                    bottomInsetOffsetPx = { if (reduceMotion) 0f else (miniTopPx + miniHeightPx - fullHeightPx) * (1f - sheetState.progress) },
                    onCollapse = {
                        scope.launch { sheetState.collapse(motionPreset, reduceMotion, fromGesture = false) }
                    },
                    onMenuClick = onMenuClick,
                    onFavoriteClick = onFavoriteClick,
                    onSeek = onSeek,
                    onPrevious = onPrevious,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onLyricsClick = onLyricsClick,
                    onQueueClick = onQueueClick,
                    onTitleClick = onTitleClick,
                    onArtistClick = onArtistClick,
                    artwork = artwork
                )
            }
        }
    }
}
