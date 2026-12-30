package com.lucas.auro.designsystem.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lucas.auro.designsystem.theme.AuroDs

/**
 * Balanced-density track list row (60.dp height, 44.dp square artwork, tabular duration).
 * Shows an inline audio-bars indicator when [isActive] is true so state never relies on color alone.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AuroDsTrackRow(
    title: String,
    artist: String,
    duration: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    useAccentColor: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    artwork: @Composable () -> Unit
) {
    val spacing = AuroDs.spacing
    val haptic = LocalHapticFeedback.current
    val activeTint = if (useAccentColor) AuroDs.albumAccent.vibrant else AuroDs.colors.textPrimary
    val titleColor = if (isActive) activeTint else AuroDs.colors.textPrimary

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(spacing.trackRowHeight)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick?.let { handler ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        handler()
                    }
                }
            )
            .padding(horizontal = spacing.screenHorizontal)
    ) {
        Box(
            modifier = Modifier
                .size(spacing.trackThumbSize)
                .clip(AuroDs.shapes.artwork)
        ) {
            artwork()
        }

        Spacer(Modifier.width(spacing.itemGap))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isActive) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Tocando",
                        tint = activeTint,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(15.dp)
                    )
                }
                Text(
                    text = title,
                    style = AuroDs.typography.label.copy(
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = artist,
                style = AuroDs.typography.caption,
                color = AuroDs.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(spacing.itemGap))

        Text(
            text = duration,
            style = AuroDs.typography.numeric,
            color = if (isActive) activeTint else AuroDs.colors.textTertiary
        )
    }
}

/**
 * Square 1:1 album cover tile for Balanced-Density 2-column grids.
 * Stays strictly monochrome in neutral browsing views (#3) with a subtle dark playing pill on active covers.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AuroDsAlbumGridTile(
    title: String,
    artist: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    artwork: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = modifier
            .auroPressScale(interactionSource, pressedScale = 0.97f, pressedAlpha = 0.92f)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick?.let { handler ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        handler()
                    }
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(AuroDs.shapes.artwork)
        ) {
            artwork()
            if (isSelected) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.72f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Tocando agora",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = title,
            style = AuroDs.typography.label.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = AuroDs.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = artist,
            style = AuroDs.typography.caption,
            color = AuroDs.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
