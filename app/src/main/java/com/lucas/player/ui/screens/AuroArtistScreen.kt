package com.lucas.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lucas.auro.designsystem.components.AuroDsAlbumGridTile
import com.lucas.auro.designsystem.screens.AuroDsAlbumTrack
import com.lucas.auro.designsystem.screens.AuroDsArtistAlbumItem
import com.lucas.auro.designsystem.screens.AuroDsArtistScreen
import com.lucas.auro.designsystem.theme.AuroDs
import com.lucas.player.data.LibraryRepository
import com.lucas.player.data.MusicDatabase
import com.lucas.player.model.Track
import com.lucas.player.ui.components.AlbumArtworkImage
import com.lucas.player.ui.components.ArtistAvatarImage
import com.lucas.player.ui.components.AuroTopBar
import com.lucas.player.ui.components.AuroTrackRow
import com.lucas.player.ui.components.formatArtistsDisplay
import com.lucas.player.ui.components.formatTimeMs
import com.lucas.player.ui.components.rememberTrackCover
import com.lucas.player.ui.theme.LocalAuroBottomInset
import com.lucas.player.ui.theme.LocalAuroIsPlaying
import com.lucas.player.ui.theme.rememberDsAlbumAccent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.width
import com.lucas.auro.designsystem.components.auroPressScale

@Composable
fun AuroArtistScreen(
    artistName: String,
    onBack: () -> Unit,
    onNavigateToTracks: () -> Unit,
    onNavigateToDiscography: () -> Unit,
    onAlbumClick: (String) -> Unit,
    onTrackClick: (Track, Int) -> Unit,
    onTrackLongClick: (Track) -> Unit,
    onTrackMenuClick: (Track) -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    currentPlayingId: Long,
    isPinned: Boolean = false,
    onTogglePin: () -> Unit = {},
    onChangeMedia: () -> Unit = {},
    onRemoveMedia: () -> Unit = {},
    customMediaPath: String? = null,
    isGif: Boolean = false,
    artistMediaVersion: Int = 0,
    customMedia: MusicDatabase.CustomMedia? = null,
    customMediaMap: Map<String, MusicDatabase.CustomMedia> = emptyMap(),
    customMediaVersion: Int = 0,
    artistStyle: MusicDatabase.ArtistStyle? = null,
    artistStyleVersion: Int = 0,
    onUpdateArtistFont: (String) -> Unit = {},
    onPickArtistLogo: () -> Unit = {},
    onRemoveArtistLogo: () -> Unit = {},
    onUpdateArtistColorMode: (String, Int) -> Unit = { _, _ -> },
    libraryVersion: Int = 0,
    albumMetaMap: Map<String, MusicDatabase.AlbumMeta> = emptyMap(),
    albumMediaVersion: Int = 0,
    errorTrackIds: Set<Long> = emptySet(),
    showFileFormat: Boolean = true,
    libraryRepository: LibraryRepository = LibraryRepository.getInstance(),
    onTrackSwipeQueue: ((Track) -> Unit)? = null,
    onTrackSwipeFavorite: ((Track) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isPlaying = LocalAuroIsPlaying.current
    val tracks = remember(artistName, libraryVersion) {
        libraryRepository.getTracksForArtist(artistName)
    }
    val popularTrackObjects = remember(tracks) {
        tracks.sortedByDescending { it.playCount }.take(10)
    }
    val albumEntries = remember(tracks) {
        tracks.groupBy { it.album.ifBlank { "Desconhecido" } }.entries.toList()
    }
    val fallbackCover = rememberTrackCover(tracks.firstOrNull(), 300)
    val albumAccent = rememberDsAlbumAccent(fallbackCover)

    val dsTracks = remember(popularTrackObjects) {
        popularTrackObjects.mapIndexed { idx, t ->
            AuroDsAlbumTrack(
                id = t.id.toString(),
                trackNumber = idx + 1,
                title = t.title,
                artist = formatArtistsDisplay(t.artist, artistName),
                durationLabel = formatTimeMs(t.durationMs),
                albumTitle = t.album
            )
        }
    }
    val dsAlbums = remember(albumEntries) {
        albumEntries.mapIndexed { idx, (albName, albTracks) ->
            AuroDsArtistAlbumItem(
                id = "alb_${idx}_$albName",
                title = albName,
                year = albTracks.firstOrNull { it.year > 0 }?.year?.toString().orEmpty(),
                albumIndex = idx
            )
        }
    }
    val favoriteTrackIds = remember(popularTrackObjects) {
        popularTrackObjects.filter { it.rating > 0 }.map { it.id.toString() }.toSet()
    }
    val trackById = remember(popularTrackObjects) {
        popularTrackObjects.mapIndexed { idx, t -> t.id.toString() to (t to idx) }.toMap()
    }

    AuroDsArtistScreen(
        name = formatArtistsDisplay(artistName, artistName),
        subtitle = "${tracks.size} ${if (tracks.size == 1) "música" else "músicas"} · ${albumEntries.size} ${if (albumEntries.size == 1) "álbum" else "álbuns"}",
        popularTracks = dsTracks,
        albums = dsAlbums,
        activeTrackId = currentPlayingId.takeIf { it > 0 }?.toString(),
        albumAccent = albumAccent,
        isFavorite = isPinned,
        isPlaying = isPlaying,
        favoriteTrackIds = favoriteTrackIds,
        onBack = onBack,
        onPlayPopular = onPlayAll,
        onShuffle = onShuffleAll,
        onFavoriteClick = onTogglePin,
        onMenuClick = onChangeMedia,
        onTrackClick = { item ->
            trackById[item.id]?.let { (t, idx) -> onTrackClick(t, idx) }
        },
        onTrackMenuClick = { item ->
            trackById[item.id]?.let { (t, _) -> onTrackMenuClick(t) }
        },
        onTrackSwipeQueue = onTrackSwipeQueue?.let { handler ->
            { item -> trackById[item.id]?.let { (t, _) -> handler(t) } }
        },
        onTrackSwipeFavorite = onTrackSwipeFavorite?.let { handler ->
            { item -> trackById[item.id]?.let { (t, _) -> handler(t) } }
        },
        onAlbumClick = { item ->
            albumEntries.getOrNull(item.albumIndex)?.key?.let(onAlbumClick)
        },
        heroArtwork = {
            ArtistAvatarImage(
                artistName = artistName,
                customMediaPath = customMediaPath,
                isGif = isGif,
                fallbackTrack = tracks.firstOrNull(),
                mediaStamp = (artistMediaVersion + customMediaVersion).toLong(),
                customMedia = customMedia,
                modifier = Modifier.fillMaxSize()
            )
        },
        trackArtwork = { item ->
            val t = trackById[item.id]?.first
            AlbumArtworkImage(
                albumName = t?.album.orEmpty(),
                customMediaPath = t?.album?.trim()?.lowercase()?.let { albumMetaMap[it]?.mediaPath },
                isGif = false,
                fallbackTrack = t,
                mediaStamp = albumMediaVersion.toLong(),
                modifier = Modifier.fillMaxSize()
            )
        },
        albumTileArtwork = { item ->
            val entry = albumEntries.getOrNull(item.albumIndex)
            AlbumArtworkImage(
                albumName = entry?.key.orEmpty(),
                customMediaPath = entry?.key?.trim()?.lowercase()?.let { albumMetaMap[it]?.mediaPath },
                isGif = false,
                fallbackTrack = entry?.value?.firstOrNull(),
                mediaStamp = (albumMediaVersion + customMediaVersion).toLong(),
                customMedia = entry?.key?.let {
                    customMediaMap[MusicDatabase.customMediaLookupKey(MusicDatabase.ENTITY_ALBUM, it)]
                },
                modifier = Modifier.fillMaxSize()
            )
        },
        modifier = modifier.fillMaxSize()
    )
}

@Composable
fun AuroArtistTracksScreen(
    artistName: String,
    onBack: () -> Unit,
    onTrackClick: (Track, Int) -> Unit,
    onTrackLongClick: (Track) -> Unit,
    onTrackMenuClick: (Track) -> Unit,
    onPlayAll: (List<Track>) -> Unit,
    onShuffleAll: (List<Track>) -> Unit,
    currentPlayingId: Long,
    libraryVersion: Int = 0,
    errorTrackIds: Set<Long> = emptySet(),
    showFileFormat: Boolean = true,
    libraryRepository: LibraryRepository = LibraryRepository.getInstance(),
    modifier: Modifier = Modifier
) {
    val bottomInset = LocalAuroBottomInset.current
    val tracks = remember(artistName, libraryVersion) {
        libraryRepository.getTracksForArtist(artistName)
    }
    Column(modifier = modifier.fillMaxSize().background(AuroDs.colors.background)) {
        AuroTopBar(
            title = formatArtistsDisplay(artistName, artistName),
            subtitle = "${tracks.size} músicas",
            canGoBack = true,
            onBackClick = onBack
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val playInt = remember { MutableInteractionSource() }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .auroPressScale(playInt, pressedScale = 0.95f)
                    .clip(AuroDs.shapes.pill)
                    .background(Color.White)
                    .clickable(interactionSource = playInt, indication = null, onClick = { onPlayAll(tracks) })
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.Black)
                Spacer(Modifier.width(4.dp))
                Text("Tocar", style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold), color = Color.Black)
            }
            val shufInt = remember { MutableInteractionSource() }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .auroPressScale(shufInt, pressedScale = 0.95f)
                    .clip(AuroDs.shapes.pill)
                    .background(AuroDs.colors.surfaceVariant)
                    .clickable(interactionSource = shufInt, indication = null, onClick = { onShuffleAll(tracks) })
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(4.dp))
                Text("Aleatório", style = AuroDs.typography.label.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
            }
        }
        LazyColumn(contentPadding = PaddingValues(bottom = bottomInset + 24.dp)) {
            itemsIndexed(tracks, key = { idx, t -> "${t.id}_$idx" }) { idx, track ->
                AuroTrackRow(
                    track = track,
                    trackIndex = idx,
                    isPlayingThis = track.id == currentPlayingId,
                    onClick = { onTrackClick(track, idx) },
                    onLongClick = { onTrackLongClick(track) },
                    onMenuClick = { onTrackMenuClick(track) },
                    hasError = errorTrackIds.contains(track.id),
                    showFormatTag = showFileFormat
                )
            }
        }
    }
}

@Composable
fun AuroArtistDiscographyScreen(
    artistName: String,
    onBack: () -> Unit,
    onAlbumClick: (String) -> Unit,
    libraryVersion: Int = 0,
    albumMetaMap: Map<String, MusicDatabase.AlbumMeta> = emptyMap(),
    albumMediaVersion: Int = 0,
    customMediaMap: Map<String, MusicDatabase.CustomMedia> = emptyMap(),
    customMediaVersion: Int = 0,
    libraryRepository: LibraryRepository = LibraryRepository.getInstance(),
    modifier: Modifier = Modifier
) {
    val bottomInset = LocalAuroBottomInset.current
    val albums = remember(artistName, libraryVersion) {
        libraryRepository.getTracksForArtist(artistName)
            .groupBy { it.album.ifBlank { "Desconhecido" } }
            .entries.toList()
    }
    Column(modifier = modifier.fillMaxSize().background(AuroDs.colors.background)) {
        AuroTopBar(
            title = "Discografia",
            subtitle = formatArtistsDisplay(artistName, artistName),
            canGoBack = true,
            onBackClick = onBack
        )
        LazyColumn(contentPadding = PaddingValues(bottom = bottomInset + 24.dp, top = 8.dp)) {
            val rows = albums.chunked(2)
            itemsIndexed(rows) { _, pair ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 14.dp)
                ) {
                    pair.forEach { (albumName, tracks) ->
                        AuroDsAlbumGridTile(
                            title = albumName,
                            artist = "${tracks.size} ${if (tracks.size == 1) "faixa" else "faixas"}",
                            onClick = { onAlbumClick(albumName) },
                            modifier = Modifier.weight(1f)
                        ) {
                            AlbumArtworkImage(
                                albumName = albumName,
                                customMediaPath = albumMetaMap[albumName.trim().lowercase()]?.mediaPath,
                                isGif = false,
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
        }
    }
}
