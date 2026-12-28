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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lucas.auro.designsystem.glass.AuroDsBackdropState
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassBox
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.shape.concentricCornerRadius
import com.lucas.auro.designsystem.shape.rememberAuroDeviceCornerRadius
import com.lucas.auro.designsystem.theme.AuroDs

/**
 * Floating concentric Mini Player over live scrolling content using [AuroDsOrganicGlassBox].
 * - Flush 1:1 album artwork (64.dp) clipped strictly by the container's left squircle corners.
 * - Pure neutral/obsidian organic crystal glass matching the reference video physics.
 * - Subtle text shadow protects legibility when bright light orbs or white covers glide behind.
 * - Only 2 clean trailing controls (Play/Pause & Next) without surrounding circles.
 */
@Composable
fun AuroDsMiniPlayer(
    title: String,
    artist: String,
    isPlaying: Boolean,
    backdropState: AuroDsBackdropState,
    glassSpec: AuroDsOrganicGlassSpec = AuroDsOrganicGlassSpec.Crystal,
    horizontalMargin: Dp = AuroDs.spacing.itemGap,
    onClick: () -> Unit = {},
    onPlayPause: () -> Unit = {},
    onNext: () -> Unit = {},
    modifier: Modifier = Modifier,
    artwork: @Composable () -> Unit
) {
    val screenRadius = rememberAuroDeviceCornerRadius()
    val cornerRadius = concentricCornerRadius(screenRadius, horizontalMargin, minRadius = 18.dp)
    val labelShadow = Shadow(
        color = Color.Black.copy(alpha = 0.32f),
        offset = Offset(0f, 1f),
        blurRadius = 6f
    )

    AuroDsOrganicGlassBox(
        backdropState = backdropState,
        cornerRadius = cornerRadius,
        spec = glassSpec,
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
            Box(modifier = Modifier.size(64.dp)) {
                artwork()
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = title,
                    style = AuroDs.typography.label.copy(shadow = labelShadow),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = artist,
                    style = AuroDs.typography.caption.copy(shadow = labelShadow),
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pausar" else "Reproduzir",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(AuroDs.shapes.pill)
                    .clickable(onClick = onNext)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Próxima",
                    tint = Color.White.copy(alpha = 0.94f),
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
        }
    }
}
