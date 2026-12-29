package com.lucas.auro.designsystem.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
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
import com.lucas.auro.designsystem.shape.ContinuousRoundedCornerShape
import com.lucas.auro.designsystem.theme.AuroDs
import com.lucas.auro.designsystem.theme.AuroDsAlbumAccent

@Immutable
data class AuroDsLyricLine(
    val id: String,
    val timestampMs: Long,
    val text: String
)

/**
 * Full-screen synchronized `.lrc` lyrics view over the animated Player backdrop (Etapa 4 — Option 4A):
 * - Mini top header with flush artwork, title, artist, and collapse chevron.
 * - Soft vertical edge fade masking past and upcoming lines while the active line stands out in bold white.
 * - Smooth `LaunchedEffect` auto-scroll on line change + tap-to-seek on any line.
 * - Compact bottom transport bar with seekbar, tabular timestamps, and return-to-cover button.
 */
@Composable
fun AuroDsLyricsScreen(
    title: String,
    artist: String,
    lines: List<AuroDsLyricLine>,
    activeLineIndex: Int,
    progress: Float,
    elapsedLabel: String,
    durationLabel: String,
    isPlaying: Boolean,
    albumAccent: AuroDsAlbumAccent = AuroDs.albumAccent,
    animateBackdrop: Boolean = true,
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

    LaunchedEffect(activeLineIndex, lines.size) {
        if (lines.isNotEmpty() && activeLineIndex in lines.indices) {
            listState.animateScrollToItem(
                index = activeLineIndex.coerceAtLeast(0),
                scrollOffset = -120
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Live atmospheric Player backdrop (reused with showHeroArtwork = false)
        AuroDsPlayerBackdrop(
            albumAccent = albumAccent,
            animateBackdrop = animateBackdrop,
            showHeroArtwork = false,
            artwork = artwork
        )

        // Subtle calming dark veil preserving album glow behind bright lyric typography
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val veil = Brush.verticalGradient(
                        0.00f to Color.Black.copy(alpha = 0.24f),
                        0.50f to Color.Black.copy(alpha = 0.16f),
                        1.00f to Color.Black.copy(alpha = 0.34f)
                    )
                    onDrawBehind { drawRect(veil) }
                }
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // 2. Top mini track header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 10.dp, top = 8.dp, bottom = 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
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
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(AuroDs.shapes.pill)
                        .clickable(onClick = onClose)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Voltar ao player",
                        tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            // 3. Synchronized lyrics list with top/bottom edge fade
            if (lines.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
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
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithCache {
                            val fadeMask = Brush.verticalGradient(
                                0.00f to Color.Transparent,
                                0.10f to Color.White,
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
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        contentPadding = PaddingValues(
                            start = 24.dp,
                            end = 24.dp,
                            top = 48.dp,
                            bottom = 140.dp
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
                                isPast -> 0.34f
                                else -> 0.46f
                            }
                            val targetScale = when {
                                isActive -> 1f
                                isPast -> 0.96f
                                else -> 0.97f
                            }
                            val animatedAlpha by animateFloatAsState(
                                targetValue = targetAlpha,
                                animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
                                label = "lyricAlpha"
                            )
                            val animatedScale by animateFloatAsState(
                                targetValue = targetScale,
                                animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
                                label = "lyricScale"
                            )

                            Text(
                                text = line.text,
                                style = AuroDs.typography.display.copy(
                                    fontSize = 26.sp,
                                    lineHeight = 33.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                                    letterSpacing = (-0.4).sp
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
                                    .clip(AuroDs.shapes.small)
                                    .clickable { onLineClick(line) }
                                    .padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // 4. Compact bottom transport bar + "Capa" return button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 6.dp, bottom = 14.dp)
            ) {
                AuroDsPlayerProgressBar(
                    progress = progress,
                    onSeek = onSeek,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(3.dp))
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
                Spacer(Modifier.height(12.dp))

                val tileShape = remember { ContinuousRoundedCornerShape(18.dp, 0.6f) }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(tileShape)
                            .background(AuroDs.controlMaterial.restingFill)
                            .clickable(onClick = onPrevious)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FastRewind,
                            contentDescription = "Anterior",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(tileShape)
                            .background(AuroDs.controlMaterial.restingFill)
                            .clickable(onClick = onPlayPause)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pausar" else "Reproduzir",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(tileShape)
                            .background(AuroDs.controlMaterial.restingFill)
                            .clickable(onClick = onNext)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FastForward,
                            contentDescription = "Próxima",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(54.dp)
                            .clip(tileShape)
                            .background(Color.White.copy(alpha = 0.22f))
                            .clickable(onClick = onClose)
                            .padding(horizontal = 18.dp)
                    ) {
                        Text(
                            text = "Capa",
                            style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
