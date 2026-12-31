package com.lucas.auro.designsystem.player

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lucas.auro.designsystem.components.AuroDsAnimatedPlayPauseIcon
import com.lucas.auro.designsystem.components.AuroDsBlurCrossfade
import com.lucas.auro.designsystem.glass.AuroDsBackdropState
import com.lucas.auro.designsystem.glass.AuroDsGlassIcon
import com.lucas.auro.designsystem.glass.AuroDsGlassShadowSpec
import com.lucas.auro.designsystem.glass.AuroDsGlassText
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassBox
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.motion.auroRubberBand
import com.lucas.auro.designsystem.shape.concentricCornerRadius
import com.lucas.auro.designsystem.shape.rememberAuroDeviceCornerRadius
import com.lucas.auro.designsystem.theme.AuroDs
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Floating concentric Mini Player over live scrolling content using [AuroDsOrganicGlassBox].
 * - Flush 1:1 album artwork (64.dp) clipped strictly by the container's left squircle corners.
 * - Pure neutral/obsidian organic crystal glass matching the user-calibrated crystal preset.
 * - Realistic two-layer shadow protects text & icons when bright covers glide behind.
 * - Only 2 clean trailing controls (Play/Pause & Next) without surrounding circles.
 * - Optional horizontal swipe on the bar skips tracks (G2) with rubber-band resistance (A3: A).
 */
@Composable
fun AuroDsMiniPlayer(
    title: String,
    artist: String,
    isPlaying: Boolean,
    backdropState: AuroDsBackdropState,
    glassSpec: AuroDsOrganicGlassSpec = AuroDsOrganicGlassSpec.Crystal,
    shadowSpec: AuroDsGlassShadowSpec = AuroDsGlassShadowSpec.Default,
    reducedTransparency: Boolean = false,
    horizontalMargin: Dp = AuroDs.spacing.itemGap,
    artworkAlpha: () -> Float = { 1f },
    trackKey: Any = "$title|$artist",
    onClick: () -> Unit = {},
    onPlayPause: () -> Unit = {},
    onNext: () -> Unit = {},
    onPrevious: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    artwork: @Composable () -> Unit
) {
    val screenRadius = rememberAuroDeviceCornerRadius()
    val cornerRadius = concentricCornerRadius(screenRadius, horizontalMargin, minRadius = 18.dp)
    val useGlassShadow = !reducedTransparency
    val reduceMotion = rememberSystemReduceMotion()
    val motionTokens = AuroDs.motion
    val density = LocalDensity.current
    val viewConfig = LocalViewConfiguration.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val dragX = remember { Animatable(0f) }
    val skipThresholdPx = with(density) { 56.dp.toPx() }
    val rubberDimPx = with(density) { 44.dp.toPx() }
    val maxDragPx = with(density) { 78.dp.toPx() }
    val touchSlop = viewConfig.touchSlop
    val currentOnNext by rememberUpdatedState(onNext)
    val currentOnPrevious by rememberUpdatedState(onPrevious)

    AuroDsOrganicGlassBox(
        backdropState = backdropState,
        cornerRadius = cornerRadius,
        spec = glassSpec,
        reducedTransparency = reducedTransparency,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalMargin)
            .height(64.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(skipThresholdPx, reduceMotion) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var totalDx = 0f
                        var totalDy = 0f
                        var rawPull = dragX.value
                        var lockedHorizontal = false
                        var crossed = false

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break

                            val delta = change.positionChange()
                            if (!lockedHorizontal) {
                                totalDx += delta.x
                                totalDy += delta.y
                                if (abs(totalDy) > touchSlop && abs(totalDy) >= abs(totalDx)) {
                                    return@awaitEachGesture
                                }
                                if (abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy) * 1.4f) {
                                    if (totalDx > 0f && currentOnPrevious == null) {
                                        return@awaitEachGesture
                                    }
                                    lockedHorizontal = true
                                    rawPull = dragX.value + totalDx
                                }
                            }

                            if (lockedHorizontal) {
                                change.consume()
                                rawPull += delta.x
                                val allowRight = currentOnPrevious != null
                                val nextVal = when {
                                    rawPull > 0f && !allowRight -> 0f
                                    reduceMotion -> rawPull.coerceIn(-maxDragPx, if (allowRight) maxDragPx else 0f)
                                    abs(rawPull) <= skipThresholdPx -> rawPull
                                    else -> {
                                        val sign = if (rawPull >= 0f) 1f else -1f
                                        sign * (skipThresholdPx + auroRubberBand(abs(rawPull) - skipThresholdPx, rubberDimPx, 0.55f))
                                    }
                                }
                                val isOver = abs(nextVal) >= skipThresholdPx
                                if (isOver && !crossed) {
                                    crossed = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                } else if (!isOver && crossed) {
                                    crossed = false
                                }
                                scope.launch { dragX.snapTo(nextVal) }
                            }
                        }

                        if (lockedHorizontal) {
                            val finalX = dragX.value
                            if (finalX <= -skipThresholdPx) {
                                currentOnNext()
                            } else if (finalX >= skipThresholdPx) {
                                currentOnPrevious?.invoke()
                            }
                            scope.launch {
                                dragX.animateTo(0f, animationSpec = motionTokens.swipeSnapBackSpec(reduceMotion))
                            }
                        }
                    }
                }
                .clickable(onClick = onClick)
        ) {
            // Flush 1:1 artwork occupying 100% height with soft blur-masked crossfade (A4: B)
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .graphicsLayer { alpha = artworkAlpha() }
            ) {
                AuroDsBlurCrossfade(
                    targetKey = trackKey,
                    blurPeak = 3.dp,
                    reducedTransparency = reducedTransparency,
                    modifier = Modifier.fillMaxSize(),
                    content = artwork
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        translationX = dragX.value * 0.35f
                    }
                    .padding(horizontal = 12.dp)
            ) {
                Crossfade(
                    targetState = title to artist,
                    animationSpec = if (reduceMotion) snap() else tween(durationMillis = 200),
                    label = "mini_player_meta_fade"
                ) { (displayTitle, displayArtist) ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AuroDsGlassText(
                            text = displayTitle,
                            style = AuroDs.typography.label,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            shadowSpec = shadowSpec,
                            enableShadow = useGlassShadow
                        )
                        if (shadowSpec.lineGap > 0.dp) {
                            Spacer(Modifier.height(shadowSpec.lineGap))
                        }
                        AuroDsGlassText(
                            text = displayArtist,
                            style = AuroDs.typography.caption.copy(fontWeight = FontWeight.Medium),
                            color = Color(0xFFE6E6EC),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            shadowSpec = shadowSpec,
                            enableShadow = useGlassShadow
                        )
                    }
                }
            }

            // 2 clean controls without surrounding circles (44.dp touch targets)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(AuroDs.shapes.pill)
                    .clickable(onClick = onPlayPause)
            ) {
                AuroDsAnimatedPlayPauseIcon(
                    isPlaying = isPlaying,
                    tint = Color.White,
                    iconSize = 24.dp,
                    shadowSpec = shadowSpec,
                    enableShadow = useGlassShadow
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(AuroDs.shapes.pill)
                    .clickable(onClick = onNext)
            ) {
                AuroDsGlassIcon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Próxima",
                    tint = Color.White.copy(alpha = 0.94f),
                    iconSize = 24.dp,
                    shadowSpec = shadowSpec,
                    enableShadow = useGlassShadow
                )
            }
            Spacer(Modifier.width(4.dp))
        }
    }
}
