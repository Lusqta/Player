package com.lucas.auro.designsystem.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
 * - 3-column metadata row (menu | centered title & artist | favorite).
 * - Thin minimalist seekbar with tabular timestamps (`tnum`).
 * - Neutral translucent 3+2 control deck (final glass texture will be styled separately).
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

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Edge-to-edge Progressive Blur backdrop
        if (showBackdrop) {
            AuroDsPlayerBackdrop(
                albumAccent = albumAccent,
                animateBackdrop = animateBackdrop,
                artwork = artwork
            )
        }

        // 2. Minimal top-left collapse chevron respecting status bar inset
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
                .size(48.dp)
                .clip(AuroDs.shapes.pill)
                .clickable(onClick = onCollapse)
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
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(AuroDs.shapes.pill)
                        .clickable(onClick = onMenuClick)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Opções",
                        tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = title,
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
                        text = artist,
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

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(AuroDs.shapes.pill)
                        .clickable(onClick = onFavoriteClick)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favoritar",
                        tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(34.dp))

            // Minimal seekbar + tabular timestamps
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
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = elapsedLabel,
                        style = AuroDs.typography.numeric,
                        color = Color.White.copy(alpha = 0.68f)
                    )
                    Text(
                        text = durationLabel,
                        style = AuroDs.typography.numeric,
                        color = Color.White.copy(alpha = 0.68f)
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // 3+2 Deck container
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val t = ((controlsProgress() - 0.68f) / 0.32f).coerceIn(0f, 1f)
                        alpha = t
                        translationY = bottomInsetOffsetPx() + (1f - t) * 28.dp.toPx()
                    }
            ) {
                // Row 1: 3 large transport tiles (Flat Translucent — Opção 4)
                val transportShape = ContinuousRoundedCornerShape(size = 20.dp, cornerSmoothing = 0.6f)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DeckTile(
                        shape = transportShape,
                        material = material,
                        onClick = onPrevious,
                        modifier = Modifier
                            .weight(1f)
                            .height(100.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FastRewind,
                            contentDescription = "Anterior",
                            tint = material.iconTint,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    DeckTile(
                        shape = transportShape,
                        material = material,
                        onClick = onPlayPause,
                        modifier = Modifier
                            .weight(1f)
                            .height(100.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pausar" else "Reproduzir",
                            tint = material.iconTint,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    DeckTile(
                        shape = transportShape,
                        material = material,
                        onClick = onNext,
                        modifier = Modifier
                            .weight(1f)
                            .height(100.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FastForward,
                            contentDescription = "Próxima",
                            tint = material.iconTint,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Row 2: 2 concentric lower pills (Letras | Fila)
                val lyricsShape = ContinuousRoundedCornerShape(
                    topStart = 20.dp,
                    topEnd = 20.dp,
                    bottomEnd = 20.dp,
                    bottomStart = outerBottomRadius,
                    cornerSmoothing = 0.6f
                )
                val queueShape = ContinuousRoundedCornerShape(
                    topStart = 20.dp,
                    topEnd = 20.dp,
                    bottomEnd = outerBottomRadius,
                    bottomStart = 20.dp,
                    cornerSmoothing = 0.6f
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DeckTile(
                        shape = lyricsShape,
                        material = material,
                        onClick = onLyricsClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = null,
                                tint = material.labelTint,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Letras",
                                style = AuroDs.typography.label,
                                color = material.labelTint
                            )
                        }
                    }
                    DeckTile(
                        shape = queueShape,
                        material = material,
                        onClick = onQueueClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = null,
                                tint = material.labelTint,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Fila",
                                style = AuroDs.typography.label,
                                color = material.labelTint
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
    shape: Shape,
    material: AuroDsControlMaterial,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) material.pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "deckTileScale"
    )
    val fillColor by animateColorAsState(
        targetValue = if (isPressed) material.pressedFill else material.restingFill,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "deckTileFill"
    )

    // Modifier order: graphicsLayer scale -> clip -> drawBehind fill -> clickable hit target
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .drawBehind {
                drawRect(fillColor)
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        content()
    }
}

@Composable
fun AuroDsPlayerProgressBar(
    progress: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(24.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (size.width > 0) {
                        onSeek((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    if (size.width > 0) {
                        onSeek((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 3.dp.toPx()
            val thumbRadius = 5.5.dp.toPx()
            val centerY = size.height * 0.5f
            val startX = 0f
            val endX = size.width
            val activeX = (startX + (endX - startX) * clamped).coerceIn(startX, endX)

            drawLine(
                color = Color.White.copy(alpha = 0.24f),
                start = Offset(startX, centerY),
                end = Offset(endX, centerY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
            if (activeX > startX) {
                drawLine(
                    color = Color.White.copy(alpha = 0.94f),
                    start = Offset(startX, centerY),
                    end = Offset(activeX, centerY),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }
            drawCircle(
                color = Color.White,
                radius = thumbRadius,
                center = Offset(activeX, centerY)
            )
        }
    }
}
