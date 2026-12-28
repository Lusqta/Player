package com.lucas.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lucas.player.data.LibraryRepository
import com.lucas.player.data.MusicDatabase
import com.lucas.player.model.MostPlayedPeriod
import com.lucas.player.model.Track
import com.lucas.player.ui.components.AuroTopBar
import com.lucas.player.ui.components.AuroTrackRow
import com.lucas.player.ui.theme.LocalAuroBottomInset

@Composable
fun AuroMostPlayedScreen(
    onBack: () -> Unit,
    onTrackClick: (List<Track>, Int) -> Unit,
    onTrackLongClick: (Track) -> Unit,
    onTrackMenuClick: (Track) -> Unit,
    onPlayAll: (List<Track>) -> Unit,
    onShuffleAll: (List<Track>) -> Unit,
    onAlbumClick: (String) -> Unit,
    onArtistClick: (String) -> Unit,
    currentPlayingId: Long,
    libraryVersion: Int = 0,
    artistMediaMap: Map<String, Pair<String, Boolean>> = emptyMap(),
    albumMetaMap: Map<String, MusicDatabase.AlbumMeta> = emptyMap(),
    albumMediaVersion: Int = 0,
    customMediaMap: Map<String, MusicDatabase.CustomMedia> = emptyMap(),
    customMediaVersion: Int = 0,
    showFileFormat: Boolean = true,
    libraryRepository: LibraryRepository = LibraryRepository.getInstance(),
    modifier: Modifier = Modifier
) {
    val bottomInset = LocalAuroBottomInset.current
    val tracks = remember(libraryVersion) {
        libraryRepository.getMostPlayedTracks(MostPlayedPeriod.ALL, limit = 50).map { it.track }
    }

    Column(modifier = modifier.fillMaxSize().background(Color.Black)) {
        AuroTopBar(
            title = "Most Played",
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
                    onClick = { onTrackClick(tracks, idx) },
                    onLongClick = { onTrackLongClick(track) },
                    onMenuClick = { onTrackMenuClick(track) },
                    showFormatTag = showFileFormat,
                    showPlayCount = true
                )
            }
        }
    }
}
