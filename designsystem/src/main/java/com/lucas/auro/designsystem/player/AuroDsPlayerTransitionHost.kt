package com.lucas.auro.designsystem.player

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.lucas.auro.designsystem.glass.AuroDsBackdropState
import com.lucas.auro.designsystem.glass.AuroDsGlassShadowSpec
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.shape.ContinuousRoundedCornerShape
import com.lucas.auro.designsystem.shape.concentricCornerRadius
import com.lucas.auro.designsystem.shape.rememberAuroDeviceCornerRadius
import com.lucas.auro.designsystem.theme.AuroDsAlbumAccent
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class AuroDsPlayerMotionPreset(val label: String, val subtitle: String) {
    FLUID_IOS("Fluida iOS", "Firme, sem quique"),
    ELASTIC_TACTILE("Elástica", "Micro-respiro suave"),
    SNAPPY_DIRECT("Rápida", "Seca e direta");

    fun animationSpec(reduceMotion: Boolean): AnimationSpec<Float> {
        if (reduceMotion) return tween(durationMillis = 160)
        return when (this) {
            FLUID_IOS -> spring(dampingRatio = 0.88f, stiffness = 380f)
            ELASTIC_TACTILE -> spring(dampingRatio = 0.75f, stiffness = 320f)
            SNAPPY_DIRECT -> spring(dampingRatio = 0.96f, stiffness = 680f)
        }
    }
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
        initialVelocity: Float = 0f
    ) {
        progressAnimatable.animateTo(
            targetValue = 1f,
            animationSpec = preset.animationSpec(reduceMotion),
            initialVelocity = initialVelocity
        )
    }

    suspend fun collapse(
        preset: AuroDsPlayerMotionPreset,
        reduceMotion: Boolean,
        initialVelocity: Float = 0f
    ) {
        progressAnimatable.animateTo(
            targetValue = 0f,
            animationSpec = preset.animationSpec(reduceMotion),
            initialVelocity = initialVelocity
        )
    }

    suspend fun snapTo(value: Float) {
        progressAnimatable.snapTo(value.coerceIn(0f, 1f))
    }

    suspend fun settle(
        velocityY: Float,
        travelPx: Float,
        startedExpanded: Boolean,
        preset: AuroDsPlayerMotionPreset,
        reduceMotion: Boolean
    ) {
        val safeTravel = travelPx.coerceAtLeast(1f)
        // Dragging UP gives negative velocityY -> positive expansion progress velocity
        val progressVelocity = (-velocityY / safeTravel).coerceIn(-6f, 6f)
        val shouldExpand = when {
            progressVelocity > 0.85f -> true
            progressVelocity < -0.85f -> false
            startedExpanded -> progress > 0.62f
            else -> progress > 0.38f
        }
        if (shouldExpand) {
            expand(preset, reduceMotion, initialVelocity = progressVelocity)
        } else {
            collapse(preset, reduceMotion, initialVelocity = progressVelocity)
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

/**
 * Continuous gesture-driven host coordinating:
 * 1. Scrolling content layer (`content`)
 * 2. Floating crystal Mini Player + edge-to-edge Bottom Bar
 * 3. Shared-element expanding Player sheet (pausing backdrop shader completely when `progress == 0f`)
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
    shadowSpec: AuroDsGlassShadowSpec,
    reducedTransparency: Boolean,
    animateBackdrop: Boolean,
    backdropState: AuroDsBackdropState,
    bottomBar: @Composable () -> Unit,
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

    val miniMarginDp = 12.dp
    val miniHeightDp = 64.dp
    val miniGapDp = 8.dp
    val miniCornerRadius = concentricCornerRadius(screenRadius, miniMarginDp, minRadius = 18.dp)

    var bottomBarHeightPx by remember { mutableIntStateOf(with(density) { 64.dp.roundToPx() }) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val fullWidthPx = constraints.maxWidth.toFloat()
        val fullHeightPx = constraints.maxHeight.toFloat()
        val miniMarginPx = with(density) { miniMarginDp.toPx() }
        val miniHeightPx = with(density) { miniHeightDp.toPx() }
        val miniGapPx = with(density) { miniGapDp.toPx() }
        val miniWidthPx = (fullWidthPx - miniMarginPx * 2f).coerceAtLeast(miniHeightPx)
        val miniTopPx = (fullHeightPx - bottomBarHeightPx - miniGapPx - miniHeightPx).coerceAtLeast(0f)
        val travelPx = miniTopPx.coerceAtLeast(with(density) { 260.dp.toPx() })
        val bottomBarHeightDp = with(density) { bottomBarHeightPx.toDp() }

        // Layer 1: Edge-to-edge scrolling feed / active screen content
        content()

        // Layer 2: Floating Mini Player & Bottom Bar (retract quickly during 0.00..0.25)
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
                            val t = (sheetState.progress / 0.24f).coerceIn(0f, 1f)
                            alpha = 1f - t
                        }
                        .pointerInput(motionPreset, reduceMotion, travelPx) {
                            val velocityTracker = VelocityTracker()
                            detectVerticalDragGestures(
                                onDragStart = { velocityTracker.resetTracking() },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    val delta = -dragAmount / travelPx
                                    scope.launch {
                                        sheetState.snapTo(sheetState.progress + delta)
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        sheetState.settle(0f, travelPx, startedExpanded = false, motionPreset, reduceMotion)
                                    }
                                },
                                onDragEnd = {
                                    val vy = velocityTracker.calculateVelocity().y
                                    scope.launch {
                                        sheetState.settle(vy, travelPx, startedExpanded = false, motionPreset, reduceMotion)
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
                        onClick = {
                            scope.launch { sheetState.expand(motionPreset, reduceMotion) }
                        },
                        onPlayPause = onPlayPause,
                        onNext = onNext,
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
                        detectVerticalDragGestures(
                            onDragStart = { velocityTracker.resetTracking() },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                val delta = -dragAmount / travelPx
                                scope.launch {
                                    sheetState.snapTo(sheetState.progress + delta)
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    sheetState.settle(0f, travelPx, startedExpanded = true, motionPreset, reduceMotion)
                                }
                            },
                            onDragEnd = {
                                val vy = velocityTracker.calculateVelocity().y
                                scope.launch {
                                    sheetState.settle(vy, travelPx, startedExpanded = true, motionPreset, reduceMotion)
                                }
                            }
                        )
                    }
            ) {
                val p = sheetState.progress

                // 3a. Single expanding Player container clipping backdrop, artwork melt, and scrim cohesively
                val containerShape = remember(p, miniCornerRadius, screenRadius, reduceMotion) {
                    val radius = if (reduceMotion) screenRadius else lerp(miniCornerRadius, screenRadius, p)
                    ContinuousRoundedCornerShape(size = radius, cornerSmoothing = 0.6f)
                }
                Box(
                    modifier = Modifier
                        .layout { measurable, _ ->
                            val targetX = if (reduceMotion) 0 else lerpFloat(miniMarginPx, 0f, p).roundToInt()
                            val targetY = if (reduceMotion) 0 else lerpFloat(miniTopPx, 0f, p).roundToInt()
                            val targetW = if (reduceMotion) fullWidthPx.roundToInt() else lerpFloat(miniWidthPx, fullWidthPx, p).roundToInt()
                            val targetH = if (reduceMotion) fullHeightPx.roundToInt() else lerpFloat(miniHeightPx, fullHeightPx, p).roundToInt()
                            val placeable = measurable.measure(
                                Constraints.fixed(targetW.coerceAtLeast(1), targetH.coerceAtLeast(1))
                            )
                            layout(fullWidthPx.roundToInt(), fullHeightPx.roundToInt()) {
                                placeable.place(targetX, targetY)
                            }
                        }
                        .graphicsLayer {
                            clip = !reduceMotion && p < 0.999f
                            shape = containerShape
                            alpha = if (reduceMotion) p else (p / 0.18f).coerceIn(0f, 1f)
                        }
                ) {
                    AuroDsPlayerBackdrop(
                        albumAccent = albumAccent,
                        animateBackdrop = animateBackdrop && !reduceMotion && p > 0.95f,
                        showHeroArtwork = false,
                        reducedTransparency = reducedTransparency,
                        artwork = artwork
                    )

                    // Shared expanding artwork filling card width quickly (0.00..0.34f cubic-out)
                    Box(
                        modifier = Modifier
                            .layout { measurable, constraints ->
                                val containerW = constraints.maxWidth.toFloat()
                                val containerH = constraints.maxHeight.toFloat()
                                val wFrac = (p / 0.34f).coerceIn(0f, 1f)
                                val wEased = 1f - (1f - wFrac) * (1f - wFrac) * (1f - wFrac)
                                val artW = if (reduceMotion) {
                                    containerW.roundToInt()
                                } else {
                                    lerpFloat(miniHeightPx, containerW, wEased).roundToInt()
                                }
                                val artH = if (reduceMotion) {
                                    (fullHeightPx * 0.78f).coerceAtMost(containerH).roundToInt()
                                } else {
                                    lerpFloat(miniHeightPx, fullHeightPx * 0.78f, p).coerceAtMost(containerH).roundToInt()
                                }
                                val placeable = measurable.measure(
                                    Constraints.fixed(artW.coerceAtLeast(1), artH.coerceAtLeast(1))
                                )
                                layout(constraints.maxWidth, constraints.maxHeight) {
                                    placeable.place(0, 0)
                                }
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val melt = ((sheetState.progress - 0.34f) / 0.56f).coerceIn(0f, 1f)
                                    alpha = if (reduceMotion) 0f else 1f - melt
                                }
                        ) {
                            artwork()
                        }
                        if (reduceMotion || p > 0.34f) {
                            AuroDsPlayerHeroMelt(
                                reducedTransparency = reducedTransparency,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val melt = ((sheetState.progress - 0.34f) / 0.56f).coerceIn(0f, 1f)
                                        alpha = if (reduceMotion) 1f else melt
                                    },
                                artwork = artwork
                            )
                        }
                    }

                    // Atmospheric scrim veils clipped inside the same expanding container
                    AuroDsPlayerAtmosphericScrim(
                        albumAccent = albumAccent,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = if (reduceMotion) p else ((sheetState.progress - 0.34f) / 0.56f).coerceIn(0f, 1f)
                            }
                    )
                }

                // 3b. Staggered Player controls riding smoothly inside the expanding card bounds
                AuroDsPlayerScreen(
                    title = title,
                    artist = artist,
                    progress = playbackProgress,
                    elapsedLabel = elapsedLabel,
                    durationLabel = durationLabel,
                    isPlaying = isPlaying,
                    isFavorite = isFavorite,
                    albumAccent = albumAccent,
                    animateBackdrop = animateBackdrop,
                    showBackdrop = false,
                    reducedTransparency = reducedTransparency,
                    controlsProgress = { sheetState.progress },
                    topInsetOffsetPx = { if (reduceMotion) 0f else lerpFloat(miniTopPx, 0f, sheetState.progress) },
                    bottomInsetOffsetPx = { if (reduceMotion) 0f else (miniTopPx + miniHeightPx - fullHeightPx) * (1f - sheetState.progress) },
                    onCollapse = {
                        scope.launch { sheetState.collapse(motionPreset, reduceMotion) }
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
