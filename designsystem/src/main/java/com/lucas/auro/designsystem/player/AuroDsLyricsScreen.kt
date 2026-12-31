package com.lucas.auro.designsystem.player

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucas.auro.designsystem.components.AuroDsAnimatedPlayPauseIcon
import com.lucas.auro.designsystem.components.auroPressScale
import com.lucas.auro.designsystem.glass.AuroDsGlassIcon
import com.lucas.auro.designsystem.glass.AuroDsGlassShadowSpec
import com.lucas.auro.designsystem.glass.AuroDsGlassText
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassBox
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.glass.auroBackdropSource
import com.lucas.auro.designsystem.glass.rememberAuroBackdropState
import com.lucas.auro.designsystem.motion.auroRubberBand
import com.lucas.auro.designsystem.theme.AuroDs
import com.lucas.auro.designsystem.theme.AuroDsAlbumAccent
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Immutable
data class AuroDsLyricLine(
    val id: String,
    val timestampMs: Long,
    val text: String
)

private class LyricsDragHolder(
    var travelPx: Float = 0f,
    var settleJob: Job? = null
)

private const val LyricsRestGuardMs = 70L
private const val LyricsFlickBackVelocity = -240f
private const val LyricsDismissVelocity = 650f

/**
 * Minimal editorial full-screen synchronized `.lrc` lyrics view (Etapa 4 — refined):
 * - Top bar only: glass chevron, title/artist, and organic crystal Play/Pause circle.
 * - Dragging the top bar downward dismisses the lyrics smoothly back to the Player (1:1 tracking,
 *   interruptible mid-flight, velocity-aware fling, flick-back cancel, upward rubber-band).
 * - Uninterrupted lyrics all the way to the bottom edge (zero bottom buttons/bars).
 * - Apple Music depth-of-field: active line crisp white; inactive lines softly faded & blurred (API 31+),
 *   switching to crisp unblurred opacity hierarchy when Reduce Motion or [reducedTransparency] is enabled.
 * - Smooth `LaunchedEffect` auto-scroll on line change + tap-to-seek on any line.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun AuroDsLyricsScreen(
    title: String,
    artist: String,
    lines: List<AuroDsLyricLine>,
    activeLineIndex: Int,
    progress: Float = 0f,
    elapsedLabel: String = "",
    durationLabel: String = "",
    isPlaying: Boolean,
    albumAccent: AuroDsAlbumAccent = AuroDs.albumAccent,
    animateBackdrop: Boolean = true,
    reducedTransparency: Boolean = false,
    glassSpec: AuroDsOrganicGlassSpec = AuroDsOrganicGlassSpec.Buttons,
    shadowSpec: AuroDsGlassShadowSpec = AuroDsGlassShadowSpec.Default,
    onLineClick: (AuroDsLyricLine) -> Unit = {},
    onSeek: (Float) -> Unit = {},
    onPrevious: () -> Unit = {},
    onPlayPause: () -> Unit = {},
    onNext: () -> Unit = {},
    onClose: () -> Unit = {},
    onDragDismissFraction: (Float) -> Unit = {},
    modifier: Modifier = Modifier,
    artwork: @Composable () -> Unit
) {
    val listState = rememberLazyListState()
    val reduceMotion = rememberSystemReduceMotion()
    val motionTokens = AuroDs.motion
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val currentOnClose by rememberUpdatedState(onClose)
    val currentOnDragDismissFraction by rememberUpdatedState(onDragDismissFraction)
    val dragOffsetY = remember { Animatable(0f) }
    val dragHolder = remember { LyricsDragHolder() }
    val dismissThresholdPx = with(density) { 120.dp.toPx() }
    val rubberLimitPx = with(density) { 72.dp.toPx() }
    val disableBlur = reduceMotion || reducedTransparency
    val useGlassShadow = !reducedTransparency
    val driftState = rememberAuroAmbientDriftState(animate = animateBackdrop && !reduceMotion)
    val lyricsBackdropState = rememberAuroBackdropState(
        backgroundColor = albumAccent.deepBackdrop
    ) {
        driftState.value
    }

    LaunchedEffect(activeLineIndex, lines.size, reduceMotion) {
        if (lines.isNotEmpty() && activeLineIndex in lines.indices) {
            if (reduceMotion) {
                listState.scrollToItem(
                    index = activeLineIndex.coerceAtLeast(0),
                    scrollOffset = -120
                )
            } else {
                listState.animateScrollToItem(
                    index = activeLineIndex.coerceAtLeast(0),
                    scrollOffset = -120
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { dragHolder.travelPx = it.height.toFloat() }
            .graphicsLayer {
                translationY = dragOffsetY.value
            }
            .drawBehind {
                // Keep the bottom edge sealed while rubber-banding upward above rest.
                val up = -dragOffsetY.value
                if (up > 0.5f) {
                    drawRect(
                        color = albumAccent.deepBackdrop,
                        topLeft = Offset(0f, size.height - 1f),
                        size = Size(size.width, up + 2f)
                    )
                }
            }
    ) {
        // 1. Live atmospheric Player backdrop + calming veil recorded into lyricsBackdropState
        Box(
            modifier = Modifier
                .fillMaxSize()
                .auroBackdropSource(
                    state = lyricsBackdropState,
                    backgroundColor = albumAccent.deepBackdrop
                )
        ) {
            AuroDsPlayerBackdrop(
                albumAccent = albumAccent,
                animateBackdrop = animateBackdrop && !reduceMotion,
                showHeroArtwork = false,
                reducedTransparency = reducedTransparency,
                isPlaying = isPlaying,
                ambientDriftState = driftState,
                artwork = artwork
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val veil = Brush.verticalGradient(
                            0.00f to Color.Black.copy(alpha = 0.24f),
                            0.50f to Color.Black.copy(alpha = 0.14f),
                            1.00f to Color.Black.copy(alpha = 0.30f)
                        )
                        onDrawBehind { drawRect(veil) }
                    }
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // 2. Symmetric minimal top bar (7B): glass chevron on left | text-only title/artist | glass Play/Pause on right
            // Dragging anywhere on the top bar (including the status bar inset) pulls Lyrics down back to the Player.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(reduceMotion, dismissThresholdPx, rubberLimitPx) {
                        val tracker = VelocityTracker()
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (dragHolder.settleJob != null || dragOffsetY.value != 0f) {
                                dragHolder.settleJob?.cancel()
                                dragHolder.settleJob = null
                                scope.launch { dragOffsetY.stop() }
                            }
                            tracker.resetTracking()
                            tracker.addPosition(down.uptimeMillis, Offset.Zero)
                            var totalY = 0f
                            var raw = dragOffsetY.value
                            var lastMoveTime = down.uptimeMillis
                            var releaseTime = down.uptimeMillis
                            var dragging = false
                            var slopX = 0f
                            var slopY = 0f
                            val slop = viewConfiguration.touchSlop
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    releaseTime = change.uptimeMillis
                                    break
                                }
                                val delta = change.positionChange()
                                if (delta == Offset.Zero) continue
                                if (!dragging) {
                                    slopX += delta.x
                                    slopY += delta.y
                                    if (abs(slopX) >= slop && abs(slopX) > abs(slopY)) {
                                        return@awaitEachGesture
                                    }
                                    if (abs(slopY) < slop) continue
                                    dragging = true
                                }
                                change.consume()
                                val dy = delta.y
                                totalY += dy
                                raw += dy
                                val value = if (raw >= 0f) raw else -auroRubberBand(-raw, rubberLimitPx)
                                val travel = dragHolder.travelPx.coerceAtLeast(1f)
                                scope.launch { dragOffsetY.snapTo(value) }
                                currentOnDragDismissFraction((value / travel).coerceIn(0f, 1f))
                                tracker.addPosition(change.uptimeMillis, Offset(0f, totalY))
                                lastMoveTime = change.uptimeMillis
                            }
                            if (!dragging && dragOffsetY.value == 0f) return@awaitEachGesture

                            val vy = if (releaseTime - lastMoveTime > LyricsRestGuardMs) 0f else tracker.calculateVelocity().y
                            val current = dragOffsetY.value
                            val flickBack = vy < LyricsFlickBackVelocity
                            val shouldDismiss = !flickBack && current > 0f &&
                                (current > dismissThresholdPx || vy > LyricsDismissVelocity)
                            if (shouldDismiss) {
                                val target = dragHolder.travelPx.coerceAtLeast(current + 1f)
                                var notified = false
                                dragHolder.settleJob = scope.launch {
                                    dragOffsetY.animateTo(
                                        targetValue = target,
                                        animationSpec = motionTokens.sheetDismissSpec(reduceMotion),
                                        initialVelocity = vy.coerceAtLeast(0f)
                                    ) {
                                        currentOnDragDismissFraction((value / target).coerceIn(0f, 1f))
                                        if (!notified && value >= target * 0.96f) {
                                            notified = true
                                            currentOnClose()
                                        }
                                    }
                                    if (!notified) currentOnClose()
                                }
                            } else {
                                val travel = dragHolder.travelPx.coerceAtLeast(1f)
                                dragHolder.settleJob = scope.launch {
                                    dragOffsetY.animateTo(
                                        targetValue = 0f,
                                        animationSpec = motionTokens.sheetSnapBackSpec(reduceMotion),
                                        initialVelocity = vy
                                    ) {
                                        currentOnDragDismissFraction((value / travel).coerceIn(0f, 1f))
                                    }
                                }
                            }
                        }
                    }
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                val closeInteraction = remember { MutableInteractionSource() }
                AuroDsOrganicGlassBox(
                    backdropState = lyricsBackdropState,
                    topStart = 22.dp,
                    topEnd = 22.dp,
                    bottomEnd = 22.dp,
                    bottomStart = 22.dp,
                    cornerSmoothing = 0f,
                    spec = glassSpec,
                    reducedTransparency = reducedTransparency,
                    modifier = Modifier
                        .auroPressScale(closeInteraction, pressedScale = 0.92f)
                        .size(44.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = closeInteraction,
                                indication = null,
                                onClick = onClose
                            )
                    ) {
                        AuroDsGlassIcon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Voltar ao player",
                            tint = Color.White,
                            iconSize = 24.dp,
                            shadowSpec = shadowSpec,
                            enableShadow = useGlassShadow
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                        .clip(AuroDs.shapes.small)
                        .clickable(onClick = onClose)
                        .padding(vertical = 2.dp)
                ) {
                    Text(
                        text = title,
                        style = AuroDs.typography.title.copy(fontSize = 16.sp, lineHeight = 20.sp),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = artist,
                        style = AuroDs.typography.caption.copy(fontSize = 13.sp),
                        color = Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val playInteraction = remember { MutableInteractionSource() }
                AuroDsOrganicGlassBox(
                    backdropState = lyricsBackdropState,
                    topStart = 22.dp,
                    topEnd = 22.dp,
                    bottomEnd = 22.dp,
                    bottomStart = 22.dp,
                    cornerSmoothing = 0f,
                    spec = glassSpec,
                    reducedTransparency = reducedTransparency,
                    modifier = Modifier
                        .auroPressScale(playInteraction, pressedScale = 0.92f)
                        .size(44.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = playInteraction,
                                indication = null,
                                onClick = onPlayPause
                            )
                    ) {
                        AuroDsAnimatedPlayPauseIcon(
                            isPlaying = isPlaying,
                            tint = Color.White,
                            iconSize = 22.dp,
                            shadowSpec = shadowSpec,
                            enableShadow = useGlassShadow
                        )
                    }
                }
            }

            // 3. Uninterrupted editorial lyrics running cleanly to the bottom edge
            if (lines.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.42f),
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Letras indisponíveis",
                        style = AuroDs.typography.title,
                        color = Color.White
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Nenhum arquivo .lrc encontrado para esta faixa.",
                        style = AuroDs.typography.body,
                        color = Color.White.copy(alpha = 0.62f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(18.dp))
                    val backPillInteraction = remember { MutableInteractionSource() }
                    AuroDsOrganicGlassBox(
                        backdropState = lyricsBackdropState,
                        topStart = 22.dp,
                        topEnd = 22.dp,
                        bottomEnd = 22.dp,
                        bottomStart = 22.dp,
                        cornerSmoothing = 0f,
                        spec = glassSpec,
                        reducedTransparency = reducedTransparency,
                        modifier = Modifier
                            .auroPressScale(backPillInteraction, pressedScale = 0.95f)
                            .height(44.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    interactionSource = backPillInteraction,
                                    indication = null,
                                    onClick = onClose
                                )
                                .padding(horizontal = 20.dp)
                        ) {
                            AuroDsGlassText(
                                text = "Voltar ao player",
                                style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                shadowSpec = shadowSpec,
                                enableShadow = useGlassShadow
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithCache {
                            val fadeMask = Brush.verticalGradient(
                                0.00f to Color.Transparent,
                                0.08f to Color.White,
                                0.84f to Color.White,
                                1.00f to Color.Transparent
                            )
                            onDrawWithContent {
                                drawContent()
                                drawRect(brush = fadeMask, blendMode = BlendMode.DstIn)
                            }
                        }
                ) {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                        contentPadding = PaddingValues(
                            start = 24.dp,
                            end = 24.dp,
                            top = 44.dp,
                            bottom = 160.dp
                        ),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(
                            items = lines,
                            key = { _, item -> item.id },
                            contentType = { _, _ -> "lyric_line" }
                        ) { index, line ->
                            val isActive = index == activeLineIndex
                            val isPast = index < activeLineIndex
                            val targetAlpha = when {
                                isActive -> 1f
                                disableBlur && isPast -> 0.42f
                                disableBlur -> 0.56f
                                isPast -> 0.34f
                                else -> 0.48f
                            }
                            val targetScale = if (isActive || reduceMotion) 1f else 0.96f
                            val animSpec = if (reduceMotion) {
                                tween<Float>(durationMillis = 140)
                            } else {
                                spring(dampingRatio = 0.85f, stiffness = 360f)
                            }
                            val animatedAlpha by animateFloatAsState(
                                targetValue = targetAlpha,
                                animationSpec = animSpec,
                                label = "lyricAlpha"
                            )
                            val animatedScale by animateFloatAsState(
                                targetValue = targetScale,
                                animationSpec = animSpec,
                                label = "lyricScale"
                            )

                            val depthBlur = if (!isActive && !disableBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Modifier.blur(1.2.dp, BlurredEdgeTreatment.Unbounded)
                            } else {
                                Modifier
                            }

                            Text(
                                text = line.text,
                                style = AuroDs.typography.display.copy(
                                    fontSize = 28.sp,
                                    lineHeight = 36.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                                    letterSpacing = (-0.5).sp
                                ),
                                color = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        alpha = animatedAlpha
                                        scaleX = animatedScale
                                        scaleY = animatedScale
                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                    }
                                    .then(depthBlur)
                                    .clip(AuroDs.shapes.small)
                                    .clickable { onLineClick(line) }
                                    .padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
