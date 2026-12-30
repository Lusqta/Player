package com.lucas.auro.designsystem.player

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lucas.auro.designsystem.glass.AuroDsBackdropState
import com.lucas.auro.designsystem.glass.AuroDsGlassIcon
import com.lucas.auro.designsystem.glass.AuroDsGlassShadowSpec
import com.lucas.auro.designsystem.glass.AuroDsGlassText
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassBox
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.shape.concentricCornerRadius
import com.lucas.auro.designsystem.shape.rememberAuroDeviceCornerRadius
import com.lucas.auro.designsystem.theme.AuroDs

/**
 * Floating concentric Mini Player over live scrolling content using [AuroDsOrganicGlassBox].
 * - Flush 1:1 album artwork (64.dp) clipped strictly by the container's left squircle corners.
 * - Pure neutral/obsidian organic crystal glass matching the user-calibrated crystal preset.
 * - Realistic two-layer shadow protects text & icons when bright covers glide behind.
 * - Only 2 clean trailing controls (Play/Pause & Next) without surrounding circles.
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
    onClick: () -> Unit = {},
    onPlayPause: () -> Unit = {},
    onNext: () -> Unit = {},
    modifier: Modifier = Modifier,
    artwork: @Composable () -> Unit
) {
    val screenRadius = rememberAuroDeviceCornerRadius()
    val cornerRadius = concentricCornerRadius(screenRadius, horizontalMargin, minRadius = 18.dp)
    val useGlassShadow = !reducedTransparency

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
                .clickable(onClick = onClick)
        ) {
            // Flush 1:1 artwork occupying 100% height with zero left/top/bottom padding
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .graphicsLayer { alpha = artworkAlpha() }
            ) {
                artwork()
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                AuroDsGlassText(
                    text = title,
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
                    text = artist,
                    style = AuroDs.typography.caption.copy(fontWeight = FontWeight.Medium),
                    color = Color(0xFFE6E6EC),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    shadowSpec = shadowSpec,
                    enableShadow = useGlassShadow
                )
            }

            // 2 clean controls without surrounding circles (44.dp touch targets)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(AuroDs.shapes.pill)
                    .clickable(onClick = onPlayPause)
            ) {
                AuroDsGlassIcon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pausar" else "Reproduzir",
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
