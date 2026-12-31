package com.lucas.auro.designsystem.player

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import com.lucas.auro.designsystem.components.AuroDsAnimatedPlayPauseIcon
import com.lucas.auro.designsystem.components.AuroDsBlurCrossfade
import com.lucas.auro.designsystem.components.auroPressScale
import com.lucas.auro.designsystem.components.rememberAuroFavoritePulse
import com.lucas.auro.designsystem.glass.AuroDsBackdropState
import com.lucas.auro.designsystem.glass.AuroDsGlassIcon
import com.lucas.auro.designsystem.glass.AuroDsGlassShadowSpec
import com.lucas.auro.designsystem.glass.AuroDsGlassText
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassBox
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.glass.auroBackdropSource
import com.lucas.auro.designsystem.glass.auroStaticCrystalSurface
import com.lucas.auro.designsystem.glass.rememberAuroBackdropState
import com.lucas.auro.designsystem.shape.ContinuousRoundedCornerShape
import com.lucas.auro.designsystem.shape.concentricCornerRadius
import com.lucas.auro.designsystem.shape.rememberAuroDeviceCornerRadius
import com.lucas.auro.designsystem.theme.AuroDs
import com.lucas.auro.designsystem.theme.AuroDsAlbumAccent
import com.lucas.auro.designsystem.theme.AuroDsControlMaterial

/**
 * Full-screen Now Playing layout shell matching the Aurō DS reference architecture:
 * - Full-bleed edge-to-edge backdrop with Progressive Blur artwork melt.
 * - Top-left collapse chevron over feathered artwork.
 * - 3-column metadata row (menu | centered title & artist | vibrant active favorite).
 * - Thin minimalist seekbar with tabular timestamps (`tnum`).
 * - Organic crystal glass 3+2 control deck refracting live artwork colors underneath.
 */
@Composable
fun AuroDsPlayerScreen(
    title: String,
    artist: String,
    progress: Float,
    elapsedLabel: String,
    durationLabel: String,
    isPlaying: Boolean,
    isFavorite: Boolean,
    albumAccent: AuroDsAlbumAccent = AuroDs.albumAccent,
    animateBackdrop: Boolean = true,
    showBackdrop: Boolean = true,
    reducedTransparency: Boolean = false,
    backdropState: AuroDsBackdropState? = null,
    glassSpec: AuroDsOrganicGlassSpec = AuroDsOrganicGlassSpec.Buttons,
    shadowSpec: AuroDsGlassShadowSpec = AuroDsGlassShadowSpec.Default,
    trackKey: Any = "$title|$artist",
    onCoverDragFraction: (Float) -> Unit = {},
    controlsProgress: () -> Float = { 1f },
    topInsetOffsetPx: () -> Float = { 0f },
    bottomInsetOffsetPx: () -> Float = { 0f },
    onCollapse: () -> Unit = {},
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
    modifier: Modifier = Modifier,
    artwork: @Composable () -> Unit
) {
    val screenRadius = rememberAuroDeviceCornerRadius()
    val horizontalMargin = AuroDs.spacing.screenHorizontal
    val outerBottomRadius = concentricCornerRadius(screenRadius, horizontalMargin, minRadius = 20.dp)
    val material = AuroDs.controlMaterial
    val reduceMotion = rememberSystemReduceMotion()
    val internalDrift = rememberAuroAmbientDriftState(
        animate = backdropState == null && showBackdrop && animateBackdrop && isPlaying && !reduceMotion
    )
    val internalBackdropState = rememberAuroBackdropState(
        backgroundColor = albumAccent.deepBackdrop
    ) {
        internalDrift.value
    }
    val effectiveBackdropState = backdropState ?: if (showBackdrop) internalBackdropState else null
    val useGlassShadow = !reducedTransparency
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val viewConfig = LocalViewConfiguration.current
    val currentOnNext by rememberUpdatedState(onNext)
    val currentOnPrevious by rememberUpdatedState(onPrevious)
    val currentControlsProgress by rememberUpdatedState(controlsProgress)
    val currentOnCoverDragFraction by rememberUpdatedState(onCoverDragFraction)
    val coverSwipeThresholdPx = with(density) { 64.dp.toPx() }
    val coverTouchSlop = viewConfig.touchSlop
    var isScrubbingSeekbar by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Edge-to-edge Progressive Blur backdrop (recorded into internalBackdropState when standalone)
        if (showBackdrop) {
            AuroDsPlayerBackdrop(
                albumAccent = albumAccent,
                animateBackdrop = animateBackdrop,
                reducedTransparency = reducedTransparency,
                isPlaying = isPlaying,
                ambientDriftState = internalDrift,
                modifier = if (backdropState == null) {
                    Modifier.auroBackdropSource(
                        state = internalBackdropState,
                        backgroundColor = albumAccent.deepBackdrop
                    )
                } else {
                    Modifier
                },
                artwork = {
                    AuroDsBlurCrossfade(
                        targetKey = trackKey,
                        blurPeak = 5.dp,
                        reducedTransparency = reducedTransparency,
                        modifier = Modifier.fillMaxSize(),
                        content = artwork
                    )
                }
            )
        }

        // 1b. Safe artwork-only horizontal swipe zone (G3) away from screen edges and deck buttons
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.54f)
                .statusBarsPadding()
                .padding(top = 56.dp, start = 28.dp, end = 28.dp)
                .pointerInput(coverSwipeThresholdPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (currentControlsProgress() <= 0.92f) return@awaitEachGesture

                        var totalDx = 0f
                        var totalDy = 0f
                        var lockedHorizontal = false
                        var crossed = false

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break

                                val delta = change.positionChange()
                                totalDx += delta.x
                                totalDy += delta.y

                                if (!lockedHorizontal) {
                                    if (abs(totalDy) > coverTouchSlop && abs(totalDy) >= abs(totalDx)) {
                                        return@awaitEachGesture
                                    }
                                    if (abs(totalDx) > coverTouchSlop && abs(totalDx) > abs(totalDy) * 1.4f) {
                                        lockedHorizontal = true
                                    }
                                }

                                if (lockedHorizontal) {
                                    change.consume()
                                    val dragFrac = (abs(totalDx) / coverSwipeThresholdPx).coerceIn(0f, 1f)
                                    currentOnCoverDragFraction(dragFrac)
                                    val isOver = abs(totalDx) >= coverSwipeThresholdPx
                                    if (isOver && !crossed) {
                                        crossed = true
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    } else if (!isOver && crossed) {
                                        crossed = false
                                    }
                                }
                            }

                            if (lockedHorizontal) {
                                if (totalDx <= -coverSwipeThresholdPx) {
                                    currentOnNext()
                                } else if (totalDx >= coverSwipeThresholdPx) {
                                    currentOnPrevious()
                                }
                            }
                        } finally {
                            currentOnCoverDragFraction(0f)
                        }
                    }
                }
        )

        // 2. Minimal top-left collapse chevron respecting status bar inset
        val collapseInteraction = remember { MutableInteractionSource() }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 8.dp, top = 4.dp)
                .graphicsLayer {
                    val t = ((controlsProgress() - 0.56f) / 0.38f).coerceIn(0f, 1f)
                    alpha = t
                    translationY = topInsetOffsetPx() + (1f - t) * 16.dp.toPx()
                }
                .auroPressScale(collapseInteraction, pressedScale = 0.88f)
                .size(48.dp)
                .clip(AuroDs.shapes.pill)
                .clickable(
                    interactionSource = collapseInteraction,
                    indication = null,
                    onClick = onCollapse
                )
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Recolher",
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(28.dp)
            )
        }

        // 3. Lower content anchored to bottom over the deep melted backdrop
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = horizontalMargin)
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
        ) {
            // 3-column metadata row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val t = ((controlsProgress() - 0.60f) / 0.36f).coerceIn(0f, 1f)
                        alpha = t
                        translationY = bottomInsetOffsetPx() + (1f - t) * 22.dp.toPx()
                    }
            ) {
                val menuInteraction = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .auroPressScale(menuInteraction, pressedScale = 0.88f)
                        .size(44.dp)
                        .clip(AuroDs.shapes.pill)
                        .clickable(
                            interactionSource = menuInteraction,
                            indication = null,
                            onClick = onMenuClick
                        )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Opções",
                        tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.size(22.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                ) {
                    Crossfade(
                        targetState = title to artist,
                        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 200),
                        label = "player_meta_fade"
                    ) { (displayTitle, displayArtist) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = displayTitle,
                                style = AuroDs.typography.title.copy(
                                    fontSize = 18.sp,
                                    lineHeight = 22.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.2).sp
                                ),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(AuroDs.shapes.small)
                                    .clickable(onClick = onTitleClick)
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = displayArtist,
                                style = AuroDs.typography.body.copy(
                                    fontSize = 14.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Normal
                                ),
                                color = Color.White.copy(alpha = 0.72f),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(AuroDs.shapes.small)
                                    .clickable(onClick = onArtistClick)
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                val favInteraction = remember { MutableInteractionSource() }
                val favPulse = rememberAuroFavoritePulse(isFavorite = isFavorite, itemKey = trackKey)
                val favoriteTint by animateColorAsState(
                    targetValue = if (isFavorite) albumAccent.vibrant else Color.White.copy(alpha = 0.92f),
                    animationSpec = if (reduceMotion) snap() else tween(durationMillis = 180),
                    label = "playerFavoriteTint"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .auroPressScale(favInteraction, pressedScale = 0.88f)
                        .size(44.dp)
                        .clip(AuroDs.shapes.pill)
                        .clickable(
                            interactionSource = favInteraction,
                            indication = null,
                            onClick = onFavoriteClick
                        )
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remover dos favoritos" else "Favoritar",
                        tint = favoriteTint,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                val s = favPulse.value
                                scaleX = s
                                scaleY = s
                            }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // Minimal seekbar + tabular timestamps (A5: A capsule expand + time highlight)
            val elapsedScaleState = animateFloatAsState(
                targetValue = if (isScrubbingSeekbar && !reduceMotion) 1.10f else 1f,
                animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 1.0f, stiffness = 440f),
                label = "seekElapsedScale"
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val t = ((controlsProgress() - 0.64f) / 0.34f).coerceIn(0f, 1f)
                        alpha = t
                        translationY = bottomInsetOffsetPx() + (1f - t) * 24.dp.toPx()
                    }
            ) {
                AuroDsPlayerProgressBar(
                    progress = progress,
                    onSeek = onSeek,
                    onScrubbingChange = { isScrubbingSeekbar = it },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = elapsedLabel,
                        style = AuroDs.typography.numeric.copy(
                            fontWeight = if (isScrubbingSeekbar) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = Color.White.copy(alpha = if (isScrubbingSeekbar) 1f else 0.68f),
                        modifier = Modifier.graphicsLayer {
                            val s = elapsedScaleState.value
                            scaleX = s
                            scaleY = s
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                    )
                    Text(
                        text = durationLabel,
                        style = AuroDs.typography.numeric,
                        color = Color.White.copy(alpha = 0.68f)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // 3+2 Organic Crystal Glass Deck
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val t = ((controlsProgress() - 0.68f) / 0.32f).coerceIn(0f, 1f)
                        alpha = t
                        translationY = bottomInsetOffsetPx() + (1f - t) * 28.dp.toPx()
                    }
            ) {
                // Row 1: 3 uniform organic crystal glass transport tiles
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DeckTile(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomEnd = 20.dp,
                        bottomStart = 20.dp,
                        backdropState = effectiveBackdropState,
                        glassSpec = glassSpec,
                        material = material,
                        reducedTransparency = reducedTransparency,
                        onClick = onPrevious,
                        modifier = Modifier
                            .weight(1f)
                            .height(100.dp)
                    ) {
                        AuroDsGlassIcon(
                            imageVector = Icons.Rounded.FastRewind,
                            contentDescription = "Anterior",
                            tint = Color.White,
                            iconSize = 26.dp,
                            shadowSpec = shadowSpec,
                            enableShadow = useGlassShadow
                        )
                    }
                    DeckTile(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomEnd = 20.dp,
                        bottomStart = 20.dp,
                        backdropState = effectiveBackdropState,
                        glassSpec = glassSpec,
                        material = material,
                        reducedTransparency = reducedTransparency,
                        onClick = onPlayPause,
                        modifier = Modifier
                            .weight(1f)
                            .height(100.dp)
                    ) {
                        AuroDsAnimatedPlayPauseIcon(
                            isPlaying = isPlaying,
                            tint = Color.White,
                            iconSize = 32.dp,
                            shadowSpec = shadowSpec,
                            enableShadow = useGlassShadow
                        )
                    }
                    DeckTile(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomEnd = 20.dp,
                        bottomStart = 20.dp,
                        backdropState = effectiveBackdropState,
                        glassSpec = glassSpec,
                        material = material,
                        reducedTransparency = reducedTransparency,
                        onClick = onNext,
                        modifier = Modifier
                            .weight(1f)
                            .height(100.dp)
                    ) {
                        AuroDsGlassIcon(
                            imageVector = Icons.Rounded.FastForward,
                            contentDescription = "Próxima",
                            tint = Color.White,
                            iconSize = 26.dp,
                            shadowSpec = shadowSpec,
                            enableShadow = useGlassShadow
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Row 2: 2 concentric asymmetric organic crystal glass pills (Letras | Fila)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DeckTile(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomEnd = 20.dp,
                        bottomStart = outerBottomRadius,
                        backdropState = effectiveBackdropState,
                        glassSpec = glassSpec,
                        material = material,
                        reducedTransparency = reducedTransparency,
                        onClick = onLyricsClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AuroDsGlassIcon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = null,
                                tint = material.labelTint,
                                iconSize = 17.dp,
                                shadowSpec = shadowSpec,
                                enableShadow = useGlassShadow
                            )
                            Spacer(Modifier.width(8.dp))
                            AuroDsGlassText(
                                text = "Letras",
                                style = AuroDs.typography.label,
                                color = material.labelTint,
                                shadowSpec = shadowSpec,
                                enableShadow = useGlassShadow
                            )
                        }
                    }
                    DeckTile(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomEnd = outerBottomRadius,
                        bottomStart = 20.dp,
                        backdropState = effectiveBackdropState,
                        glassSpec = glassSpec,
                        material = material,
                        reducedTransparency = reducedTransparency,
                        onClick = onQueueClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AuroDsGlassIcon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = null,
                                tint = material.labelTint,
                                iconSize = 19.dp,
                                shadowSpec = shadowSpec,
                                enableShadow = useGlassShadow
                            )
                            Spacer(Modifier.width(8.dp))
                            AuroDsGlassText(
                                text = "Fila",
                                style = AuroDs.typography.label,
                                color = material.labelTint,
                                shadowSpec = shadowSpec,
                                enableShadow = useGlassShadow
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeckTile(
    topStart: Dp,
    topEnd: Dp,
    bottomEnd: Dp,
    bottomStart: Dp,
    backdropState: AuroDsBackdropState?,
    glassSpec: AuroDsOrganicGlassSpec,
    material: AuroDsControlMaterial,
    reducedTransparency: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressBoost by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "deckTilePress"
    )

    val pressModifier = modifier.auroPressScale(
        interactionSource = interactionSource,
        pressedScale = material.pressedScale,
        pressedAlpha = 0.96f
    )

    val innerContent: @Composable () -> Unit = {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
        ) {
            if (pressBoost > 0.001f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = 0.08f * pressBoost }
                        .background(Color.White)
                )
            }
            content()
        }
    }

    if (backdropState != null) {
        AuroDsOrganicGlassBox(
            backdropState = backdropState,
            topStart = topStart,
            topEnd = topEnd,
            bottomEnd = bottomEnd,
            bottomStart = bottomStart,
            cornerSmoothing = 0.6f,
            spec = glassSpec,
            reducedTransparency = reducedTransparency,
            modifier = pressModifier
        ) {
            innerContent()
        }
    } else {
        val fallbackShape = remember(topStart, topEnd, bottomEnd, bottomStart) {
            ContinuousRoundedCornerShape(
                topStart = topStart,
                topEnd = topEnd,
                bottomEnd = bottomEnd,
                bottomStart = bottomStart,
                cornerSmoothing = 0.6f
            )
        }
        Box(
            modifier = pressModifier.auroStaticCrystalSurface(
                shape = fallbackShape,
                spec = glassSpec,
                reducedTransparency = reducedTransparency
            )
        ) {
            innerContent()
        }
    }
}

/**
 * A5: A — the seekbar swells into a capsule the instant the finger lands (frame 0),
 * the thumb dissolves, and edge hits give a single haptic tick.
 */
@Composable
fun AuroDsPlayerProgressBar(
    progress: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onScrubbingChange: (Boolean) -> Unit = {}
) {
    val clamped = progress.coerceIn(0f, 1f)
    val reduceMotion = rememberSystemReduceMotion()
    val haptics = LocalHapticFeedback.current
    val currentOnSeek by rememberUpdatedState(onSeek)
    val currentOnScrubbingChange by rememberUpdatedState(onScrubbingChange)
    var isScrubbing by remember { mutableStateOf(false) }
    val capsuleSpec = if (reduceMotion) snap<Float>() else spring(dampingRatio = 1.0f, stiffness = 480f)
    val trackDpState = animateFloatAsState(
        targetValue = if (isScrubbing) 7f else 3f,
        animationSpec = capsuleSpec,
        label = "seekTrackThickness"
    )
    val thumbDpState = animateFloatAsState(
        targetValue = if (isScrubbing) 0f else 5.5f,
        animationSpec = capsuleSpec,
        label = "seekThumbRadius"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(44.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (size.width <= 0) return@awaitEachGesture
                    fun fractionOf(x: Float) = (x / size.width.toFloat()).coerceIn(0f, 1f)
                    var lastEdge = -1
                    fun seekTo(x: Float) {
                        val f = fractionOf(x)
                        currentOnSeek(f)
                        val edge = when {
                            f <= 0f -> 0
                            f >= 1f -> 1
                            else -> -1
                        }
                        if (edge != -1 && edge != lastEdge) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        lastEdge = edge
                    }
                    isScrubbing = true
                    currentOnScrubbingChange(true)
                    down.consume()
                    seekTo(down.position.x)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            if (change.positionChange() != Offset.Zero) {
                                change.consume()
                                seekTo(change.position.x)
                            }
                        }
                    } finally {
                        isScrubbing = false
                        currentOnScrubbingChange(false)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val trackH = trackDpState.value.dp.toPx()
            val thumbDp = thumbDpState.value
            val centerY = size.height * 0.5f
            val activeX = (size.width * clamped).coerceIn(0f, size.width)
            val radius = CornerRadius(trackH / 2f, trackH / 2f)
            val top = centerY - trackH / 2f

            drawRoundRect(
                color = Color.White.copy(alpha = 0.24f),
                topLeft = Offset(0f, top),
                size = Size(size.width, trackH),
                cornerRadius = radius
            )
            if (activeX > 0f) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.94f),
                    topLeft = Offset(0f, top),
                    size = Size(activeX.coerceAtLeast(trackH), trackH),
                    cornerRadius = radius
                )
            }
            if (thumbDp > 0.2f) {
                drawCircle(
                    color = Color.White,
                    radius = thumbDp.dp.toPx(),
                    center = Offset(activeX, centerY)
                )
            }
        }
    }
}
