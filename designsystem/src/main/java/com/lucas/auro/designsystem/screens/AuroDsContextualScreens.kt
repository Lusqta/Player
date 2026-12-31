package com.lucas.auro.designsystem.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucas.auro.designsystem.components.AuroDsLiveEqualizerBars
import com.lucas.auro.designsystem.components.AuroDsRowSwipeAction
import com.lucas.auro.designsystem.components.rememberAnimatedAlbumAccent
import com.lucas.auro.designsystem.components.rememberAuroFavoritePulse
import com.lucas.auro.designsystem.components.AuroDsSwipeableTrackRow
import com.lucas.auro.designsystem.components.auroPressScale
import com.lucas.auro.designsystem.glass.AuroDsBackdropState
import com.lucas.auro.designsystem.glass.AuroDsGlassIcon
import com.lucas.auro.designsystem.glass.AuroDsGlassShadowSpec
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassBox
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.glass.auroBackdropSource
import com.lucas.auro.designsystem.glass.auroStaticCrystalSurface
import com.lucas.auro.designsystem.glass.rememberAuroBackdropState
import com.lucas.auro.designsystem.player.AuroDsArtistHeroMelt
import com.lucas.auro.designsystem.player.rememberSystemReduceMotion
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
    val isExplicit: Boolean = false,
    val albumTitle: String = ""
)

@Immutable
data class AuroDsArtistAlbumItem(
    val id: String,
    val title: String,
    val year: String,
    val albumIndex: Int
)

/**
 * Contextual Album screen (Etapa 4 — Crisp 1:1 square cover without Progressive Blur):
 * - Razor-sharp 1:1 square (`0.dp`) album artwork framed cleanly over a continuous deep album-tinted canvas.
 * - Editorial header with Play/Shuffle primary actions and Favorite toggle.
 * - Tabular track numbers & durations (`tnum`) with collapsing floating top bar.
 */
@OptIn(ExperimentalFoundationApi::class)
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
    reducedTransparency: Boolean = false,
    glassSpec: AuroDsOrganicGlassSpec = AuroDsOrganicGlassSpec.Buttons,
    shadowSpec: AuroDsGlassShadowSpec = AuroDsGlassShadowSpec.Default,
    listState: LazyListState = rememberLazyListState(),
    favoriteTrackIds: Set<String> = emptySet(),
    onTrackSwipeQueue: ((AuroDsAlbumTrack) -> Unit)? = null,
    onTrackSwipeFavorite: ((AuroDsAlbumTrack) -> Unit)? = null,
    isPlaying: Boolean = true,
    artwork: @Composable () -> Unit
) {
    val deepBase = albumAccent.deepBackdrop
    val canvasBackdropState = rememberAuroBackdropState(backgroundColor = deepBase)
    val haptic = LocalHapticFeedback.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val availableWidth = maxWidth

        // 1. Continuous deep album-tinted atmospheric background recorded for circular glass controls
        DeepContextualCanvas(
            albumAccent = albumAccent,
            modifier = Modifier.auroBackdropSource(canvasBackdropState, deepBase)
        )

        // 2. Scrollable hero + editorial tracklist flowing behind Mini Player & Bottom Bar
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 168.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "album_hero", contentType = "hero") {
                SquareAlbumHeroHeader(
                    maxWidth = availableWidth,
                    title = title,
                    artist = artist,
                    metaSuffix = "$year · $summaryLabel",
                    onSubtitleClick = onArtistClick,
                    albumAccent = albumAccent,
                    isFavorite = isFavorite,
                    backdropState = canvasBackdropState,
                    glassSpec = glassSpec,
                    shadowSpec = shadowSpec,
                    reducedTransparency = reducedTransparency,
                    onPlay = onPlayAll,
                    onShuffle = onShuffle,
                    onFavoriteClick = onFavoriteClick,
                    artwork = artwork
                )
            }

            itemsIndexed(
                items = tracks,
                key = { _, item -> item.id },
                contentType = { _, _ -> "album_track" }
            ) { _, track ->
                val isActive = track.id == activeTrackId
                val isTrackFavorite = track.id in favoriteTrackIds
                val showTrackArtist = track.artist.isNotBlank() &&
                    !track.artist.trim().equals(artist.trim(), ignoreCase = true)

                val queueAction = if (onTrackSwipeQueue != null) {
                    AuroDsRowSwipeAction(
                        label = "Fila",
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        tint = Color.White,
                        containerColor = albumAccent.vibrant.copy(alpha = 0.30f)
                    )
                } else null
                val favAction = if (onTrackSwipeFavorite != null) {
                    AuroDsRowSwipeAction(
                        label = if (isTrackFavorite) "Desfavoritar" else "Favoritar",
                        icon = if (isTrackFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        tint = Color.White,
                        containerColor = albumAccent.vibrant.copy(alpha = 0.28f)
                    )
                } else null

                AuroDsSwipeableTrackRow(
                    startAction = queueAction,
                    onStartAction = onTrackSwipeQueue?.let { handler -> { handler(track) } },
                    endAction = favAction,
                    onEndAction = onTrackSwipeFavorite?.let { handler -> { handler(track) } }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = if (showTrackArtist) AuroDs.spacing.trackRowHeight else 54.dp)
                            .combinedClickable(
                                onClick = { onTrackClick(track) },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onTrackMenuClick(track)
                                }
                            )
                            .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.width(28.dp)
                        ) {
                            if (isActive) {
                                AuroDsLiveEqualizerBars(
                                    isPlaying = isPlaying,
                                    color = albumAccent.vibrant,
                                    width = 16.dp,
                                    height = 14.dp,
                                    contentDescription = "Tocando"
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = track.title,
                                    style = AuroDs.typography.label.copy(
                                        fontSize = 15.sp,
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (isActive) albumAccent.vibrant else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (track.isExplicit) {
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(15.dp)
                                            .clip(ContinuousRoundedCornerShape(3.dp, 0.4f))
                                            .background(Color.White.copy(alpha = 0.20f))
                                    ) {
                                        Text(
                                            text = "E",
                                            style = AuroDs.typography.caption.copy(
                                                fontSize = 10.sp,
                                                lineHeight = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = Color.White.copy(alpha = 0.90f)
                                        )
                                    }
                                }
                            }
                            if (showTrackArtist) {
                                Spacer(Modifier.height(2.dp))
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
            backdropState = canvasBackdropState,
            glassSpec = glassSpec,
            shadowSpec = shadowSpec,
            reducedTransparency = reducedTransparency,
            onBack = onBack,
            onMenuClick = onMenuClick
        )
    }
}

/**
 * Contextual Artist screen (Etapa 4 — refined offline layout):
 * - Full-bleed Progressive Blur hero dissolving into a continuous deep tinted canvas.
 * - Clean centered name + circular action trio (zero streaming stats or album count labels).
 * - "Músicas" tracklist (showing album title subtitle, zero dividers #9) + horizontal square "Álbuns" carousel.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AuroDsArtistScreen(
    name: String,
    subtitle: String = "",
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
    isFavorite: Boolean = false,
    reducedTransparency: Boolean = false,
    glassSpec: AuroDsOrganicGlassSpec = AuroDsOrganicGlassSpec.Buttons,
    shadowSpec: AuroDsGlassShadowSpec = AuroDsGlassShadowSpec.Default,
    onFavoriteClick: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    favoriteTrackIds: Set<String> = emptySet(),
    onTrackSwipeQueue: ((AuroDsAlbumTrack) -> Unit)? = null,
    onTrackSwipeFavorite: ((AuroDsAlbumTrack) -> Unit)? = null,
    onAlbumLongClick: ((AuroDsArtistAlbumItem) -> Unit)? = null,
    isPlaying: Boolean = true,
    heroArtwork: @Composable () -> Unit,
    trackArtwork: @Composable (AuroDsAlbumTrack) -> Unit,
    albumTileArtwork: @Composable (AuroDsArtistAlbumItem) -> Unit
) {
    val deepBase = albumAccent.deepBackdrop
    val heroBackdropState = rememberAuroBackdropState(backgroundColor = deepBase) {
        listState.firstVisibleItemIndex
        listState.firstVisibleItemScrollOffset
    }
    val haptic = LocalHapticFeedback.current

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Continuous deep tinted canvas (2B)
        DeepContextualCanvas(albumAccent = albumAccent)

        // 2. Scrollable hero, tracks & albums carousel
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 168.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "artist_hero", contentType = "hero") {
                ProgressiveHeroHeader(
                    height = 468.dp,
                    title = name,
                    subtitle = subtitle.takeIf { it.isNotBlank() },
                    onSubtitleClick = null,
                    albumAccent = albumAccent,
                    listState = listState,
                    isFavorite = isFavorite,
                    reducedTransparency = reducedTransparency,
                    backdropState = heroBackdropState,
                    glassSpec = glassSpec,
                    shadowSpec = shadowSpec,
                    onPlay = onPlayPopular,
                    onShuffle = onShuffle,
                    onFavoriteClick = onFavoriteClick,
                    artwork = heroArtwork
                )
            }

            item(key = "popular_header", contentType = "section_header") {
                Text(
                    text = "Músicas",
                    style = AuroDs.typography.title,
                    color = Color.White,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)
                )
            }

            itemsIndexed(
                items = popularTracks,
                key = { _, item -> item.id },
                contentType = { _, _ -> "popular_track" }
            ) { _, track ->
                val isActive = track.id == activeTrackId
                val isTrackFavorite = track.id in favoriteTrackIds
                val trackSub = track.albumTitle.ifBlank {
                    track.artist.takeIf { !it.trim().equals(name.trim(), ignoreCase = true) }.orEmpty()
                }
                val queueAction = if (onTrackSwipeQueue != null) {
                    AuroDsRowSwipeAction(
                        label = "Fila",
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        tint = Color.White,
                        containerColor = albumAccent.vibrant.copy(alpha = 0.30f)
                    )
                } else null
                val favAction = if (onTrackSwipeFavorite != null) {
                    AuroDsRowSwipeAction(
                        label = if (isTrackFavorite) "Desfavoritar" else "Favoritar",
                        icon = if (isTrackFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        tint = Color.White,
                        containerColor = albumAccent.vibrant.copy(alpha = 0.28f)
                    )
                } else null

                AuroDsSwipeableTrackRow(
                    startAction = queueAction,
                    onStartAction = onTrackSwipeQueue?.let { handler -> { handler(track) } },
                    endAction = favAction,
                    onEndAction = onTrackSwipeFavorite?.let { handler -> { handler(track) } }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = AuroDs.spacing.trackRowHeight)
                            .combinedClickable(
                                onClick = { onTrackClick(track) },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onTrackMenuClick(track)
                                }
                            )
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isActive) {
                                    AuroDsLiveEqualizerBars(
                                        isPlaying = isPlaying,
                                        color = albumAccent.vibrant,
                                        width = 14.dp,
                                        height = 12.dp,
                                        contentDescription = "Tocando",
                                        modifier = Modifier.padding(end = 5.dp)
                                    )
                                }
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
                            }
                            if (trackSub.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = trackSub,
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
                                .combinedClickable(
                                    onClick = { onAlbumClick(album) },
                                    onLongClick = onAlbumLongClick?.let { handler ->
                                        {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            handler(album)
                                        }
                                    }
                                )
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
            backdropState = heroBackdropState,
            glassSpec = glassSpec,
            shadowSpec = shadowSpec,
            reducedTransparency = reducedTransparency,
            onBack = onBack,
            onMenuClick = onMenuClick
        )
    }
}

@Composable
private fun DeepContextualCanvas(
    albumAccent: AuroDsAlbumAccent,
    modifier: Modifier = Modifier
) {
    val animatedAccent = rememberAnimatedAlbumAccent(albumAccent)
    val deepBase = animatedAccent.deepBackdrop
    val upperTint = lerp(animatedAccent.dominant, deepBase, 0.35f)
    val floorTint = lerp(deepBase, Color.Black, 0.28f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(deepBase)
            .drawWithCache {
                val vertical = Brush.verticalGradient(
                    0.00f to upperTint,
                    0.46f to deepBase,
                    0.82f to deepBase,
                    1.00f to floorTint
                ) as ShaderBrush
                val radial = Brush.radialGradient(
                    colors = listOf(
                        animatedAccent.dominant.copy(alpha = 0.28f),
                        animatedAccent.dominant.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.50f, size.height * 0.28f),
                    radius = size.maxDimension * 0.65f
                ) as ShaderBrush
                val verticalPaint = Paint().apply {
                    asFrameworkPaint().isDither = true
                }
                val radialPaint = Paint().apply {
                    asFrameworkPaint().isDither = true
                }
                vertical.applyTo(size, verticalPaint, 1f)
                radial.applyTo(size, radialPaint, 1f)
                val bounds = Rect(Offset.Zero, size)
                onDrawBehind {
                    drawIntoCanvas { canvas ->
                        canvas.drawRect(bounds, verticalPaint)
                        canvas.drawRect(bounds, radialPaint)
                    }
                }
            }
    )
}

@Composable
private fun CircularGlassIconButton(
    size: Dp,
    backdropState: AuroDsBackdropState?,
    glassSpec: AuroDsOrganicGlassSpec,
    reducedTransparency: Boolean,
    pressedScale: Float,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val radius = size / 2f
    val inner: @Composable () -> Unit = {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick
                )
        ) {
            content()
        }
    }
    if (backdropState != null) {
        AuroDsOrganicGlassBox(
            backdropState = backdropState,
            topStart = radius,
            topEnd = radius,
            bottomEnd = radius,
            bottomStart = radius,
            cornerSmoothing = 0f,
            spec = glassSpec,
            reducedTransparency = reducedTransparency,
            modifier = Modifier
                .size(size)
                .auroPressScale(interaction, pressedScale = pressedScale)
        ) {
            inner()
        }
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .auroPressScale(interaction, pressedScale = pressedScale)
                .auroStaticCrystalSurface(
                    shape = CircleShape,
                    spec = glassSpec,
                    reducedTransparency = reducedTransparency
                )
        ) {
            inner()
        }
    }
}

@Composable
private fun CircularActionTrio(
    isFavorite: Boolean,
    albumAccent: AuroDsAlbumAccent,
    backdropState: AuroDsBackdropState?,
    glassSpec: AuroDsOrganicGlassSpec,
    shadowSpec: AuroDsGlassShadowSpec,
    reducedTransparency: Boolean,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onFavorite: () -> Unit,
    itemKey: Any = Unit
) {
    val useGlassShadow = !reducedTransparency
    val reduceMotion = rememberSystemReduceMotion()
    val favPulse = rememberAuroFavoritePulse(isFavorite = isFavorite, itemKey = itemKey)
    val favTint by animateColorAsState(
        targetValue = if (isFavorite) albumAccent.vibrant else Color.White,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 180),
        label = "contextFavTint"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularGlassIconButton(
            size = 48.dp,
            backdropState = backdropState,
            glassSpec = glassSpec,
            reducedTransparency = reducedTransparency,
            pressedScale = 0.90f,
            onClick = onShuffle
        ) {
            AuroDsGlassIcon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = "Aleatório",
                tint = Color.White,
                iconSize = 20.dp,
                shadowSpec = shadowSpec,
                enableShadow = useGlassShadow
            )
        }

        val playInteraction = remember { MutableInteractionSource() }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .auroPressScale(playInteraction, pressedScale = 0.91f)
                .clip(CircleShape)
                .background(Color.White)
                .clickable(
                    interactionSource = playInteraction,
                    indication = null,
                    onClick = onPlay
                )
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Reproduzir",
                tint = Color.Black,
                modifier = Modifier
                    .offset(x = 2.dp)
                    .size(32.dp)
            )
        }

        CircularGlassIconButton(
            size = 48.dp,
            backdropState = backdropState,
            glassSpec = glassSpec,
            reducedTransparency = reducedTransparency,
            pressedScale = 0.90f,
            onClick = onFavorite
        ) {
            AuroDsGlassIcon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isFavorite) "Remover dos favoritos" else "Favoritar",
                tint = favTint,
                iconSize = 22.dp,
                modifier = Modifier.graphicsLayer {
                    val s = favPulse.value
                    scaleX = s
                    scaleY = s
                },
                shadowSpec = shadowSpec,
                enableShadow = useGlassShadow
            )
        }
    }
}

@Composable
private fun SquareAlbumHeroHeader(
    maxWidth: Dp,
    title: String,
    artist: String,
    metaSuffix: String,
    onSubtitleClick: () -> Unit,
    albumAccent: AuroDsAlbumAccent,
    isFavorite: Boolean,
    backdropState: AuroDsBackdropState?,
    glassSpec: AuroDsOrganicGlassSpec,
    shadowSpec: AuroDsGlassShadowSpec,
    reducedTransparency: Boolean,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onFavoriteClick: () -> Unit,
    artwork: @Composable () -> Unit
) {
    val coverSize = (maxWidth - 108.dp).coerceIn(220.dp, 292.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 64.dp, start = 24.dp, end = 24.dp, bottom = 20.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(coverSize)
                .drawWithCache {
                    val glowRadius = size.maxDimension * 0.84f
                    val glowBrush = Brush.radialGradient(
                        0.0f to albumAccent.vibrant.copy(alpha = 0.20f),
                        0.55f to albumAccent.vibrant.copy(alpha = 0.08f),
                        1.0f to Color.Transparent,
                        center = Offset(size.width / 2f, size.height * 0.54f),
                        radius = glowRadius
                    )
                    onDrawBehind {
                        drawCircle(
                            brush = glowBrush,
                            radius = glowRadius,
                            center = Offset(size.width / 2f, size.height * 0.54f)
                        )
                    }
                }
                .shadow(
                    elevation = 28.dp,
                    shape = AuroDs.shapes.artwork,
                    ambientColor = Color.Black,
                    spotColor = Color.Black.copy(alpha = 0.65f)
                )
                .clip(AuroDs.shapes.artwork)
        ) {
            artwork()
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = title,
            style = AuroDs.typography.display.copy(
                fontSize = 32.sp,
                lineHeight = 36.sp,
                letterSpacing = (-0.6).sp
            ),
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(6.dp))

        val artistInteraction = remember { MutableInteractionSource() }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .auroPressScale(artistInteraction, pressedScale = 0.95f)
                    .clip(AuroDs.shapes.small)
                    .clickable(
                        interactionSource = artistInteraction,
                        indication = null,
                        onClick = onSubtitleClick
                    )
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = artist,
                    style = AuroDs.typography.label.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Ir ao artista",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = metaSuffix,
                style = AuroDs.typography.numeric.copy(
                    fontSize = 12.5.sp,
                    color = Color.White.copy(alpha = 0.62f)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(20.dp))

        CircularActionTrio(
            isFavorite = isFavorite,
            albumAccent = albumAccent,
            backdropState = backdropState,
            glassSpec = glassSpec,
            shadowSpec = shadowSpec,
            reducedTransparency = reducedTransparency,
            onPlay = onPlay,
            onShuffle = onShuffle,
            onFavorite = onFavoriteClick,
            itemKey = title
        )
    }
}

@Composable
private fun ProgressiveHeroHeader(
    height: Dp,
    title: String,
    subtitle: String?,
    onSubtitleClick: (() -> Unit)?,
    albumAccent: AuroDsAlbumAccent,
    listState: LazyListState,
    isFavorite: Boolean,
    reducedTransparency: Boolean,
    backdropState: AuroDsBackdropState,
    glassSpec: AuroDsOrganicGlassSpec,
    shadowSpec: AuroDsGlassShadowSpec,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onFavoriteClick: () -> Unit,
    artwork: @Composable () -> Unit
) {
    val deepBase = albumAccent.deepBackdrop
    val reduceMotion = rememberSystemReduceMotion()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clipToBounds()
    ) {
        // Background sibling recorded into heroBackdropState so Shuffle/Favorite/Back/Menu refract real portrait & fog
        Box(
            modifier = Modifier
                .fillMaxSize()
                .auroBackdropSource(backdropState, deepBase, preserveTransparencyOnScreen = true)
        ) {
            // Scroll-linked parallax inside artwork so the bottom alpha fade mask remains pinned to hero edge
            AuroDsArtistHeroMelt(
                modifier = Modifier.fillMaxSize(),
                reducedTransparency = reducedTransparency,
                artwork = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                translationY = if (reduceMotion) {
                                    0f
                                } else {
                                    val scroll = if (listState.firstVisibleItemIndex == 0) {
                                        listState.firstVisibleItemScrollOffset.toFloat()
                                    } else {
                                        1200f
                                    }
                                    scroll * 0.22f
                                }
                            }
                    ) {
                        artwork()
                    }
                }
            )

            // Subtle dithered top veil for floating icons (no bottom dark layer above "Músicas")
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val topVeil = Brush.verticalGradient(
                            0.00f to deepBase.copy(alpha = 0.36f),
                            0.14f to deepBase.copy(alpha = 0.10f),
                            0.26f to Color.Transparent
                        ) as ShaderBrush
                        val topVeilPaint = Paint().apply {
                            asFrameworkPaint().isDither = true
                        }
                        topVeil.applyTo(size, topVeilPaint, 1f)
                        val bounds = Rect(Offset.Zero, size)
                        onDrawBehind {
                            drawIntoCanvas { canvas ->
                                canvas.drawRect(bounds, topVeilPaint)
                            }
                        }
                    }
            )
        }

        // Centered editorial metadata + circular action trio anchored over melted lower zone
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Text(
                text = title,
                style = AuroDs.typography.display.copy(
                    fontSize = 34.sp,
                    lineHeight = 38.sp,
                    letterSpacing = (-0.7).sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = AuroDs.typography.numeric.copy(
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.78f)
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (onSubtitleClick != null) {
                        Modifier
                            .clip(AuroDs.shapes.small)
                            .clickable(onClick = onSubtitleClick)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    } else {
                        Modifier
                    }
                )
            }

            Spacer(Modifier.height(20.dp))

            CircularActionTrio(
                isFavorite = isFavorite,
                albumAccent = albumAccent,
                backdropState = backdropState,
                glassSpec = glassSpec,
                shadowSpec = shadowSpec,
                reducedTransparency = reducedTransparency,
                onPlay = onPlay,
                onShuffle = onShuffle,
                onFavorite = onFavoriteClick,
                itemKey = title
            )
        }
    }
}

@Composable
private fun CollapsingFloatingTopBar(
    title: String,
    deepBase: Color,
    listState: LazyListState,
    backdropState: AuroDsBackdropState?,
    glassSpec: AuroDsOrganicGlassSpec,
    shadowSpec: AuroDsGlassShadowSpec,
    reducedTransparency: Boolean,
    onBack: () -> Unit,
    onMenuClick: () -> Unit
) {
    val useGlassShadow = !reducedTransparency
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
            CircularGlassIconButton(
                size = 44.dp,
                backdropState = backdropState,
                glassSpec = glassSpec,
                reducedTransparency = reducedTransparency,
                pressedScale = 0.92f,
                onClick = onBack
            ) {
                AuroDsGlassIcon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Voltar",
                    tint = Color.White,
                    iconSize = 22.dp,
                    shadowSpec = shadowSpec,
                    enableShadow = useGlassShadow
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

            CircularGlassIconButton(
                size = 44.dp,
                backdropState = backdropState,
                glassSpec = glassSpec,
                reducedTransparency = reducedTransparency,
                pressedScale = 0.92f,
                onClick = onMenuClick
            ) {
                AuroDsGlassIcon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Opções",
                    tint = Color.White,
                    iconSize = 22.dp,
                    shadowSpec = shadowSpec,
                    enableShadow = useGlassShadow
                )
            }
        }
    }
}
