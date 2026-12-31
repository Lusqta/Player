package com.lucas.auro.designsystem.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucas.auro.designsystem.components.AuroDsAlbumGridTile
import com.lucas.auro.designsystem.components.AuroDsLiveEqualizerBars
import com.lucas.auro.designsystem.components.AuroDsRowSwipeAction
import com.lucas.auro.designsystem.components.AuroDsSwipeableTrackRow
import com.lucas.auro.designsystem.components.auroPressScale
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.glass.auroStaticCrystalSurface
import com.lucas.auro.designsystem.player.rememberSystemReduceMotion
import com.lucas.auro.designsystem.shape.ContinuousRoundedCornerShape
import com.lucas.auro.designsystem.theme.AuroDs

enum class AuroDsSearchFilter(val label: String) {
    ALL("Tudo"),
    TRACKS("Músicas"),
    ALBUMS("Álbuns"),
    ARTISTS("Artistas")
}

@Immutable
data class AuroDsSearchArtistHit(
    val id: String,
    val name: String,
    val subtitle: String,
    val albumIndex: Int
)

@Immutable
data class AuroDsSearchAlbumHit(
    val id: String,
    val title: String,
    val artist: String,
    val year: String,
    val albumIndex: Int
)

@Immutable
data class AuroDsSearchTrackHit(
    val id: String,
    val title: String,
    val artist: String,
    val durationLabel: String,
    val albumIndex: Int
)

/**
 * Etapa 5 — Buscar local Dark OLED:
 * - Campo squircle elevado sem borda cinza (`surface` sobre `#000000`).
 * - Filtros horizontais (`Tudo`, `Músicas`, `Álbuns`, `Artistas`) com resposta tátil.
 * - Estado inicial com buscas recentes + grade 2 colunas de tocados recentemente.
 * - Resultados agrupados com capas quadradas `0.dp`, artistas circulares e tempos `tnum`.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AuroDsSearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    selectedFilter: AuroDsSearchFilter,
    onFilterChange: (AuroDsSearchFilter) -> Unit,
    recentQueries: List<String>,
    onRecentQueryClick: (String) -> Unit,
    onRemoveRecentQuery: (String) -> Unit,
    onClearRecentQueries: () -> Unit,
    recentAlbums: List<AuroDsSearchAlbumHit>,
    matchedArtists: List<AuroDsSearchArtistHit>,
    matchedAlbums: List<AuroDsSearchAlbumHit>,
    matchedTracks: List<AuroDsSearchTrackHit>,
    activeTrackId: String?,
    onArtistClick: (AuroDsSearchArtistHit) -> Unit,
    onAlbumClick: (AuroDsSearchAlbumHit) -> Unit,
    onTrackClick: (AuroDsSearchTrackHit) -> Unit,
    onTrackMenuClick: (AuroDsSearchTrackHit) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    glassSpec: AuroDsOrganicGlassSpec = AuroDsOrganicGlassSpec.Buttons,
    reducedTransparency: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    favoriteTrackIds: Set<String> = emptySet(),
    onTrackSwipeQueue: ((AuroDsSearchTrackHit) -> Unit)? = null,
    onTrackSwipeFavorite: ((AuroDsSearchTrackHit) -> Unit)? = null,
    isPlaying: Boolean = true,
    artwork: @Composable (Int) -> Unit,
    artistArtwork: @Composable (AuroDsSearchArtistHit) -> Unit
) {
    val spacing = AuroDs.spacing
    val haptic = LocalHapticFeedback.current
    val reduceMotion = rememberSystemReduceMotion()
    val motionTokens = AuroDs.motion
    val chipShape = ContinuousRoundedCornerShape(12.dp, 0.6f)
    val recentPillShape = ContinuousRoundedCornerShape(18.dp, 0.6f)
    val showArtists = (selectedFilter == AuroDsSearchFilter.ALL || selectedFilter == AuroDsSearchFilter.ARTISTS) && matchedArtists.isNotEmpty()
    val showAlbums = (selectedFilter == AuroDsSearchFilter.ALL || selectedFilter == AuroDsSearchFilter.ALBUMS) && matchedAlbums.isNotEmpty()
    val showTracks = (selectedFilter == AuroDsSearchFilter.ALL || selectedFilter == AuroDsSearchFilter.TRACKS) && matchedTracks.isNotEmpty()
    val hasResults = showArtists || showAlbums || showTracks

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AuroDs.colors.background)
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(
                    start = spacing.screenHorizontal,
                    end = spacing.screenHorizontal,
                    top = spacing.sm,
                    bottom = 12.dp
                )
        ) {
            if (onBack != null) {
                val backInteraction = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .auroPressScale(backInteraction, pressedScale = 0.92f)
                        .size(44.dp)
                        .auroStaticCrystalSurface(CircleShape, spec = glassSpec, reducedTransparency = reducedTransparency)
                        .clickable(
                            interactionSource = backInteraction,
                            indication = null,
                            onClick = onBack
                        )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Voltar",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
            }
            Text(
                text = "Buscar",
                style = AuroDs.typography.display,
                color = AuroDs.colors.textPrimary,
                maxLines = 1
            )
        }

        // Custom elevated squircle search field (no perimeter border)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal)
                .height(48.dp)
                .clip(AuroDs.shapes.medium)
                .background(AuroDs.colors.surface)
                .padding(start = 14.dp, end = if (query.isNotEmpty()) 2.dp else 14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = AuroDs.colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier.weight(1f)
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Músicas, álbuns, artistas ou pastas...",
                        style = AuroDs.typography.body,
                        color = AuroDs.colors.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = AuroDs.typography.body.copy(color = AuroDs.colors.textPrimary),
                    cursorBrush = SolidColor(Color.White),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable { onQueryChange("") }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Limpar busca",
                        tint = AuroDs.colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Filter chips revealed progressively ONLY while typing (#4)
        AnimatedVisibility(
            visible = query.isNotBlank(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = spacing.screenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(
                        items = AuroDsSearchFilter.entries,
                        key = { it.name },
                        contentType = { "search_filter" }
                    ) { filter ->
                        val selected = filter == selectedFilter
                        val chipInteraction = remember { MutableInteractionSource() }
                        val chipBg by animateColorAsState(
                            targetValue = if (selected) Color.White else AuroDs.colors.surface,
                            animationSpec = motionTokens.fastTintSpec(reduceMotion),
                            label = "searchFilterChipBg"
                        )
                        val chipText by animateColorAsState(
                            targetValue = if (selected) Color.Black else AuroDs.colors.textSecondary,
                            animationSpec = motionTokens.fastTintSpec(reduceMotion),
                            label = "searchFilterChipText"
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .auroPressScale(chipInteraction, pressedScale = 0.94f)
                                .defaultMinSize(minHeight = 36.dp)
                                .clip(chipShape)
                                .background(chipBg)
                                .clickable(
                                    interactionSource = chipInteraction,
                                    indication = null,
                                    onClick = { onFilterChange(filter) }
                                )
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = filter.label,
                                style = AuroDs.typography.label.copy(
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = chipText
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Results or idle content
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 168.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (query.isBlank()) {
                if (recentQueries.isNotEmpty()) {
                    item(key = "recent_queries_header", contentType = "section_header") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = spacing.screenHorizontal,
                                    end = 8.dp,
                                    top = 12.dp,
                                    bottom = 8.dp
                                )
                        ) {
                            Text(
                                text = "Recentes",
                                style = AuroDs.typography.title,
                                color = AuroDs.colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Limpar",
                                style = AuroDs.typography.label,
                                color = AuroDs.colors.textSecondary,
                                modifier = Modifier
                                    .clip(AuroDs.shapes.small)
                                    .clickable(onClick = onClearRecentQueries)
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }

                    // Compact horizontal strip of recent queries elevating album art (#4)
                    item(key = "recent_queries_strip", contentType = "recent_strip") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spacing.screenHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                        ) {
                            items(
                                items = recentQueries,
                                key = { "rq_$it" },
                                contentType = { "recent_pill" }
                            ) { term ->
                                val pillInteraction = remember(term) { MutableInteractionSource() }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .auroPressScale(pillInteraction, pressedScale = 0.94f)
                                        .defaultMinSize(minHeight = 36.dp)
                                        .clip(recentPillShape)
                                        .background(AuroDs.colors.surface)
                                        .combinedClickable(
                                            interactionSource = pillInteraction,
                                            indication = null,
                                            onClick = { onRecentQueryClick(term) },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onRemoveRecentQuery(term)
                                            }
                                        )
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = term,
                                        style = AuroDs.typography.label.copy(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = AuroDs.colors.textPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                if (recentAlbums.isNotEmpty()) {
                    item(key = "recent_albums_header", contentType = "section_header") {
                        Text(
                            text = "Tocados recentemente",
                            style = AuroDs.typography.title,
                            color = AuroDs.colors.textPrimary,
                            modifier = Modifier.padding(
                                start = spacing.screenHorizontal,
                                end = spacing.screenHorizontal,
                                top = 18.dp,
                                bottom = spacing.sm
                            )
                        )
                    }

                    val pairs = recentAlbums.chunked(spacing.albumGridColumns)
                    items(
                        items = pairs,
                        key = { pair -> "sr_row_${pair.first().id}" },
                        contentType = { "recent_album_row" }
                    ) { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.itemGap),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.screenHorizontal)
                                .padding(bottom = spacing.itemGap)
                        ) {
                            pair.forEach { album ->
                                AuroDsAlbumGridTile(
                                    title = album.title,
                                    artist = album.artist,
                                    isSelected = false,
                                    onClick = { onAlbumClick(album) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    artwork(album.albumIndex)
                                }
                            }
                            if (pair.size < spacing.albumGridColumns) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else if (!hasResults) {
                item(key = "search_empty", contentType = "empty") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 64.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SearchOff,
                            contentDescription = null,
                            tint = AuroDs.colors.textTertiary,
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Nenhum resultado encontrado",
                            style = AuroDs.typography.title,
                            color = AuroDs.colors.textPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Tente outro título, artista ou álbum",
                            style = AuroDs.typography.body,
                            color = AuroDs.colors.textSecondary
                        )
                    }
                }
            } else {
                if (showArtists) {
                    item(key = "hits_artists_header", contentType = "section_header") {
                        Text(
                            text = "Artistas",
                            style = AuroDs.typography.title,
                            color = AuroDs.colors.textPrimary,
                            modifier = Modifier.padding(
                                start = spacing.screenHorizontal,
                                end = spacing.screenHorizontal,
                                top = 14.dp,
                                bottom = 6.dp
                            )
                        )
                    }
                    items(
                        items = matchedArtists,
                        key = { item -> "hit_artist_${item.id}" },
                        contentType = { "artist_hit" }
                    ) { hit ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = spacing.trackRowHeight)
                                .clickable { onArtistClick(hit) }
                                .padding(horizontal = spacing.screenHorizontal, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(spacing.trackThumbSize)
                                    .clip(CircleShape)
                            ) {
                                artistArtwork(hit)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = hit.name,
                                    style = AuroDs.typography.label.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = AuroDs.colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (hit.subtitle.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = hit.subtitle,
                                        style = AuroDs.typography.caption,
                                        color = AuroDs.colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                if (showAlbums) {
                    item(key = "hits_albums_header", contentType = "section_header") {
                        Text(
                            text = "Álbuns",
                            style = AuroDs.typography.title,
                            color = AuroDs.colors.textPrimary,
                            modifier = Modifier.padding(
                                start = spacing.screenHorizontal,
                                end = spacing.screenHorizontal,
                                top = 18.dp,
                                bottom = 6.dp
                            )
                        )
                    }
                    items(
                        items = matchedAlbums,
                        key = { item -> "hit_album_${item.id}" },
                        contentType = { "album_hit" }
                    ) { hit ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = spacing.trackRowHeight)
                                .clickable { onAlbumClick(hit) }
                                .padding(horizontal = spacing.screenHorizontal, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(spacing.trackThumbSize)
                                    .clip(AuroDs.shapes.artwork)
                            ) {
                                artwork(hit.albumIndex)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = hit.title,
                                    style = AuroDs.typography.label.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = AuroDs.colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "${hit.artist} · ${hit.year}",
                                    style = AuroDs.typography.numeric.copy(
                                        color = AuroDs.colors.textSecondary
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (showTracks) {
                    item(key = "hits_tracks_header", contentType = "section_header") {
                        Text(
                            text = "Músicas",
                            style = AuroDs.typography.title,
                            color = AuroDs.colors.textPrimary,
                            modifier = Modifier.padding(
                                start = spacing.screenHorizontal,
                                end = spacing.screenHorizontal,
                                top = 18.dp,
                                bottom = 6.dp
                            )
                        )
                    }
                    items(
                        items = matchedTracks,
                        key = { item -> "hit_track_${item.id}" },
                        contentType = { "track_hit" }
                    ) { hit ->
                        val isActive = hit.id == activeTrackId
                        val isTrackFav = hit.id in favoriteTrackIds
                        val queueAction = if (onTrackSwipeQueue != null) {
                            AuroDsRowSwipeAction(
                                label = "Fila",
                                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                tint = Color.White,
                                containerColor = Color.White.copy(alpha = 0.16f)
                            )
                        } else null
                        val favAction = if (onTrackSwipeFavorite != null) {
                            AuroDsRowSwipeAction(
                                label = if (isTrackFav) "Desfavoritar" else "Favoritar",
                                icon = if (isTrackFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                tint = Color.White,
                                containerColor = Color.White.copy(alpha = 0.14f)
                            )
                        } else null

                        AuroDsSwipeableTrackRow(
                            startAction = queueAction,
                            onStartAction = onTrackSwipeQueue?.let { handler -> { handler(hit) } },
                            endAction = favAction,
                            onEndAction = onTrackSwipeFavorite?.let { handler -> { handler(hit) } }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = spacing.trackRowHeight)
                                    .combinedClickable(
                                        onClick = { onTrackClick(hit) },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onTrackMenuClick(hit)
                                        }
                                    )
                                    .padding(start = spacing.screenHorizontal, end = 6.dp, top = 8.dp, bottom = 8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(spacing.trackThumbSize)
                                        .clip(AuroDs.shapes.artwork)
                                ) {
                                    artwork(hit.albumIndex)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isActive) {
                                            AuroDsLiveEqualizerBars(
                                                isPlaying = isPlaying,
                                                color = Color.White,
                                                width = 14.dp,
                                                height = 12.dp,
                                                contentDescription = "Tocando",
                                                modifier = Modifier.padding(end = 6.dp)
                                            )
                                        }
                                        Text(
                                            text = hit.title,
                                            style = AuroDs.typography.label.copy(
                                                fontSize = 15.sp,
                                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
                                            ),
                                            color = AuroDs.colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = hit.artist,
                                        style = AuroDs.typography.caption,
                                        color = AuroDs.colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = hit.durationLabel,
                                    style = AuroDs.typography.numeric,
                                    color = if (isActive) Color.White else AuroDs.colors.textSecondary
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .clickable { onTrackMenuClick(hit) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "Opções de ${hit.title}",
                                        tint = AuroDs.colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
