package com.lucas.auro.designsystem.overlays

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import com.lucas.auro.designsystem.components.AuroDsLiveEqualizerBars
import com.lucas.auro.designsystem.components.rememberAuroFavoritePulse
import com.lucas.auro.designsystem.motion.auroRubberBand
import com.lucas.auro.designsystem.theme.AuroDsMotion
import kotlinx.coroutines.CoroutineScope
import kotlin.math.abs
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import com.lucas.auro.designsystem.components.AuroDsRowSwipeAction
import com.lucas.auro.designsystem.components.AuroDsSwipeableTrackRow
import com.lucas.auro.designsystem.components.auroPressScale
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucas.auro.designsystem.glass.AuroDsBackdropState
import com.lucas.auro.designsystem.glass.AuroDsGlassShadowSpec
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.player.rememberSystemReduceMotion
import com.lucas.auro.designsystem.shape.ContinuousRoundedCornerShape
import com.lucas.auro.designsystem.shape.rememberAuroDeviceCornerRadius
import com.lucas.auro.designsystem.theme.AuroDs
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private class SheetOriginHolder(var value: Offset = Offset.Zero)

/**
 * A2: A — shared interruptible sheet physics.
 * [progress] drives the open/close presentation, [drag] is the live 1:1 finger offset
 * (negative values = rubber-band stretch above the resting edge).
 */
private class AuroSheetMotionState(initiallyVisible: Boolean) {
    val progress = Animatable(if (initiallyVisible) 1f else 0f)
    val drag = Animatable(0f)
    var dismissedByGesture = false
    var travelPx = 0f
    var settleJob: Job? = null
}

@Composable
private fun rememberAuroSheetMotion(visible: Boolean, reduceMotion: Boolean): AuroSheetMotionState {
    val state = remember { AuroSheetMotionState(visible) }
    val motion = AuroDs.motion
    LaunchedEffect(visible, reduceMotion) {
        state.settleJob?.cancel()
        state.settleJob = null
        if (visible) {
            state.dismissedByGesture = false
            state.drag.snapTo(0f)
            state.progress.animateTo(1f, motion.tapSpatialSpec(reduceMotion))
        } else {
            if (state.dismissedByGesture) {
                // Already flung off-screen by the finger: never yank it back up.
                state.progress.snapTo(0f)
            } else {
                state.progress.animateTo(
                    0f,
                    if (reduceMotion) tween(140) else spring(dampingRatio = 1.0f, stiffness = 380f)
                )
            }
            state.drag.snapTo(0f)
            state.dismissedByGesture = false
        }
    }
    return state
}

private const val SheetRestGuardMs = 70L
private const val SheetFlickBackVelocity = -240f
private const val SheetDismissVelocity = 650f

private fun Modifier.auroSheetDragHandle(
    state: AuroSheetMotionState,
    scope: CoroutineScope,
    motion: AuroDsMotion,
    reduceMotion: Boolean,
    dismissThresholdPx: Float,
    rubberLimitPx: Float,
    onDismiss: () -> Unit
): Modifier = pointerInput(state, dismissThresholdPx, rubberLimitPx, reduceMotion) {
    val tracker = VelocityTracker()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        // Catch the sheet mid-flight: stop any running snap-back right under the finger.
        state.settleJob?.cancel()
        state.settleJob = null
        scope.launch { state.drag.stop() }
        tracker.resetTracking()
        tracker.addPosition(down.uptimeMillis, Offset.Zero)
        var totalY = 0f
        var raw = state.drag.value.coerceAtLeast(0f)
        var lastMoveTime = down.uptimeMillis
        var releaseTime = down.uptimeMillis
        var dragging = false
        var slopAccum = 0f
        val slop = viewConfiguration.touchSlop
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
                releaseTime = change.uptimeMillis
                break
            }
            val dy = change.positionChange().y
            if (dy == 0f) continue
            if (!dragging) {
                slopAccum += dy
                if (abs(slopAccum) < slop) continue
                dragging = true
            }
            change.consume()
            totalY += dy
            raw += dy
            val value = if (raw >= 0f) raw else -auroRubberBand(-raw, rubberLimitPx)
            scope.launch { state.drag.snapTo(value) }
            tracker.addPosition(change.uptimeMillis, Offset(0f, totalY))
            lastMoveTime = change.uptimeMillis
        }
        if (!dragging && state.drag.value == 0f) return@awaitEachGesture

        // Finger rested before lifting → no residual fling.
        val vy = if (releaseTime - lastMoveTime > SheetRestGuardMs) 0f else tracker.calculateVelocity().y
        val current = state.drag.value
        val flickBack = vy < SheetFlickBackVelocity
        val shouldDismiss = !flickBack && current > 0f &&
            (current > dismissThresholdPx || vy > SheetDismissVelocity)
        if (shouldDismiss) {
            state.dismissedByGesture = true
            state.settleJob = scope.launch {
                val target = state.travelPx.coerceAtLeast(current + 1f)
                var notified = false
                state.drag.animateTo(
                    targetValue = target,
                    animationSpec = motion.sheetDismissSpec(reduceMotion),
                    initialVelocity = vy.coerceAtLeast(0f)
                ) {
                    if (!notified && value >= target * 0.96f) {
                        notified = true
                        onDismiss()
                    }
                }
                if (!notified) onDismiss()
            }
        } else {
            state.settleJob = scope.launch {
                state.drag.animateTo(0f, motion.sheetSnapBackSpec(reduceMotion), initialVelocity = vy)
            }
        }
    }
}

/** Fills the gap revealed under a sheet while it is rubber-banded above its resting edge. */
private fun Modifier.auroSheetStretchFill(state: AuroSheetMotionState, color: Color): Modifier =
    drawBehind {
        val up = -state.drag.value
        if (up > 0.5f) {
            drawRect(
                color = color,
                topLeft = Offset(0f, size.height - up),
                size = Size(size.width, up)
            )
        }
    }

/**
 * Reusable dark frosted glass bottom sheet (Etapa 4 — Option 3A):
 * - Samples [backdropState] live with a deep 26.dp RenderEffect blur and dark obsidian veil.
 * - Concentric top squircle corners matching the display's physical corner radius.
 * - Top-only specular hairline contour and swipe-to-dismiss grabber pill.
 * - Automatic opaque dark fallback when [reducedTransparency] is enabled or API < 31.
 */
@Composable
fun AuroDsGlassSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    backdropState: AuroDsBackdropState? = null,
    reducedTransparency: Boolean = false,
    maxHeightFraction: Float = 0.86f,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val reduceMotion = rememberSystemReduceMotion()
    val sheetMotion = rememberAuroSheetMotion(visible, reduceMotion)
    val progress = sheetMotion.progress
    val motionTokens = AuroDs.motion
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    if (!visible && progress.value <= 0.002f) return

    val screenRadius = rememberAuroDeviceCornerRadius(fallback = 36.dp)
    val sheetRadius = screenRadius.coerceIn(24.dp, 36.dp)
    val sheetShape: Shape = remember(sheetRadius) {
        ContinuousRoundedCornerShape(
            topStart = sheetRadius,
            topEnd = sheetRadius,
            bottomEnd = 0.dp,
            bottomStart = 0.dp,
            cornerSmoothing = 0.6f
        )
    }

    val useFrostedGlass = !reducedTransparency &&
        backdropState != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val originHolder = remember { SheetOriginHolder() }
    val dismissThresholdPx = with(density) { 110.dp.toPx() }
    val rubberLimitPx = with(density) { 96.dp.toPx() }
    val slideTravelPx = with(density) { 480.dp.toPx() }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxSheetHeight = maxHeight * maxHeightFraction.coerceIn(0.35f, 0.96f)

        // Dimmed scrim behind sheet (fades 1:1 with the finger)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val travel = if (sheetMotion.travelPx > 0f) sheetMotion.travelPx else slideTravelPx
                    val dragFraction = (sheetMotion.drag.value / travel).coerceIn(0f, 1f)
                    alpha = (progress.value * (1f - dragFraction)).coerceIn(0f, 1f)
                }
                .background(Color.Black.copy(alpha = 0.54f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        // Fill strip revealed under the sheet while it is rubber-banded upward
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(96.dp)
                .auroSheetStretchFill(
                    sheetMotion,
                    if (useFrostedGlass) Color(0xFF0A0B10) else Color(0xFF121218)
                )
        )

        // Sheet container aligned to bottom
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .onSizeChanged { sheetMotion.travelPx = it.height.toFloat() }
                .graphicsLayer {
                    val travel = if (sheetMotion.travelPx > 0f) sheetMotion.travelPx else slideTravelPx
                    translationY = (1f - progress.value) * travel + sheetMotion.drag.value
                }
                .clip(sheetShape)
                .onGloballyPositioned { coords ->
                    originHolder.value = coords.positionInRoot()
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            // 1. Live blurred backdrop (3A) or solid dark obsidian fallback
            if (useFrostedGlass && backdropState != null) {
                FrostedSheetBackdrop(
                    backdropState = backdropState,
                    originHolder = originHolder,
                    modifier = Modifier.matchParentSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color(0xFF121218))
                )
            }

            // 2. Top grabber + caller content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .auroSheetDragHandle(
                            state = sheetMotion,
                            scope = scope,
                            motion = motionTokens,
                            reduceMotion = reduceMotion,
                            dismissThresholdPx = dismissThresholdPx,
                            rubberLimitPx = rubberLimitPx,
                            onDismiss = { currentOnDismiss() }
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 36.dp, height = 4.dp)
                            .clip(AuroDs.shapes.pill)
                            .background(Color.White.copy(alpha = 0.28f))
                    )
                }

                content()
            }

            // 3. Top-only specular hairline lip contour
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithCache {
                        val outline = sheetShape.createOutline(size, layoutDirection, this)
                        val strokeBrush = Brush.verticalGradient(
                            0.00f to Color.White.copy(alpha = if (useFrostedGlass) 0.28f else 0.14f),
                            0.14f to Color.White.copy(alpha = if (useFrostedGlass) 0.08f else 0.04f),
                            0.36f to Color.Transparent
                        )
                        val strokePx = 1.dp.toPx()
                        onDrawBehind {
                            drawOutline(
                                outline = outline,
                                brush = strokeBrush,
                                style = Stroke(width = strokePx)
                            )
                        }
                    }
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.S)
@Composable
private fun FrostedSheetBackdrop(
    backdropState: AuroDsBackdropState,
    originHolder: SheetOriginHolder,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val blurEffect = remember(density) {
        val px = with(density) { 26.dp.toPx() }.coerceAtLeast(1f)
        RenderEffect.createBlurEffect(px, px, Shader.TileMode.CLAMP).asComposeRenderEffect()
    }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { renderEffect = blurEffect }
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

        // Dark obsidian frosted veil preserving album glow while guaranteeing crisp white text
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val veil = Brush.verticalGradient(
                        0.00f to Color(0xA610121A),
                        0.36f to Color(0xC20B0D14),
                        1.00f to Color(0xDF08090E)
                    )
                    onDrawBehind { drawRect(veil) }
                }
        )
    }
}

@Immutable
data class AuroDsMenuAction(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val group: Int = 0,
    val isDestructive: Boolean = false
)

/**
 * Track context menu sheet modeled after Apple HIG Menus:
 * compact track header, uniform leading icons, inset group separators, and 52.dp rows.
 */
@Composable
fun AuroDsTrackMenuSheet(
    visible: Boolean,
    title: String,
    artist: String,
    album: String,
    isFavorite: Boolean,
    actions: List<AuroDsMenuAction>,
    onToggleFavorite: () -> Unit,
    onActionClick: (AuroDsMenuAction) -> Unit,
    onDismiss: () -> Unit,
    backdropState: AuroDsBackdropState? = null,
    reducedTransparency: Boolean = false,
    artwork: @Composable () -> Unit
) {
    AuroDsGlassSheet(
        visible = visible,
        onDismiss = onDismiss,
        backdropState = backdropState,
        reducedTransparency = reducedTransparency,
        maxHeightFraction = 0.78f
    ) {
        // Track header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 10.dp, top = 4.dp, bottom = 14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(AuroDs.shapes.artwork)
            ) {
                artwork()
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = AuroDs.typography.title.copy(fontSize = 16.sp, lineHeight = 20.sp),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "$artist · $album",
                    style = AuroDs.typography.caption,
                    color = Color.White.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val menuFavInteraction = remember { MutableInteractionSource() }
            val menuFavPulse = rememberAuroFavoritePulse(isFavorite = isFavorite, itemKey = title)
            val menuFavTint by animateColorAsState(
                targetValue = if (isFavorite) AuroDs.albumAccent.vibrant else Color.White.copy(alpha = 0.90f),
                animationSpec = if (rememberSystemReduceMotion()) snap() else tween(durationMillis = 180),
                label = "menuFavoriteTint"
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .auroPressScale(menuFavInteraction, pressedScale = 0.90f)
                    .size(48.dp)
                    .clip(AuroDs.shapes.pill)
                    .clickable(
                        interactionSource = menuFavInteraction,
                        indication = null,
                        onClick = onToggleFavorite
                    )
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remover dos favoritos" else "Favoritar",
                    tint = menuFavTint,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            val s = menuFavPulse.value
                            scaleX = s
                            scaleY = s
                        }
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(Color.White.copy(alpha = 0.14f))
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp)
        ) {
            var previousGroup: Int? = null
            actions.forEach { action ->
                if (previousGroup != null && action.group != previousGroup) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 7.dp)
                            .padding(start = 56.dp, end = 20.dp)
                            .height(0.5.dp)
                            .background(Color.White.copy(alpha = 0.14f))
                    )
                }
                previousGroup = action.group

                val tint = if (action.isDestructive) AuroDs.colors.danger else Color.White.copy(alpha = 0.94f)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .clickable { onActionClick(action) }
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = null,
                        tint = if (action.isDestructive) tint else Color.White.copy(alpha = 0.80f),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = action.label,
                        style = AuroDs.typography.body.copy(fontWeight = FontWeight.Medium),
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

enum class AuroDsRepeatMode {
    OFF,
    ALL,
    ONE
}

@Immutable
data class AuroDsQueueItem(
    val id: String,
    val title: String,
    val artist: String,
    val durationLabel: String,
    val albumIndex: Int = 0
)

/**
 * Full-screen frosted glass playback queue page:
 * - Samples [backdropState] live with a deep 26.dp blur across 100% of the screen.
 * - Top bar inside `statusBarsPadding()` with collapse chevron, tabular track count, and red destructive clear action.
 * - Quick Shuffle and Repeat toggles on the "A seguir" header row (#10).
 * - Clean item rows (no non-functional drag handle #5) plus optional undo banner after clearing.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AuroDsQueueSheet(
    visible: Boolean,
    nowPlayingTitle: String,
    nowPlayingArtist: String,
    nowPlayingDuration: String,
    queue: List<AuroDsQueueItem>,
    onSelectItem: (AuroDsQueueItem) -> Unit,
    onRemoveItem: (AuroDsQueueItem) -> Unit,
    onClearQueue: () -> Unit,
    onDismiss: () -> Unit,
    backdropState: AuroDsBackdropState? = null,
    reducedTransparency: Boolean = false,
    @Suppress("UNUSED_PARAMETER") glassSpec: AuroDsOrganicGlassSpec = AuroDsOrganicGlassSpec.Buttons,
    @Suppress("UNUSED_PARAMETER") shadowSpec: AuroDsGlassShadowSpec = AuroDsGlassShadowSpec.Default,
    isShuffleEnabled: Boolean = false,
    repeatMode: AuroDsRepeatMode = AuroDsRepeatMode.OFF,
    onToggleShuffle: (() -> Unit)? = null,
    onCycleRepeat: (() -> Unit)? = null,
    canUndoClear: Boolean = false,
    onUndoClear: (() -> Unit)? = null,
    undoMessage: String = "Fila limpa",
    onMoveToNext: ((AuroDsQueueItem) -> Unit)? = null,
    onItemLongClick: ((AuroDsQueueItem) -> Unit)? = null,
    showRowRemoveButton: Boolean = false,
    isPlaying: Boolean = true,
    nowPlayingArtwork: @Composable () -> Unit,
    itemArtwork: @Composable (AuroDsQueueItem) -> Unit
) {
    val reduceMotion = rememberSystemReduceMotion()
    val sheetMotion = rememberAuroSheetMotion(visible, reduceMotion)
    val progress = sheetMotion.progress
    val motionTokens = AuroDs.motion
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    if (!visible && progress.value <= 0.002f) return

    val useFrostedGlass = !reducedTransparency &&
        backdropState != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val originHolder = remember { SheetOriginHolder() }
    val dismissThresholdPx = with(density) { 120.dp.toPx() }
    val rubberLimitPx = with(density) { 96.dp.toPx() }
    val cardShape = remember { ContinuousRoundedCornerShape(14.dp, 0.6f) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val fullHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        sheetMotion.travelPx = fullHeightPx

        // Fill strip revealed under the page while it is rubber-banded upward
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(96.dp)
                .auroSheetStretchFill(
                    sheetMotion,
                    if (useFrostedGlass) Color(0xFF0A0B10) else Color(0xFF0E0F15)
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = (1f - progress.value) * fullHeightPx + sheetMotion.drag.value
                }
                .onGloballyPositioned { coords ->
                    originHolder.value = coords.positionInRoot()
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            // 1. Live full-screen blurred backdrop or solid dark obsidian fallback
            if (useFrostedGlass && backdropState != null) {
                FrostedSheetBackdrop(
                    backdropState = backdropState,
                    originHolder = originHolder,
                    modifier = Modifier.matchParentSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color(0xFF0E0F15))
                )
            }

            // 2. Full-page Queue layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                // Header inside status bar inset with swipe-down dismiss
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .auroSheetDragHandle(
                            state = sheetMotion,
                            scope = scope,
                            motion = motionTokens,
                            reduceMotion = reduceMotion,
                            dismissThresholdPx = dismissThresholdPx,
                            rubberLimitPx = rubberLimitPx,
                            onDismiss = { currentOnDismiss() }
                        )
                        .padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 12.dp)
                ) {
                    val closeInteraction = remember { MutableInteractionSource() }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .auroPressScale(closeInteraction, pressedScale = 0.90f)
                            .size(44.dp)
                            .clip(AuroDs.shapes.pill)
                            .clickable(
                                interactionSource = closeInteraction,
                                indication = null,
                                onClick = onDismiss
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Fechar fila",
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Fila",
                            style = AuroDs.typography.headline,
                            color = Color.White
                        )
                        Text(
                            text = "${queue.size} ${if (queue.size == 1) "faixa a seguir" else "faixas a seguir"}",
                            style = AuroDs.typography.numeric,
                            color = Color.White.copy(alpha = 0.68f)
                        )
                    }

                    if (queue.isNotEmpty()) {
                        val clearInteraction = remember { MutableInteractionSource() }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .auroPressScale(clearInteraction, pressedScale = 0.95f)
                                .defaultMinSize(minWidth = 48.dp, minHeight = 36.dp)
                                .clip(AuroDs.shapes.pill)
                                .background(AuroDs.colors.danger.copy(alpha = 0.16f))
                                .clickable(
                                    interactionSource = clearInteraction,
                                    indication = null,
                                    onClick = onClearQueue
                                )
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "Limpar",
                                style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold),
                                color = AuroDs.colors.danger
                            )
                        }
                    }
                }

                // Now playing highlight card (calm flat tonal surface — zero glass-on-glass #1)
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = "Tocando agora",
                        style = AuroDs.typography.caption.copy(fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.62f),
                        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(Color.White.copy(alpha = 0.07f))
                            .padding(horizontal = 10.dp, vertical = 9.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(AuroDs.shapes.artwork)
                        ) {
                            nowPlayingArtwork()
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = nowPlayingTitle,
                                style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold),
                                color = AuroDs.albumAccent.vibrant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(1.dp))
                            Text(
                                text = nowPlayingArtist,
                                style = AuroDs.typography.caption,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = nowPlayingDuration,
                            style = AuroDs.typography.numeric,
                            color = AuroDs.albumAccent.vibrant
                        )
                        Spacer(Modifier.width(8.dp))
                        AuroDsLiveEqualizerBars(
                            isPlaying = isPlaying,
                            color = AuroDs.albumAccent.vibrant,
                            width = 16.dp,
                            height = 14.dp
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                // "A seguir" header + calm flat Shuffle & Repeat toggles (#1)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 16.dp, top = 2.dp, bottom = 6.dp)
                ) {
                    Text(
                        text = "A seguir",
                        style = AuroDs.typography.caption.copy(fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.62f),
                        modifier = Modifier.weight(1f)
                    )

                    if (onToggleShuffle != null || onCycleRepeat != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (onToggleShuffle != null) {
                                QueueMinimalToggle(
                                    label = "Aleatório",
                                    icon = Icons.Rounded.Shuffle,
                                    isActive = isShuffleEnabled,
                                    onClick = onToggleShuffle
                                )
                            }
                            if (onCycleRepeat != null) {
                                val isActive = repeatMode != AuroDsRepeatMode.OFF
                                val repeatIcon = if (repeatMode == AuroDsRepeatMode.ONE) {
                                    Icons.Rounded.RepeatOne
                                } else {
                                    Icons.Rounded.Repeat
                                }
                                val repeatLabel = if (repeatMode == AuroDsRepeatMode.ONE) "Repetir 1" else "Repetir"
                                QueueMinimalToggle(
                                    label = repeatLabel,
                                    icon = repeatIcon,
                                    isActive = isActive,
                                    onClick = onCycleRepeat
                                )
                            }
                        }
                    }
                }

                if (queue.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.42f),
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Sua fila está vazia",
                            style = AuroDs.typography.title.copy(fontSize = 17.sp),
                            color = Color.White
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Adicione faixas pelo menu de opções para continuar ouvindo sem interrupções.",
                            style = AuroDs.typography.caption.copy(fontSize = 13.sp),
                            color = Color.White.copy(alpha = 0.66f),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 4.dp, bottom = if (canUndoClear) 84.dp else 28.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        items(
                            items = queue,
                            key = { it.id },
                            contentType = { "queue_item" }
                        ) { item ->
                            val removeAction = AuroDsRowSwipeAction(
                                label = "Remover",
                                icon = Icons.Rounded.DeleteOutline,
                                tint = Color.White,
                                containerColor = AuroDs.colors.danger.copy(alpha = 0.34f),
                                isDestructive = true
                            )
                            val moveNextAction = if (onMoveToNext != null) {
                                AuroDsRowSwipeAction(
                                    label = "A seguir",
                                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                    tint = Color.White,
                                    containerColor = AuroDs.albumAccent.vibrant.copy(alpha = 0.30f)
                                )
                            } else null

                            AuroDsSwipeableTrackRow(
                                startAction = moveNextAction,
                                onStartAction = onMoveToNext?.let { handler -> { handler(item) } },
                                endAction = removeAction,
                                onEndAction = { onRemoveItem(item) },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = if (reduceMotion) snap() else tween(durationMillis = 180),
                                    placementSpec = if (reduceMotion) snap() else spring(
                                        dampingRatio = 0.88f,
                                        stiffness = 400f,
                                        visibilityThreshold = IntOffset.VisibilityThreshold
                                    ),
                                    fadeOutSpec = if (reduceMotion) snap() else tween(durationMillis = 140)
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 62.dp)
                                        .combinedClickable(
                                            onClick = { onSelectItem(item) },
                                            onLongClick = onItemLongClick?.let { handler ->
                                                {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    handler(item)
                                                }
                                            }
                                        )
                                        .padding(
                                            start = 20.dp,
                                            end = if (showRowRemoveButton) 10.dp else 20.dp,
                                            top = 7.dp,
                                            bottom = 7.dp
                                        )
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(AuroDs.shapes.artwork)
                                    ) {
                                        itemArtwork(item)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = AuroDs.typography.label.copy(fontSize = 15.sp),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = item.artist,
                                            style = AuroDs.typography.caption,
                                            color = Color.White.copy(alpha = 0.66f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = item.durationLabel,
                                        style = AuroDs.typography.numeric,
                                        color = Color.White.copy(alpha = 0.62f)
                                    )
                                    if (showRowRemoveButton) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(AuroDs.shapes.pill)
                                                .clickable { onRemoveItem(item) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remover ${item.title}",
                                                tint = Color.White.copy(alpha = 0.64f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Elevated Undo bar after removing an item or clearing the queue
            var lastUndoMessage by remember { mutableStateOf(undoMessage) }
            if (canUndoClear) lastUndoMessage = undoMessage
            val lastUndoHandler = remember { mutableStateOf<(() -> Unit)?>(null) }
            if (onUndoClear != null) lastUndoHandler.value = onUndoClear
            AnimatedVisibility(
                visible = canUndoClear && onUndoClear != null,
                enter = if (reduceMotion) {
                    fadeIn(tween(120))
                } else {
                    slideInVertically(spring(dampingRatio = 0.88f, stiffness = 420f)) { it } + fadeIn(tween(180))
                },
                exit = if (reduceMotion) {
                    fadeOut(tween(100))
                } else {
                    slideOutVertically(tween(140)) { it / 2 } + fadeOut(tween(140))
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                val undoInteraction = remember { MutableInteractionSource() }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(Color(0xF01C1C22))
                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
                ) {
                    Text(
                        text = lastUndoMessage,
                        style = AuroDs.typography.label.copy(fontSize = 14.sp),
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .auroPressScale(undoInteraction, pressedScale = 0.94f)
                            .defaultMinSize(minHeight = 36.dp)
                            .clip(AuroDs.shapes.pill)
                            .clickable(
                                interactionSource = undoInteraction,
                                indication = null,
                                onClick = { lastUndoHandler.value?.invoke() }
                            )
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Desfazer",
                            style = AuroDs.typography.label.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = AuroDs.albumAccent.vibrant
                        )
                    }
                }
            }
        }
    }
}

@Immutable
data class AuroDsAudioFileSpec(
    val title: String,
    val artist: String,
    val album: String,
    val year: String,
    val codec: String,
    val qualityTag: String,
    val sampleRate: String,
    val bitDepth: String,
    val bitrate: String,
    val channels: String,
    val fileSize: String,
    val duration: String,
    val filePath: String
)

/**
 * Audiophile track & audio file information sheet with a 3-column tabular spec strip
 * and clean key-value metadata table over frosted obsidian glass.
 */
@Composable
fun AuroDsAudioInfoSheet(
    visible: Boolean,
    spec: AuroDsAudioFileSpec,
    onDismiss: () -> Unit,
    backdropState: AuroDsBackdropState? = null,
    reducedTransparency: Boolean = false,
    artwork: @Composable () -> Unit
) {
    AuroDsGlassSheet(
        visible = visible,
        onDismiss = onDismiss,
        backdropState = backdropState,
        reducedTransparency = reducedTransparency,
        maxHeightFraction = 0.84f
    ) {
        val stripShape = remember { ContinuousRoundedCornerShape(14.dp, 0.6f) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(AuroDs.shapes.artwork)
                ) {
                    artwork()
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = spec.title,
                        style = AuroDs.typography.title.copy(fontSize = 17.sp, lineHeight = 22.sp),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = spec.artist,
                        style = AuroDs.typography.body.copy(fontSize = 13.sp),
                        color = Color.White.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${spec.album} · ${spec.year}",
                        style = AuroDs.typography.numeric,
                        color = Color.White.copy(alpha = 0.56f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 3-column frosted technical spec strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AudioStatPill(
                    label = "Formato",
                    value = spec.qualityTag,
                    shape = stripShape,
                    modifier = Modifier.weight(1f)
                )
                AudioStatPill(
                    label = "Taxa",
                    value = spec.sampleRate,
                    shape = stripShape,
                    modifier = Modifier.weight(1f)
                )
                AudioStatPill(
                    label = "Bitrate",
                    value = spec.bitrate,
                    shape = stripShape,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = "Detalhes do arquivo",
                style = AuroDs.typography.caption.copy(fontWeight = FontWeight.Medium),
                color = Color.White.copy(alpha = 0.56f),
                modifier = Modifier.padding(bottom = 6.dp)
            )

            val rows = listOf(
                "Canais" to spec.channels,
                "Tamanho" to spec.fileSize,
                "Duração" to spec.duration,
                "Local do arquivo" to spec.filePath
            )

            rows.forEachIndexed { idx, (label, value) ->
                if (idx > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.5.dp)
                            .background(Color.White.copy(alpha = 0.08f))
                    )
                }
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 11.dp)
                ) {
                    Text(
                        text = label,
                        style = AuroDs.typography.caption.copy(fontSize = 13.sp),
                        color = Color.White.copy(alpha = 0.58f),
                        modifier = Modifier.padding(end = 16.dp)
                    )
                    Text(
                        text = value,
                        style = AuroDs.typography.numeric.copy(
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.94f)
                        ),
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioStatPill(
    label: String,
    value: String,
    shape: Shape,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.07f))
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = AuroDs.typography.caption.copy(fontSize = 11.sp),
            color = Color.White.copy(alpha = 0.56f),
            maxLines = 1
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = AuroDs.typography.numeric.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QueueMinimalToggle(
    label: String,
    icon: ImageVector,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val tintSpec = AuroDs.motion.fastTintSpec(rememberSystemReduceMotion())
    val tint by animateColorAsState(
        targetValue = if (isActive) AuroDs.albumAccent.vibrant else Color.White.copy(alpha = 0.78f),
        animationSpec = tintSpec,
        label = "queueToggleTint"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isActive) AuroDs.albumAccent.vibrant.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
        animationSpec = tintSpec,
        label = "queueToggleBg"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .auroPressScale(interactionSource, pressedScale = 0.94f)
            .defaultMinSize(minHeight = 36.dp)
            .clip(AuroDs.shapes.pill)
            .background(bgColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = AuroDs.typography.caption.copy(
                    fontSize = 12.sp,
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = tint,
                maxLines = 1
            )
        }
    }
}
