package com.lucas.auro.designsystem.player

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucas.auro.designsystem.components.auroPressScale
import com.lucas.auro.designsystem.theme.AuroDs
import com.lucas.auro.designsystem.theme.AuroDsAlbumAccent

@Immutable
data class AuroDsLyricLine(
    val id: String,
    val timestampMs: Long,
    val text: String
)

/**
 * Minimal editorial full-screen synchronized `.lrc` lyrics view (Etapa 4 — refined):
 * - Top bar only: artwork + title/artist, circular Play/Pause button, and collapse chevron.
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
    onLineClick: (AuroDsLyricLine) -> Unit = {},
    onSeek: (Float) -> Unit = {},
    onPrevious: () -> Unit = {},
    onPlayPause: () -> Unit = {},
    onNext: () -> Unit = {},
    onClose: () -> Unit = {},
    modifier: Modifier = Modifier,
    artwork: @Composable () -> Unit
) {
    val listState = rememberLazyListState()
    val reduceMotion = rememberSystemReduceMotion()
    val disableBlur = reduceMotion || reducedTransparency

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

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Live atmospheric Player backdrop (reused with showHeroArtwork = false)
        AuroDsPlayerBackdrop(
            albumAccent = albumAccent,
            animateBackdrop = animateBackdrop && !reduceMotion,
            showHeroArtwork = false,
            reducedTransparency = reducedTransparency,
            artwork = artwork
        )

        // Subtle calming dark veil preserving album glow behind bright lyric typography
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

        Column(modifier = Modifier.fillMaxSize()) {
            // 2. Clean top bar: track header + circular Play/Pause + collapse chevron
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(AuroDs.shapes.small)
                        .clickable(onClick = onClose)
                        .padding(end = 8.dp, top = 2.dp, bottom = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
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
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = artist,
                            style = AuroDs.typography.caption.copy(fontSize = 13.sp),
                            color = Color.White.copy(alpha = 0.70f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val playInteraction = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .auroPressScale(playInteraction, pressedScale = 0.92f)
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable(
                            interactionSource = playInteraction,
                            indication = null,
                            onClick = onPlayPause
                        )
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pausar" else "Reproduzir",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(Modifier.width(6.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Voltar ao player",
                        tint = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier.size(26.dp)
                    )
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
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(44.dp)
                            .clip(AuroDs.shapes.pill)
                            .background(AuroDs.controlMaterial.restingFill)
                            .clickable(onClick = onClose)
                            .padding(horizontal = 20.dp)
                    ) {
                        Text(
                            text = "Voltar ao player",
                            style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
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
