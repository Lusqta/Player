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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lucas.player.data.LibraryRepository
import com.lucas.player.model.SortMode
import com.lucas.player.model.Track
import com.lucas.player.ui.components.AuroTopBar
import com.lucas.player.ui.components.AuroTrackRow
import com.lucas.player.ui.theme.LocalAuroBottomInset

@Composable
fun AuroYearsScreen(
    currentPlayingId: Long,
    sortMode: SortMode = SortMode.TITLE_ASC,
    dataVersion: Int = 0,
    onBackClick: () -> Unit,
    onSortClick: () -> Unit,
    onTrackClick: (List<Track>, Int) -> Unit,
    onTrackLongClick: (Track) -> Unit,
    onTrackMenuClick: (Track) -> Unit,
    onPlayAll: (List<Track>) -> Unit,
    onShuffleAll: (List<Track>) -> Unit,
    errorTrackIds: Set<Long> = emptySet(),
    isSelectionMode: Boolean = false,
    selectedTrackIds: Set<Long> = emptySet(),
    onToggleSelectTrack: (Track) -> Unit = {},
    showFileFormat: Boolean = true,
    listState: LazyListState = rememberLazyListState(),
    libraryRepository: LibraryRepository = LibraryRepository.getInstance(),
    modifier: Modifier = Modifier
) {
    val bottomInset = LocalAuroBottomInset.current
    val allTracks = remember(dataVersion) { libraryRepository.getAllTracks() }
    val years = remember(allTracks) {
        allTracks.map { it.year }.filter { it > 0 }.distinct().sortedDescending()
    }
    var selectedYear by remember { mutableStateOf<Int?>(null) }
    val filtered = remember(allTracks, selectedYear) {
        if (selectedYear == null) allTracks else allTracks.filter { it.year == selectedYear }
    }

    Column(modifier = modifier.fillMaxSize().background(Color.Black)) {
        AuroTopBar(
            title = "Years",
            subtitle = "${filtered.size} tracks",
            canGoBack = true,
            onBackClick = onBackClick,
            rightActions = {
                IconButton(onClick = onSortClick) {
                    Icon(Icons.Rounded.Sort, contentDescription = null, tint = Color.White)
                }
            }
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(selected = selectedYear == null, onClick = { selectedYear = null }, label = { Text("All") })
            }
            items(years) { y ->
                FilterChip(selected = selectedYear == y, onClick = { selectedYear = y }, label = { Text("$y") })
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = { onPlayAll(filtered) }, modifier = Modifier.weight(1f)) { Text("Play All") }
            OutlinedButton(onClick = { onShuffleAll(filtered) }, modifier = Modifier.weight(1f)) { Text("Shuffle") }
        }
        LazyColumn(state = listState, contentPadding = PaddingValues(bottom = bottomInset + 16.dp)) {
            itemsIndexed(filtered, key = { idx, t -> "${t.id}_$idx" }) { idx, track ->
                AuroTrackRow(
                    track = track,
                    trackIndex = idx,
                    isPlayingThis = track.id == currentPlayingId,
                    onClick = { if (isSelectionMode) onToggleSelectTrack(track) else onTrackClick(filtered, idx) },
                    onLongClick = { onTrackLongClick(track) },
                    onMenuClick = { onTrackMenuClick(track) },
                    hasError = errorTrackIds.contains(track.id),
                    isSelectionMode = isSelectionMode,
                    isSelected = selectedTrackIds.contains(track.id),
                    showFormatTag = showFileFormat
                )
            }
        }
    }
}
