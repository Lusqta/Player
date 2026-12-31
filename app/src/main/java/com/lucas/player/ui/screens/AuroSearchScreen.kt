package com.lucas.player.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.lucas.auro.designsystem.screens.AuroDsSearchAlbumHit
import com.lucas.auro.designsystem.screens.AuroDsSearchArtistHit
import com.lucas.auro.designsystem.screens.AuroDsSearchFilter
import com.lucas.auro.designsystem.screens.AuroDsSearchScreen
import com.lucas.auro.designsystem.screens.AuroDsSearchTrackHit
import com.lucas.player.data.PreferencesManager
import com.lucas.player.model.Track
import com.lucas.player.ui.components.AlbumArtworkImage
import com.lucas.player.ui.components.ArtistAvatarImage
import com.lucas.player.ui.components.formatArtistsDisplay
import com.lucas.player.ui.components.formatTimeMs
import com.lucas.player.ui.theme.LocalAuroIsPlaying

@Composable
fun AuroSearchScreen(
    searchQuery: String,
    onQueryChange: (String) -> Unit,
    allTracks: List<Track>,
    currentPlayingId: Long,
    preferencesManager: PreferencesManager,
    onTrackClick: (Track, Int) -> Unit,
    onTrackMenuClick: (Track) -> Unit,
    onTrackLongClick: (Track) -> Unit = {},
    onAlbumClick: (String) -> Unit,
    onArtistClick: (String) -> Unit,
    onClose: () -> Unit,
    errorTrackIds: Set<Long> = emptySet(),
    onTrackSwipeQueue: ((Track) -> Unit)? = null,
    onTrackSwipeFavorite: ((Track) -> Unit)? = null,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(AuroDsSearchFilter.ALL) }
    var recentQueries by remember { mutableStateOf(preferencesManager.getRecentSearches()) }
    val isPlaying = LocalAuroIsPlaying.current

    val albumEntries = remember(allTracks) {
        allTracks.groupBy { it.album.ifBlank { "Desconhecido" } }.entries.toList()
    }
    val albumIndexMap = remember(albumEntries) {
        albumEntries.mapIndexed { idx, entry -> entry.key.lowercase() to idx }.toMap()
    }
    val recentAlbums = remember(albumEntries) {
        albumEntries.take(8).mapIndexed { idx, (albumName, tracks) ->
            val first = tracks.firstOrNull()
            AuroDsSearchAlbumHit(
                id = "recent_alb_$idx",
                title = albumName,
                artist = formatArtistsDisplay(first?.artist.orEmpty(), "Artista"),
                year = first?.year?.takeIf { it > 0 }?.toString().orEmpty(),
                albumIndex = idx
            )
        }
    }

    val q = remember(searchQuery) { searchQuery.trim().lowercase() }
    val matchedArtistNames = remember(allTracks, q) {
        if (q.isEmpty()) emptyList()
        else allTracks.mapNotNull { it.artist.takeIf(String::isNotBlank) }
            .distinct()
            .filter { it.lowercase().contains(q) }
            .take(12)
    }
    val matchedArtists = remember(matchedArtistNames, allTracks, albumIndexMap) {
        matchedArtistNames.mapIndexed { idx, name ->
            val sample = allTracks.firstOrNull { it.artist == name }
            val albIdx = sample?.album?.ifBlank { "Desconhecido" }?.lowercase()?.let { albumIndexMap[it] } ?: 0
            AuroDsSearchArtistHit(
                id = "art_${idx}_$name",
                name = name,
                subtitle = "Artista",
                albumIndex = albIdx
            )
        }
    }
    val matchedAlbums = remember(albumEntries, q) {
        if (q.isEmpty()) emptyList()
        else albumEntries.mapIndexedNotNull { idx, (albumName, tracks) ->
            val artist = tracks.firstOrNull()?.artist.orEmpty()
            if (albumName.lowercase().contains(q) || artist.lowercase().contains(q)) {
                val first = tracks.firstOrNull()
                AuroDsSearchAlbumHit(
                    id = "alb_$idx",
                    title = albumName,
                    artist = formatArtistsDisplay(artist, "Artista"),
                    year = first?.year?.takeIf { it > 0 }?.toString().orEmpty(),
                    albumIndex = idx
                )
            } else null
        }.take(16)
    }
    val matchedTrackObjects = remember(allTracks, q) {
        if (q.isEmpty()) emptyList()
        else allTracks.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q) ||
                it.folder.lowercase().contains(q)
        }.take(40)
    }
    val matchedTracks = remember(matchedTrackObjects, albumIndexMap) {
        matchedTrackObjects.map { track ->
            val albIdx = track.album.ifBlank { "Desconhecido" }.lowercase().let { albumIndexMap[it] } ?: 0
            AuroDsSearchTrackHit(
                id = track.id.toString(),
                title = track.title,
                artist = formatArtistsDisplay(track.artist, "Artista"),
                durationLabel = formatTimeMs(track.durationMs),
                albumIndex = albIdx
            )
        }
    }
    val favoriteTrackIds = remember(matchedTrackObjects) {
        matchedTrackObjects.filter { it.rating > 0 }.map { it.id.toString() }.toSet()
    }

    AuroDsSearchScreen(
        query = searchQuery,
        onQueryChange = onQueryChange,
        selectedFilter = selectedFilter,
        onFilterChange = { selectedFilter = it },
        recentQueries = recentQueries,
        onRecentQueryClick = { term ->
            onQueryChange(term)
        },
        onRemoveRecentQuery = { term ->
            preferencesManager.removeRecentSearch(term)
            recentQueries = preferencesManager.getRecentSearches()
        },
        onClearRecentQueries = {
            preferencesManager.clearRecentSearches()
            recentQueries = emptyList()
        },
        recentAlbums = recentAlbums,
        matchedArtists = matchedArtists,
        matchedAlbums = matchedAlbums,
        matchedTracks = matchedTracks,
        activeTrackId = currentPlayingId.takeIf { it > 0 }?.toString(),
        favoriteTrackIds = favoriteTrackIds,
        isPlaying = isPlaying,
        listState = listState,
        onBack = onClose,
        onArtistClick = { hit ->
            if (searchQuery.isNotBlank()) {
                preferencesManager.addRecentSearch(searchQuery.trim())
                recentQueries = preferencesManager.getRecentSearches()
            }
            onArtistClick(hit.name)
        },
        onAlbumClick = { hit ->
            if (searchQuery.isNotBlank()) {
                preferencesManager.addRecentSearch(searchQuery.trim())
                recentQueries = preferencesManager.getRecentSearches()
            }
            onAlbumClick(hit.title)
        },
        onTrackClick = { hit ->
            if (searchQuery.isNotBlank()) {
                preferencesManager.addRecentSearch(searchQuery.trim())
                recentQueries = preferencesManager.getRecentSearches()
            }
            val idx = matchedTrackObjects.indexOfFirst { it.id.toString() == hit.id }
            if (idx >= 0) {
                onTrackClick(matchedTrackObjects[idx], idx)
            }
        },
        onTrackMenuClick = { hit ->
            matchedTrackObjects.firstOrNull { it.id.toString() == hit.id }?.let(onTrackMenuClick)
        },
        onTrackSwipeQueue = onTrackSwipeQueue?.let { handler ->
            { hit ->
                matchedTrackObjects.firstOrNull { it.id.toString() == hit.id }?.let(handler)
            }
        },
        onTrackSwipeFavorite = onTrackSwipeFavorite?.let { handler ->
            { hit ->
                matchedTrackObjects.firstOrNull { it.id.toString() == hit.id }?.let(handler)
            }
        },
        artwork = { idx ->
            val entry = albumEntries.getOrNull(idx)
            AlbumArtworkImage(
                albumName = entry?.key.orEmpty(),
                customMediaPath = null,
                isGif = false,
                fallbackTrack = entry?.value?.firstOrNull(),
                modifier = Modifier.fillMaxSize()
            )
        },
        artistArtwork = { hit ->
            val fallback = allTracks.firstOrNull { it.artist == hit.name }
            ArtistAvatarImage(
                artistName = hit.name,
                customMediaPath = null,
                isGif = false,
                fallbackTrack = fallback,
                modifier = Modifier.fillMaxSize()
            )
        },
        modifier = modifier.fillMaxSize()
    )
}
