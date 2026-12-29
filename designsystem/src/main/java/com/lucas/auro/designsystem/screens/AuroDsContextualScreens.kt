package com.lucas.auro.designsystem.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucas.auro.designsystem.player.AuroDsPlayerHeroMelt
import com.lucas.auro.designsystem.shape.ContinuousRoundedCornerShape
import com.lucas.auro.designsystem.theme.AuroDs
import com.lucas.auro.designsystem.theme.AuroDsAlbumAccent

@Immutable
data class AuroDsAlbumTrack(
    val id: String,
    val trackNumber: Int,
    val title: String,
    val artist: String,
    val durationLabel: String,
    val isExplicit: Boolean = false
)

@Immutable
data class AuroDsArtistAlbumItem(
    val id: String,
    val title: String,
    val year: String,
    val albumIndex: Int
)

/**
 * Contextual Album screen (Etapa 4 — Options 1A + 2B):
 * - Full-bleed Progressive Blur hero dissolving into a continuous deep album-tinted canvas.
 * - Editorial header with Play/Shuffle primary actions and Favorite toggle.
 * - Tabular track numbers & durations (`tnum`) with collapsing floating top bar.
 */
@Composable
fun AuroDsAlbumScreen(
    title: String,
    artist: String,
    year: String,
    summaryLabel: String,
    footerLabel: String,
    tracks: List<AuroDsAlbumTrack>,
    activeTrackId: String?,
    isFavorite: Boolean,
    albumAccent: AuroDsAlbumAccent,
    onBack: () -> Unit,
    onArtistClick: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onFavoriteClick: () -> Unit,
    onMenuClick: () -> Unit,
    onTrackClick: (AuroDsAlbumTrack) -> Unit,
    onTrackMenuClick: (AuroDsAlbumTrack) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    artwork: @Composable () -> Unit
) {
    val deepBase = albumAccent.deepBackdrop

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Continuous deep album-tinted atmospheric background (2B)
        DeepContextualCanvas(albumAccent = albumAccent)

        // 2. Scrollable hero + editorial tracklist flowing behind Mini Player & Bottom Bar
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 168.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "album_hero", contentType = "hero") {
                ProgressiveHeroHeader(
                    height = 408.dp,
                    eyebrow = "ÁLBUM · $year",
                    title = title,
                    subtitle = "$artist · $summaryLabel",
                    onSubtitleClick = onArtistClick,
                    albumAccent = albumAccent,
                    listState = listState,
                    onPlay = onPlayAll,
                    onShuffle = onShuffle,
                    trailingIcon = {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(ContinuousRoundedCornerShape(16.dp, 0.6f))
                                .background(AuroDs.controlMaterial.restingFill)
                                .clickable(onClick = onFavoriteClick)
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (isFavorite) "Remover dos favoritos" else "Favoritar álbum",
                                tint = if (isFavorite) albumAccent.vibrant else Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    },
                    artwork = artwork
                )
            }

            itemsIndexed(
                items = tracks,
                key = { _, item -> item.id },
                contentType = { _, _ -> "album_track" }
            ) { idx, track ->
                val isActive = track.id == activeTrackId
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = AuroDs.spacing.trackRowHeight)
                            .clickable { onTrackClick(track) }
                            .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.width(28.dp)
                        ) {
                            if (isActive) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = "Tocando",
                                    tint = albumAccent.vibrant,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = "%02d".format(track.trackNumber),
                                    style = AuroDs.typography.numeric.copy(
                                        fontSize = 13.sp,
                                        color = Color.White.copy(alpha = 0.50f)
                                    )
                                )
                            }
                        }

                        Spacer(Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = AuroDs.typography.label.copy(
                                    fontSize = 15.sp,
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (isActive) albumAccent.vibrant else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (track.isExplicit) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .padding(end = 6.dp)
                                            .size(14.dp)
                                            .clip(ContinuousRoundedCornerShape(3.dp, 0.4f))
                                            .background(Color.White.copy(alpha = 0.20f))
                                    ) {
                                        Text(
                                            text = "E",
                                            style = AuroDs.typography.caption.copy(
                                                fontSize = 9.sp,
                                                lineHeight = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = Color.White.copy(alpha = 0.88f)
                                        )
                                    }
                                }
                                Text(
                                    text = track.artist,
                                    style = AuroDs.typography.caption,
                                    color = Color.White.copy(alpha = 0.62f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        Text(
                            text = track.durationLabel,
                            style = AuroDs.typography.numeric,
                            color = if (isActive) albumAccent.vibrant else Color.White.copy(alpha = 0.54f)
                        )

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(AuroDs.shapes.pill)
                                .clickable { onTrackMenuClick(track) }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Opções de ${track.title}",
                                tint = Color.White.copy(alpha = 0.62f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (idx < tracks.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 54.dp, end = 16.dp)
                                .height(0.5.dp)
                                .background(Color.White.copy(alpha = 0.06f))
                        )
                    }
                }
            }

            item(key = "album_footer", contentType = "footer") {
                Text(
                    text = footerLabel,
                    style = AuroDs.typography.numeric.copy(
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.46f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp)
                )
            }
        }

        // 3. Collapsing floating top bar (alpha strictly inside graphicsLayer)
        CollapsingFloatingTopBar(
            title = title,
            deepBase = deepBase,
            listState = listState,
            onBack = onBack,
            onMenuClick = onMenuClick
        )
    }
}

/**
 * Contextual Artist screen (Etapa 4 — Options 1A + 2B):
 * - Full-bleed Progressive Blur hero dissolving into a continuous deep tinted canvas.
 * - "Populares" tracklist + horizontal square "Álbuns" carousel.
 */
@Composable
fun AuroDsArtistScreen(
    name: String,
    subtitle: String,
    popularTracks: List<AuroDsAlbumTrack>,
    albums: List<AuroDsArtistAlbumItem>,
    activeTrackId: String?,
    albumAccent: AuroDsAlbumAccent,
    onBack: () -> Unit,
    onPlayPopular: () -> Unit,
    onShuffle: () -> Unit,
    onMenuClick: () -> Unit,
    onTrackClick: (AuroDsAlbumTrack) -> Unit,
    onTrackMenuClick: (AuroDsAlbumTrack) -> Unit,
    onAlbumClick: (AuroDsArtistAlbumItem) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    heroArtwork: @Composable () -> Unit,
    trackArtwork: @Composable (AuroDsAlbumTrack) -> Unit,
    albumTileArtwork: @Composable (AuroDsArtistAlbumItem) -> Unit
) {
    val deepBase = albumAccent.deepBackdrop

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Continuous deep tinted canvas (2B)
        DeepContextualCanvas(albumAccent = albumAccent)

        // 2. Scrollable hero, popular tracks & albums carousel
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 168.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "artist_hero", contentType = "hero") {
                ProgressiveHeroHeader(
                    height = 384.dp,
                    eyebrow = "ARTISTA · ${albums.size} ${if (albums.size == 1) "ÁLBUM" else "ÁLBUNS"}",
                    title = name,
                    subtitle = subtitle,
                    onSubtitleClick = null,
                    albumAccent = albumAccent,
                    listState = listState,
                    onPlay = onPlayPopular,
                    onShuffle = onShuffle,
                    trailingIcon = {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(ContinuousRoundedCornerShape(16.dp, 0.6f))
                                .background(AuroDs.controlMaterial.restingFill)
                                .clickable(onClick = onMenuClick)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Mais opções do artista",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    },
                    artwork = heroArtwork
                )
            }

            item(key = "popular_header", contentType = "section_header") {
                Text(
                    text = "Populares",
                    style = AuroDs.typography.title,
                    color = Color.White,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)
                )
            }

            itemsIndexed(
                items = popularTracks,
                key = { _, item -> item.id },
                contentType = { _, _ -> "popular_track" }
            ) { idx, track ->
                val isActive = track.id == activeTrackId
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = AuroDs.spacing.trackRowHeight)
                            .clickable { onTrackClick(track) }
                            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(AuroDs.spacing.trackThumbSize)
                                .clip(AuroDs.shapes.artwork)
                        ) {
                            trackArtwork(track)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = AuroDs.typography.label.copy(
                                    fontSize = 15.sp,
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (isActive) albumAccent.vibrant else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = track.artist,
                                style = AuroDs.typography.caption,
                                color = Color.White.copy(alpha = 0.62f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = track.durationLabel,
                            style = AuroDs.typography.numeric,
                            color = if (isActive) albumAccent.vibrant else Color.White.copy(alpha = 0.54f)
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(AuroDs.shapes.pill)
                                .clickable { onTrackMenuClick(track) }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Opções de ${track.title}",
                                tint = Color.White.copy(alpha = 0.62f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (idx < popularTracks.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 72.dp, end = 16.dp)
                                .height(0.5.dp)
                                .background(Color.White.copy(alpha = 0.06f))
                        )
                    }
                }
            }

            item(key = "albums_header", contentType = "section_header") {
                Text(
                    text = "Álbuns",
                    style = AuroDs.typography.title,
                    color = Color.White,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 12.dp)
                )
            }

            item(key = "albums_carousel", contentType = "carousel") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(
                        items = albums,
                        key = { it.id },
                        contentType = { "artist_album" }
                    ) { album ->
                        Column(
                            modifier = Modifier
                                .width(152.dp)
                                .clickable { onAlbumClick(album) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(152.dp)
                                    .clip(AuroDs.shapes.artwork)
                            ) {
                                albumTileArtwork(album)
                            }
                            Spacer(Modifier.height(7.dp))
                            Text(
                                text = album.title,
                                style = AuroDs.typography.label.copy(fontWeight = FontWeight.Medium),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = album.year,
                                style = AuroDs.typography.numeric,
                                color = Color.White.copy(alpha = 0.56f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 3. Collapsing floating top bar
        CollapsingFloatingTopBar(
            title = name,
            deepBase = deepBase,
            listState = listState,
            onBack = onBack,
            onMenuClick = onMenuClick
        )
    }
}

@Composable
private fun DeepContextualCanvas(albumAccent: AuroDsAlbumAccent) {
    val deepBase = albumAccent.deepBackdrop
    val upperTint = lerp(albumAccent.dominant, deepBase, 0.35f)
    val floorTint = lerp(deepBase, Color.Black, 0.28f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(deepBase)
            .drawWithCache {
                val vertical = Brush.verticalGradient(
                    0.00f to upperTint,
                    0.46f to deepBase,
                    0.82f to deepBase,
                    1.00f to floorTint
                )
                val radial = Brush.radialGradient(
                    colors = listOf(
                        albumAccent.dominant.copy(alpha = 0.28f),
                        albumAccent.dominant.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.50f, size.height * 0.28f),
                    radius = size.maxDimension * 0.65f
                )
                onDrawBehind {
                    drawRect(vertical)
                    drawRect(radial)
                }
            }
    )
}

@Composable
private fun ProgressiveHeroHeader(
    height: Dp,
    eyebrow: String,
    title: String,
    subtitle: String,
    onSubtitleClick: (() -> Unit)?,
    albumAccent: AuroDsAlbumAccent,
    listState: LazyListState,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    trailingIcon: @Composable () -> Unit,
    artwork: @Composable () -> Unit
) {
    val deepBase = albumAccent.deepBackdrop
    val actionShape = remember { ContinuousRoundedCornerShape(16.dp, 0.6f) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clipToBounds()
    ) {
        // Scroll-linked parallax hero artwork read strictly inside graphicsLayer
        AuroDsPlayerHeroMelt(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val scroll = if (listState.firstVisibleItemIndex == 0) {
                        listState.firstVisibleItemScrollOffset.toFloat()
                    } else {
                        1200f
                    }
                    translationY = scroll * 0.22f
                },
            artwork = artwork
        )

        // Top veil for floating icons & bottom atmospheric melt veil
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val topVeil = Brush.verticalGradient(
                        0.00f to deepBase.copy(alpha = 0.46f),
                        0.18f to deepBase.copy(alpha = 0.14f),
                        0.32f to Color.Transparent
                    )
                    val bottomMelt = Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.40f to Color.Transparent,
                        0.66f to deepBase.copy(alpha = 0.42f),
                        0.84f to deepBase.copy(alpha = 0.78f),
                        1.00f to deepBase
                    )
                    onDrawBehind {
                        drawRect(topVeil)
                        drawRect(bottomMelt)
                    }
                }
        )

        // Editorial metadata + action row anchored over melted lower zone
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            Text(
                text = eyebrow,
                style = AuroDs.typography.numeric.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = Color.White.copy(alpha = 0.76f)
                )
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                style = AuroDs.typography.display,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = AuroDs.typography.numeric.copy(
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.78f)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (onSubtitleClick != null) {
                    Modifier
                        .clip(AuroDs.shapes.small)
                        .clickable(onClick = onSubtitleClick)
                        .padding(vertical = 2.dp)
                } else {
                    Modifier
                }
            )
            Spacer(Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(actionShape)
                        .background(Color.White)
                        .clickable(onClick = onPlay)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Reproduzir",
                        style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.Black
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(actionShape)
                        .background(AuroDs.controlMaterial.restingFill)
                        .clickable(onClick = onShuffle)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Aleatório",
                        style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                }

                trailingIcon()
            }
        }
    }
}

@Composable
private fun CollapsingFloatingTopBar(
    title: String,
    deepBase: Color,
    listState: LazyListState,
    onBack: () -> Unit,
    onMenuClick: () -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        // Fading deep tinted background bar (read strictly inside graphicsLayer)
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    val scroll = if (listState.firstVisibleItemIndex == 0) {
                        listState.firstVisibleItemScrollOffset.toFloat()
                    } else {
                        600f
                    }
                    alpha = ((scroll - 160f) / 140f).coerceIn(0f, 0.94f)
                }
                .background(deepBase)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(AuroDs.shapes.pill)
                    .background(Color.Black.copy(alpha = 0.28f))
                    .clickable(onClick = onBack)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Voltar",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            Text(
                text = title,
                style = AuroDs.typography.title.copy(fontSize = 16.sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp)
                    .graphicsLayer {
                        val scroll = if (listState.firstVisibleItemIndex == 0) {
                            listState.firstVisibleItemScrollOffset.toFloat()
                        } else {
                            600f
                        }
                        alpha = ((scroll - 190f) / 130f).coerceIn(0f, 1f)
                    }
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(AuroDs.shapes.pill)
                    .background(Color.Black.copy(alpha = 0.28f))
                    .clickable(onClick = onMenuClick)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Opções",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
