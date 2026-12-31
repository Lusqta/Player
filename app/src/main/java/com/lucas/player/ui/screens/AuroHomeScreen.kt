package com.lucas.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucas.auro.designsystem.components.AuroDsAlbumGridTile
import com.lucas.auro.designsystem.components.AuroDsLiveEqualizerBars
import com.lucas.auro.designsystem.components.auroPressScale
import com.lucas.auro.designsystem.glass.AuroDsOrganicGlassSpec
import com.lucas.auro.designsystem.glass.auroStaticCrystalSurface
import com.lucas.auro.designsystem.shape.ContinuousRoundedCornerShape
import com.lucas.auro.designsystem.theme.AuroDs
import com.lucas.player.R
import com.lucas.player.data.LibraryRepository
import com.lucas.player.data.MusicDatabase
import com.lucas.player.model.AlbumCollection
import com.lucas.player.model.HomeSectionId
import com.lucas.player.model.Track
import com.lucas.player.ui.components.AlbumArtworkImage
import com.lucas.player.ui.components.ArtistAvatarImage
import com.lucas.player.ui.components.AuroLoadingBar
import com.lucas.player.ui.components.AuroTrackRow
import com.lucas.player.ui.components.EditorialSectionHeader
import com.lucas.player.ui.components.PlaylistArtworkImage
import com.lucas.player.ui.components.formatArtistsDisplay
import com.lucas.player.ui.theme.LocalAuroBottomInset
import com.lucas.player.ui.theme.LocalAuroIsPlaying

data class HomePlaylist(
    val id: Long = 0L,
    val name: String,
    val countText: String,
    val coverTrack: Track?,
    val coverPath: String = "",
    val mosaicTracks: List<Track> = emptyList()
)

@Composable
fun AuroHomeScreen(
    currentTrack: Track?,
    isPlaying: Boolean,
    recentlyPlayed: List<Track>,
    mostPlayed: List<Track>,
    allTracks: List<Track>,
    isLoading: Boolean = false,
    loadingCount: Int = 0,
    onTrackClick: (Track) -> Unit,
    onPlayAll: (List<Track>) -> Unit,
    onShuffleAll: (List<Track>) -> Unit,
    onResumePlayback: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLibrary: () -> Unit = {},
    onOpenMostPlayed: () -> Unit = {},
    onOpenFavorites: () -> Unit = {},
    onOpenEqualizer: () -> Unit = {},
    onArtistClick: (String) -> Unit = {},
    playlists: List<HomePlaylist> = emptyList(),
    onAlbumClick: (String) -> Unit = {},
    onAlbumPlay: (String) -> Unit = {},
    onPlaylistClick: (String) -> Unit = {},
    onCreatePlaylist: () -> Unit = {},
    onTrackMenuClick: (Track) -> Unit = {},
    onTrackSwipeQueue: ((Track) -> Unit)? = null,
    onTrackSwipeFavorite: ((Track) -> Unit)? = null,
    artistMediaMap: Map<String, Pair<String, Boolean>> = emptyMap(),
    albumMetaMap: Map<String, MusicDatabase.AlbumMeta> = emptyMap(),
    albumMediaVersion: Int = 0,
    customMediaMap: Map<String, MusicDatabase.CustomMedia> = emptyMap(),
    customMediaVersion: Int = 0,
    pauseGifs: Boolean = false,
    onTogglePauseGifs: (Boolean) -> Unit = {},
    albumCollections: List<AlbumCollection> = emptyList(),
    albumCoverMap: Map<String, Track?> = emptyMap(),
    onAlbumCollectionClick: (Long) -> Unit = {},
    onCreateAlbumCollection: () -> Unit = {},
    homeSectionOrder: List<HomeSectionId> = HomeSectionId.entries,
    hiddenHomeSections: Set<HomeSectionId> = emptySet(),
    onSaveHomeSectionOrder: (List<HomeSectionId>) -> Unit = {},
    onSaveHiddenHomeSections: (Set<HomeSectionId>) -> Unit = {},
    onResetHomeSections: () -> Unit = {},
    libraryRepository: LibraryRepository = LibraryRepository.getInstance(),
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val bottomInset = LocalAuroBottomInset.current
    val spacing = AuroDs.spacing
    val audioPlaying = LocalAuroIsPlaying.current
    val albums = remember(allTracks) {
        allTracks.groupBy { it.album }.entries.take(12).map { it.key to it.value }
    }
    val artists = remember(allTracks) {
        allTracks.mapNotNull { it.artist.takeIf(String::isNotBlank) }.distinct().take(12)
    }
    val quickCardShape = remember { ContinuousRoundedCornerShape(16.dp, 0.6f) }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(AuroDs.colors.background),
        contentPadding = PaddingValues(bottom = bottomInset + 24.dp)
    ) {
        // Editorial OLED header with glass utility circles
        item(key = "home_header", contentType = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = spacing.screenHorizontal, end = spacing.screenHorizontal, top = 12.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.tab_home),
                        style = AuroDs.typography.display,
                        color = AuroDs.colors.textPrimary,
                        maxLines = 1
                    )
                    if (allTracks.isNotEmpty()) {
                        Text(
                            text = "${allTracks.size} faixas · ${albums.size}+ álbuns",
                            style = AuroDs.typography.numeric.copy(
                                fontSize = 13.sp,
                                color = AuroDs.colors.textSecondary
                            ),
                            maxLines = 1
                        )
                    }
                }
                val eqInteraction = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .auroPressScale(eqInteraction, pressedScale = 0.92f)
                        .auroStaticCrystalSurface(CircleShape, spec = AuroDsOrganicGlassSpec.Buttons)
                        .clickable(
                            interactionSource = eqInteraction,
                            indication = null,
                            onClick = onOpenEqualizer
                        )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.GraphicEq,
                        contentDescription = "Equalizador",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                val settingsInteraction = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .auroPressScale(settingsInteraction, pressedScale = 0.92f)
                        .auroStaticCrystalSurface(CircleShape, spec = AuroDsOrganicGlassSpec.Buttons)
                        .clickable(
                            interactionSource = settingsInteraction,
                            indication = null,
                            onClick = onOpenSettings
                        )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.settings_title),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (isLoading) AuroLoadingBar()
        }

        // 2x2 Quick actions in elevated dark squircles
        item(key = "home_quick_actions", contentType = "quick_actions") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal)
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    HomeQuickActionCard(
                        label = "Aleatório",
                        icon = Icons.Rounded.Shuffle,
                        shape = quickCardShape,
                        onClick = { onShuffleAll(allTracks) },
                        modifier = Modifier.weight(1f)
                    )
                    HomeQuickActionCard(
                        label = "Mais tocadas",
                        icon = Icons.Rounded.TrendingUp,
                        shape = quickCardShape,
                        onClick = onOpenMostPlayed,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    HomeQuickActionCard(
                        label = "Favoritas",
                        icon = Icons.Outlined.FavoriteBorder,
                        shape = quickCardShape,
                        onClick = onOpenFavorites,
                        modifier = Modifier.weight(1f)
                    )
                    HomeQuickActionCard(
                        label = "Biblioteca",
                        icon = Icons.Outlined.LibraryMusic,
                        shape = quickCardShape,
                        onClick = onOpenLibrary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Featured 2x2 square albums grid (first 4 albums, monochrome chrome + live EQ badge)
        if (albums.isNotEmpty()) {
            item(key = "home_albums_header", contentType = "section_header") {
                EditorialSectionHeader(title = "Álbuns em destaque", onAction = onOpenLibrary)
            }
            val featured = albums.take(4).chunked(2)
            items(featured.size, key = { "featured_row_$it" }, contentType = { "album_grid_row" }) { rowIdx ->
                val pair = featured[rowIdx]
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.itemGap),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal)
                        .padding(bottom = spacing.itemGap)
                ) {
                    pair.forEach { (albumName, tracks) ->
                        val isPlayingAlbum = currentTrack != null &&
                            currentTrack.album.equals(albumName, ignoreCase = true)
                        AuroDsAlbumGridTile(
                            title = albumName.ifBlank { "Desconhecido" },
                            artist = formatArtistsDisplay(tracks.firstOrNull()?.artist.orEmpty(), "Artista"),
                            isSelected = isPlayingAlbum,
                            isPlaying = audioPlaying,
                            onClick = { onAlbumClick(albumName) },
                            modifier = Modifier.weight(1f)
                        ) {
                            AlbumArtworkImage(
                                albumName = albumName,
                                customMediaPath = albumMetaMap[albumName.trim().lowercase()]?.mediaPath,
                                isGif = albumMetaMap[albumName.trim().lowercase()]?.isGif ?: false,
                                fallbackTrack = tracks.firstOrNull(),
                                mediaStamp = albumMediaVersion.toLong(),
                                customMedia = customMediaMap[MusicDatabase.customMediaLookupKey(MusicDatabase.ENTITY_ALBUM, albumName)],
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    if (pair.size < 2) Spacer(Modifier.weight(1f))
                }
            }

            if (albums.size > 4) {
                item(key = "home_more_albums", contentType = "carousel") {
                    EditorialSectionHeader(title = "Mais álbuns", onAction = onOpenLibrary)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = spacing.screenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)
                    ) {
                        items(albums.drop(4), key = { "alb_${it.first}" }) { (albumName, tracks) ->
                            val interaction = remember { MutableInteractionSource() }
                            val isPlayingAlbum = currentTrack != null &&
                                currentTrack.album.equals(albumName, ignoreCase = true)
                            Column(
                                modifier = Modifier
                                    .width(142.dp)
                                    .auroPressScale(interaction, pressedScale = 0.96f)
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                        onClick = { onAlbumClick(albumName) }
                                    )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(142.dp)
                                        .aspectRatio(1f)
                                        .clip(AuroDs.shapes.artwork)
                                ) {
                                    AlbumArtworkImage(
                                        albumName = albumName,
                                        customMediaPath = albumMetaMap[albumName.trim().lowercase()]?.mediaPath,
                                        isGif = albumMetaMap[albumName.trim().lowercase()]?.isGif ?: false,
                                        fallbackTrack = tracks.firstOrNull(),
                                        mediaStamp = albumMediaVersion.toLong(),
                                        customMedia = customMediaMap[MusicDatabase.customMediaLookupKey(MusicDatabase.ENTITY_ALBUM, albumName)],
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (isPlayingAlbum) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.72f))
                                        ) {
                                            AuroDsLiveEqualizerBars(
                                                isPlaying = audioPlaying,
                                                color = Color.White,
                                                width = 13.dp,
                                                height = 11.dp
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = albumName.ifBlank { "Desconhecido" },
                                    style = AuroDs.typography.label,
                                    color = AuroDs.colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = formatArtistsDisplay(tracks.firstOrNull()?.artist.orEmpty(), ""),
                                    style = AuroDs.typography.caption,
                                    color = AuroDs.colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        // Collections
        if (albumCollections.isNotEmpty()) {
            item(key = "home_collections", contentType = "carousel") {
                EditorialSectionHeader(
                    title = "Coleções",
                    actionLabel = "Nova",
                    onAction = onCreateAlbumCollection
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = spacing.screenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)
                ) {
                    items(albumCollections, key = { "col_${it.id}" }) { col ->
                        val interaction = remember { MutableInteractionSource() }
                        Column(
                            modifier = Modifier
                                .width(136.dp)
                                .auroPressScale(interaction, pressedScale = 0.96f)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    onClick = { onAlbumCollectionClick(col.id) }
                                )
                        ) {
                            val firstAlbum = col.previewAlbumNames.firstOrNull()
                            AlbumArtworkImage(
                                albumName = col.name,
                                customMediaPath = null,
                                isGif = false,
                                fallbackTrack = firstAlbum?.let { albumCoverMap[it.lowercase()] },
                                modifier = Modifier.size(136.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(col.name, style = AuroDs.typography.label, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${col.albumCount} álbuns", style = AuroDs.typography.caption, color = AuroDs.colors.textSecondary, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        // Artists carousel (circular portraits matching Search/Artist language)
        if (artists.isNotEmpty()) {
            item(key = "home_artists", contentType = "carousel") {
                EditorialSectionHeader(title = "Artistas", onAction = onOpenLibrary)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = spacing.screenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(artists, key = { "art_$it" }) { artist ->
                        val media = artistMediaMap[artist]
                        val fallback = allTracks.firstOrNull { it.artist == artist }
                        val interaction = remember { MutableInteractionSource() }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(92.dp)
                                .auroPressScale(interaction, pressedScale = 0.95f)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    onClick = { onArtistClick(artist) }
                                )
                        ) {
                            ArtistAvatarImage(
                                artistName = artist,
                                customMediaPath = media?.first,
                                isGif = media?.second == true,
                                fallbackTrack = fallback,
                                shape = CircleShape,
                                customMedia = customMediaMap[MusicDatabase.customMediaLookupKey(MusicDatabase.ENTITY_ARTIST, artist)],
                                mediaStamp = customMediaVersion.toLong(),
                                modifier = Modifier.size(88.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = formatArtistsDisplay(artist, artist),
                                style = AuroDs.typography.caption.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        // Playlists
        item(key = "home_playlists", contentType = "carousel") {
            EditorialSectionHeader(title = "Playlists", actionLabel = "Nova", onAction = onCreatePlaylist)
            if (playlists.isEmpty()) {
                val interaction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal, vertical = 4.dp)
                        .auroPressScale(interaction, pressedScale = 0.97f)
                        .clip(quickCardShape)
                        .background(AuroDs.colors.canvasElevated)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = onCreatePlaylist
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Criar primeira playlist", style = AuroDs.typography.label, color = Color.White)
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = spacing.screenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)
                ) {
                    items(playlists, key = { "pl_${it.id}_${it.name}" }) { pl ->
                        val interaction = remember { MutableInteractionSource() }
                        Column(
                            modifier = Modifier
                                .width(136.dp)
                                .auroPressScale(interaction, pressedScale = 0.96f)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    onClick = { onPlaylistClick(pl.name) }
                                )
                        ) {
                            PlaylistArtworkImage(
                                playlistName = pl.name,
                                legacyCoverPath = pl.coverPath,
                                mosaicTracks = pl.mosaicTracks,
                                fallbackTrack = pl.coverTrack,
                                customMedia = customMediaMap[MusicDatabase.customMediaLookupKey(MusicDatabase.ENTITY_PLAYLIST, pl.id.toString())],
                                mediaStamp = customMediaVersion.toLong(),
                                modifier = Modifier.size(136.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(pl.name, style = AuroDs.typography.label, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(pl.countText, style = AuroDs.typography.caption, color = AuroDs.colors.textSecondary, maxLines = 1)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        // Recently played rows with live EQ bars and swipe gestures
        if (recentlyPlayed.isNotEmpty()) {
            item(key = "home_recent_header", contentType = "section_header") {
                EditorialSectionHeader(title = "Tocadas recentemente")
            }
            items(recentlyPlayed.take(10), key = { "recent_${it.id}" }, contentType = { "recent_track" }) { track ->
                AuroTrackRow(
                    track = track,
                    trackIndex = 0,
                    isPlayingThis = currentTrack?.id == track.id,
                    onClick = { onTrackClick(track) },
                    onLongClick = { onTrackMenuClick(track) },
                    onMenuClick = { onTrackMenuClick(track) },
                    isAudioPlaying = audioPlaying,
                    showFormatTag = false,
                    showAlbumInSubtitle = false,
                    onSwipeQueue = onTrackSwipeQueue?.let { handler -> { handler(track) } },
                    onSwipeFavorite = onTrackSwipeFavorite?.let { handler -> { handler(track) } }
                )
            }
        }
    }
}

@Composable
private fun HomeQuickActionCard(
    label: String,
    icon: ImageVector,
    shape: ContinuousRoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .auroPressScale(interaction, pressedScale = 0.96f)
            .height(52.dp)
            .clip(shape)
            .background(AuroDs.colors.canvasElevated)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = AuroDs.typography.label.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
