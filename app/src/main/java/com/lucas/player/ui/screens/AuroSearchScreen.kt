package com.lucas.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lucas.player.R
import com.lucas.player.data.PreferencesManager
import com.lucas.player.model.Track
import com.lucas.player.ui.components.AuroTrackRow
import com.lucas.player.ui.components.EditorialSectionHeader
import com.lucas.player.ui.theme.AuroColor
import com.lucas.player.ui.theme.AuroType
import com.lucas.player.ui.theme.LocalAuroBottomInset

enum class SearchFilter {
    ALL, TRACKS, ALBUMS, ARTISTS
}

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
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val bottomInset = LocalAuroBottomInset.current
    var filter by remember { mutableStateOf(SearchFilter.ALL) }
    val q = searchQuery.trim().lowercase()

    val matchedTracks = remember(allTracks, q) {
        if (q.isEmpty()) emptyList()
        else allTracks.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q)
        }
    }
    val matchedAlbums = remember(allTracks, q) {
        if (q.isEmpty()) emptyList()
        else allTracks.map { it.album }.filter { it.lowercase().contains(q) }.distinct()
    }
    val matchedArtists = remember(allTracks, q) {
        if (q.isEmpty()) emptyList()
        else allTracks.map { it.artist }.filter { it.lowercase().contains(q) }.distinct()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = { Text(stringResource(R.string.tab_search)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = null)
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SearchFilter.entries) { f ->
                FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f.name) })
            }
        }
        LazyColumn(state = listState, contentPadding = PaddingValues(bottom = bottomInset + 16.dp)) {
            if ((filter == SearchFilter.ALL || filter == SearchFilter.ARTISTS) && matchedArtists.isNotEmpty()) {
                item { EditorialSectionHeader("Artists") }
                items(matchedArtists.take(10)) { artist ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onArtistClick(artist) }.padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(artist, style = AuroType.Body)
                    }
                    HorizontalDivider(color = AuroColor.Separator)
                }
            }
            if ((filter == SearchFilter.ALL || filter == SearchFilter.ALBUMS) && matchedAlbums.isNotEmpty()) {
                item { EditorialSectionHeader("Albums") }
                items(matchedAlbums.take(10)) { album ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onAlbumClick(album) }.padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(album, style = AuroType.Body)
                    }
                    HorizontalDivider(color = AuroColor.Separator)
                }
            }
            if ((filter == SearchFilter.ALL || filter == SearchFilter.TRACKS) && matchedTracks.isNotEmpty()) {
                item { EditorialSectionHeader("Tracks") }
                itemsIndexed(matchedTracks, key = { idx, t -> "${t.id}_$idx" }) { idx, track ->
                    AuroTrackRow(
                        track = track,
                        trackIndex = idx,
                        isPlayingThis = track.id == currentPlayingId,
                        onClick = { onTrackClick(track, idx) },
                        onLongClick = { onTrackLongClick(track) },
                        onMenuClick = { onTrackMenuClick(track) },
                        hasError = errorTrackIds.contains(track.id)
                    )
                }
            }
        }
    }
}
