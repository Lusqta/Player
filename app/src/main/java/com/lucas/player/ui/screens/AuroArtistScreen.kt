package com.lucas.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lucas.player.data.LibraryRepository
import com.lucas.player.data.MusicDatabase
import com.lucas.player.model.Track
import com.lucas.player.ui.components.AlbumArtworkImage
import com.lucas.player.ui.components.ArtistAvatarImage
import com.lucas.player.ui.components.AuroTopBar
import com.lucas.player.ui.components.AuroTrackRow
import com.lucas.player.ui.components.EditorialSectionHeader
import com.lucas.player.ui.components.formatArtistsDisplay
import com.lucas.player.ui.theme.AuroColor
import com.lucas.player.ui.theme.AuroType
import com.lucas.player.ui.theme.LocalAuroBottomInset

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
    modifier: Modifier = Modifier
) {
    val bottomInset = LocalAuroBottomInset.current
    val tracks = remember(artistName, libraryVersion) {
        libraryRepository.getTracksForArtist(artistName)
    }
    val albums = remember(tracks) {
        tracks.groupBy { it.album }.entries.map { it.key to it.value }
    }

    Column(modifier = modifier.fillMaxSize().background(Color.Black)) {
        AuroTopBar(
            title = formatArtistsDisplay(artistName, artistName),
            subtitle = "${tracks.size} tracks · ${albums.size} albums",
            canGoBack = true,
            onBackClick = onBack,
            rightActions = {
                IconButton(onClick = onTogglePin) {
                    Icon(Icons.Rounded.PushPin, contentDescription = null, tint = if (isPinned) Color.White else AuroColor.TextTertiary)
                }
            }
        )
        LazyColumn(
            contentPadding = PaddingValues(bottom = bottomInset + 16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtistAvatarImage(
                        artistName = artistName,
                        customMediaPath = customMediaPath,
                        isGif = isGif,
                        fallbackTrack = tracks.firstOrNull(),
                        customMedia = customMedia,
                        modifier = Modifier.size(88.dp)
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Text(formatArtistsDisplay(artistName, artistName), style = AuroType.HeroName, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onPlayAll, modifier = Modifier.weight(1f)) { Text("Play") }
                            OutlinedButton(onClick = onShuffleAll, modifier = Modifier.weight(1f)) { Text("Shuffle") }
                        }
                    }
                }
                HorizontalDivider(color = AuroColor.Separator)
            }
            if (albums.isNotEmpty()) {
                item {
                    EditorialSectionHeader(title = "Albums", onAction = onNavigateToDiscography)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(albums, key = { it.first }) { (albumName, albTracks) ->
                            Column(modifier = Modifier.width(120.dp).clickable { onAlbumClick(albumName) }) {
                                AlbumArtworkImage(
                                    albumName = albumName,
                                    customMediaPath = albumMetaMap[albumName]?.mediaPath,
                                    isGif = false,
                                    fallbackTrack = albTracks.firstOrNull(),
                                    modifier = Modifier.size(120.dp)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(albumName.ifBlank { "Unknown" }, style = AuroType.CardTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            item { EditorialSectionHeader(title = "Tracks", onAction = onNavigateToTracks) }
            itemsIndexed(tracks.take(15), key = { idx, t -> "${t.id}_$idx" }) { idx, track ->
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
    Column(modifier = modifier.fillMaxSize().background(Color.Black)) {
        AuroTopBar(
            title = formatArtistsDisplay(artistName, artistName),
            subtitle = "${tracks.size} tracks",
            canGoBack = true,
            onBackClick = onBack
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = { onPlayAll(tracks) }, modifier = Modifier.weight(1f)) { Text("Play All") }
            OutlinedButton(onClick = { onShuffleAll(tracks) }, modifier = Modifier.weight(1f)) { Text("Shuffle") }
        }
        LazyColumn(contentPadding = PaddingValues(bottom = bottomInset + 16.dp)) {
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
            .groupBy { it.album }
            .entries.map { it.key to it.value }
    }
    Column(modifier = modifier.fillMaxSize().background(Color.Black)) {
        AuroTopBar(
            title = "Discography",
            subtitle = formatArtistsDisplay(artistName, artistName),
            canGoBack = true,
            onBackClick = onBack
        )
        LazyColumn(contentPadding = PaddingValues(bottom = bottomInset + 16.dp)) {
            items(albums, key = { it.first }) { (albumName, tracks) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onAlbumClick(albumName) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArtworkImage(
                        albumName = albumName,
                        customMediaPath = albumMetaMap[albumName]?.mediaPath,
                        isGif = false,
                        fallbackTrack = tracks.firstOrNull(),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(albumName.ifBlank { "Unknown" }, style = AuroType.Body)
                        Text("${tracks.size} tracks", style = AuroType.Subtitle)
                    }
                }
                HorizontalDivider(color = AuroColor.Separator)
            }
        }
    }
}
