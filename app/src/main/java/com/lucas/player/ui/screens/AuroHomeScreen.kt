package com.lucas.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lucas.player.R
import com.lucas.player.data.LibraryRepository
import com.lucas.player.data.MusicDatabase
import com.lucas.player.model.AlbumCollection
import com.lucas.player.model.HomeSectionId
import com.lucas.player.model.Track
import com.lucas.player.ui.components.AlbumArtworkImage
import com.lucas.player.ui.components.ArtistAvatarImage
import com.lucas.player.ui.components.AuroLoadingBar
import com.lucas.player.ui.components.EditorialSectionHeader
import com.lucas.player.ui.components.PlaylistArtworkImage
import com.lucas.player.ui.components.formatArtistsDisplay
import com.lucas.player.ui.theme.AuroColor
import com.lucas.player.ui.theme.AuroType
import com.lucas.player.ui.theme.LocalAuroBottomInset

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
    onArtistClick: (String) -> Unit = {},
    playlists: List<HomePlaylist> = emptyList(),
    onAlbumClick: (String) -> Unit = {},
    onAlbumPlay: (String) -> Unit = {},
    onPlaylistClick: (String) -> Unit = {},
    onCreatePlaylist: () -> Unit = {},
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
    val albums = remember(allTracks) {
        allTracks.groupBy { it.album }.entries.take(12).map { it.key to it.value }
    }
    val artists = remember(allTracks) {
        allTracks.mapNotNull { it.artist.takeIf(String::isNotBlank) }.distinct().take(12)
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomInset + 16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.tab_home), style = AuroType.GreetingTitle)
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.settings_title), tint = Color.White)
                }
            }
            if (isLoading) AuroLoadingBar()
            HorizontalDivider(color = AuroColor.Separator)
        }

        item {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { onShuffleAll(allTracks) }, modifier = Modifier.weight(1f)) {
                        Text("Shuffle")
                    }
                    OutlinedButton(onClick = onOpenMostPlayed, modifier = Modifier.weight(1f)) {
                        Text("Most Played")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onOpenFavorites, modifier = Modifier.weight(1f)) {
                        Text("Favorites")
                    }
                    OutlinedButton(onClick = onOpenLibrary, modifier = Modifier.weight(1f)) {
                        Text("Library")
                    }
                }
            }
        }

        if (albumCollections.isNotEmpty()) {
            item {
                EditorialSectionHeader(
                    title = "Collections",
                    actionLabel = "New",
                    onAction = onCreateAlbumCollection
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(albumCollections, key = { it.id }) { col ->
                        Column(
                            modifier = Modifier.width(120.dp).clickable { onAlbumCollectionClick(col.id) }
                        ) {
                            val firstAlbum = col.previewAlbumNames.firstOrNull()
                            AlbumArtworkImage(
                                albumName = col.name,
                                customMediaPath = null,
                                isGif = false,
                                fallbackTrack = firstAlbum?.let { albumCoverMap[it] },
                                modifier = Modifier.size(120.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(col.name, style = AuroType.CardTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${col.albumCount} albums", style = AuroType.Subtitle, maxLines = 1)
                        }
                    }
                }
            }
        }

        if (albums.isNotEmpty()) {
            item {
                EditorialSectionHeader(title = "Albums", onAction = onOpenLibrary)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(albums, key = { it.first }) { (albumName, tracks) ->
                        Column(
                            modifier = Modifier.width(120.dp).clickable { onAlbumClick(albumName) }
                        ) {
                            AlbumArtworkImage(
                                albumName = albumName,
                                customMediaPath = albumMetaMap[albumName]?.mediaPath,
                                isGif = false,
                                fallbackTrack = tracks.firstOrNull(),
                                modifier = Modifier.size(120.dp).aspectRatio(1f)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(albumName.ifBlank { "Unknown" }, style = AuroType.CardTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(formatArtistsDisplay(tracks.firstOrNull()?.artist.orEmpty(), ""), style = AuroType.Subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        if (artists.isNotEmpty()) {
            item {
                EditorialSectionHeader(title = "Artists", onAction = onOpenLibrary)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(artists, key = { it }) { artist ->
                        val media = artistMediaMap[artist]
                        val fallback = allTracks.firstOrNull { it.artist == artist }
                        Column(
                            modifier = Modifier.width(96.dp).clickable { onArtistClick(artist) }
                        ) {
                            ArtistAvatarImage(
                                artistName = artist,
                                customMediaPath = media?.first,
                                isGif = media?.second == true,
                                fallbackTrack = fallback,
                                modifier = Modifier.size(96.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(formatArtistsDisplay(artist, artist), style = AuroType.CardTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item {
            EditorialSectionHeader(title = "Playlists", actionLabel = "New", onAction = onCreatePlaylist)
            if (playlists.isEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onCreatePlaylist).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text("Create playlist", style = AuroType.Body)
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(playlists, key = { it.name }) { pl ->
                        Column(modifier = Modifier.width(120.dp).clickable { onPlaylistClick(pl.name) }) {
                            PlaylistArtworkImage(
                                playlistName = pl.name,
                                legacyCoverPath = pl.coverPath,
                                mosaicTracks = pl.mosaicTracks,
                                fallbackTrack = pl.coverTrack,
                                modifier = Modifier.size(120.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(pl.name, style = AuroType.CardTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(pl.countText, style = AuroType.Subtitle, maxLines = 1)
                        }
                    }
                }
            }
        }

        if (recentlyPlayed.isNotEmpty()) {
            item { EditorialSectionHeader(title = "Recently Played") }
            items(recentlyPlayed.take(10), key = { "recent_${it.id}" }) { t ->
                Column(modifier = Modifier.fillMaxWidth().clickable { onTrackClick(t) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.title, style = AuroType.TrackTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(formatArtistsDisplay(t.artist, ""), style = AuroType.Subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    HorizontalDivider(color = AuroColor.Separator)
                }
            }
        }
    }
}
