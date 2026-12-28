package com.lucas.auro.designsystem.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lucas.auro.designsystem.theme.AuroDs

/**
 * Balanced-density track list row (60.dp height, 44.dp square artwork, tabular duration).
 */
@Composable
fun AuroDsTrackRow(
    title: String,
    artist: String,
    duration: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    artwork: @Composable () -> Unit
) {
    val spacing = AuroDs.spacing
    val titleColor = if (isActive) AuroDs.albumAccent.vibrant else AuroDs.colors.textPrimary

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(spacing.trackRowHeight)
            .clickable(onClick = onClick)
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
            Text(
                text = title,
                style = AuroDs.typography.label,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
            color = if (isActive) AuroDs.albumAccent.vibrant else AuroDs.colors.textTertiary
        )
    }
}

/**
 * Square 1:1 album cover tile for Balanced-Density 2-column grids.
 */
@Composable
fun AuroDsAlbumGridTile(
    title: String,
    artist: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    artwork: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(AuroDs.shapes.artwork)
                .then(
                    if (isSelected) {
                        Modifier.border(2.dp, AuroDs.albumAccent.vibrant, AuroDs.shapes.artwork)
                    } else {
                        Modifier
                    }
                )
        ) {
            artwork()
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = title,
            style = AuroDs.typography.label,
            color = if (isSelected) AuroDs.albumAccent.vibrant else AuroDs.colors.textPrimary,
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
