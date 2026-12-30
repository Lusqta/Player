package com.lucas.auro.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucas.auro.designsystem.player.rememberSystemReduceMotion
import com.lucas.auro.designsystem.theme.AuroDs
import kotlinx.coroutines.launch
import kotlin.math.abs

@Immutable
data class AuroDsRowSwipeAction(
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val containerColor: Color,
    val isDestructive: Boolean = false
)

/**
 * Android-safe directional swipe container for track/list rows (G1):
 * - Respects [WindowInsets.systemGestures] left/right edges (min [edgeDeadZone]) so Android Back never conflicts.
 * - Engages horizontal drag only when horizontal intent clearly beats vertical scrolling.
 * - Fires one haptic pulse on threshold crossing and springs cleanly back to rest.
 * - Idle state renders zero background chrome.
 */
@Composable
fun AuroDsSwipeableTrackRow(
    modifier: Modifier = Modifier,
    startAction: AuroDsRowSwipeAction? = null,
    onStartAction: (() -> Unit)? = null,
    endAction: AuroDsRowSwipeAction? = null,
    onEndAction: (() -> Unit)? = null,
    edgeDeadZone: Dp = 28.dp,
    content: @Composable () -> Unit
) {
    val hasStart = startAction != null && onStartAction != null
    val hasEnd = endAction != null && onEndAction != null

    if (!hasStart && !hasEnd) {
        Box(modifier = modifier.fillMaxWidth()) {
            content()
        }
        return
    }

    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val viewConfig = LocalViewConfiguration.current
    val haptic = LocalHapticFeedback.current
    val reduceMotion = rememberSystemReduceMotion()
    val scope = rememberCoroutineScope()

    val offsetX = remember { Animatable(0f) }
    val currentStartAction by rememberUpdatedState(startAction)
    val currentOnStartAction by rememberUpdatedState(onStartAction)
    val currentEndAction by rememberUpdatedState(endAction)
    val currentOnEndAction by rememberUpdatedState(onEndAction)

    val gestureInsets = WindowInsets.systemGestures
    val leftDeadPx = with(density) {
        maxOf(edgeDeadZone.toPx(), gestureInsets.getLeft(density, layoutDirection).toFloat())
    }
    val rightDeadPx = with(density) {
        maxOf(edgeDeadZone.toPx(), gestureInsets.getRight(density, layoutDirection).toFloat())
    }
    val maxPullPx = with(density) { 108.dp.toPx() }
    val normalThresholdPx = with(density) { 72.dp.toPx() }
    val destructiveThresholdPx = with(density) { 88.dp.toPx() }
    val touchSlop = viewConfig.touchSlop

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(hasStart, hasEnd, leftDeadPx, rightDeadPx, reduceMotion) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startX = down.position.x
                    if (startX < leftDeadPx || startX > size.width - rightDeadPx) {
                        return@awaitEachGesture
                    }

                    var totalDx = 0f
                    var totalDy = 0f
                    var lockedHorizontal = false
                    var crossedThreshold = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            break
                        }

                        val delta = change.positionChange()
                        if (!lockedHorizontal) {
                            totalDx += delta.x
                            totalDy += delta.y
                            if (abs(totalDy) > touchSlop && abs(totalDy) >= abs(totalDx)) {
                                return@awaitEachGesture
                            }
                            if (abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy) * 1.4f) {
                                val canGoRight = totalDx > 0f && hasStart
                                val canGoLeft = totalDx < 0f && hasEnd
                                if (!canGoRight && !canGoLeft) {
                                    return@awaitEachGesture
                                }
                                lockedHorizontal = true
                            }
                        }

                        if (lockedHorizontal) {
                            change.consume()
                            val raw = (offsetX.value + delta.x)
                            val clamped = when {
                                raw > 0f && !hasStart -> 0f
                                raw < 0f && !hasEnd -> 0f
                                raw > maxPullPx -> maxPullPx
                                raw < -maxPullPx -> -maxPullPx
                                else -> raw
                            }
                            val activeAction = if (clamped >= 0f) currentStartAction else currentEndAction
                            val threshold = if (activeAction?.isDestructive == true) {
                                destructiveThresholdPx
                            } else {
                                normalThresholdPx
                            }
                            val isOver = abs(clamped) >= threshold
                            if (isOver && !crossedThreshold) {
                                crossedThreshold = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            } else if (!isOver && crossedThreshold) {
                                crossedThreshold = false
                            }
                            scope.launch {
                                offsetX.snapTo(clamped)
                            }
                        }
                    }

                    if (lockedHorizontal) {
                        val finalOffset = offsetX.value
                        if (finalOffset > 0f && hasStart) {
                            val threshold = if (currentStartAction?.isDestructive == true) {
                                destructiveThresholdPx
                            } else {
                                normalThresholdPx
                            }
                            if (finalOffset >= threshold) {
                                currentOnStartAction?.invoke()
                            }
                        } else if (finalOffset < 0f && hasEnd) {
                            val threshold = if (currentEndAction?.isDestructive == true) {
                                destructiveThresholdPx
                            } else {
                                normalThresholdPx
                            }
                            if (abs(finalOffset) >= threshold) {
                                currentOnEndAction?.invoke()
                            }
                        }
                        scope.launch {
                            val spec = if (reduceMotion) {
                                tween<Float>(durationMillis = 120)
                            } else {
                                spring(dampingRatio = 0.84f, stiffness = 420f)
                            }
                            offsetX.animateTo(0f, animationSpec = spec)
                        }
                    }
                }
            }
    ) {
        val currentOffset = offsetX.value
        if (abs(currentOffset) > 1f) {
            val isPullingRight = currentOffset > 0f
            val action = if (isPullingRight) startAction else endAction
            if (action != null) {
                val threshold = if (action.isDestructive) destructiveThresholdPx else normalThresholdPx
                val fraction = (abs(currentOffset) / threshold).coerceIn(0f, 1f)
                val bgAlpha = (0.35f + 0.65f * fraction).coerceIn(0f, 1f)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (isPullingRight) Arrangement.Start else Arrangement.End,
                    modifier = Modifier
                        .matchParentSize()
                        .background(action.containerColor.copy(alpha = action.containerColor.alpha * bgAlpha))
                        .padding(horizontal = 20.dp)
                ) {
                    val iconScale = 0.84f + 0.16f * fraction
                    if (isPullingRight) {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = null,
                            tint = action.tint,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                    alpha = fraction
                                }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = action.label,
                            style = AuroDs.typography.caption.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = action.tint,
                            modifier = Modifier.graphicsLayer { alpha = fraction }
                        )
                    } else {
                        Text(
                            text = action.label,
                            style = AuroDs.typography.caption.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = action.tint,
                            modifier = Modifier.graphicsLayer { alpha = fraction }
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = action.icon,
                            contentDescription = null,
                            tint = action.tint,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                    alpha = fraction
                                }
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationX = offsetX.value
                }
        ) {
            content()
        }
    }
}
